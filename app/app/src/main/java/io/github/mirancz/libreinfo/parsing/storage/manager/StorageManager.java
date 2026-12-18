package io.github.mirancz.libreinfo.parsing.storage.manager;

import static io.github.mirancz.libreinfo.util.StorageFile.*;

import android.content.Context;
import android.os.Looper;

import com.google.gson.JsonObject;

import io.github.mirancz.libreinfo.codec.TransitDataCodec;
import io.github.mirancz.libreinfo.codec.util.AppInputStream;
import io.github.mirancz.libreinfo.codec.util.CheckedOutputStream;
import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import io.github.mirancz.libreinfo.exception.AppError;
import io.github.mirancz.libreinfo.exception.AppException;
import io.github.mirancz.libreinfo.exception.StorageInitException;
import io.github.mirancz.libreinfo.parsing.storage.AppStorage;
import io.github.mirancz.libreinfo.util.AppLog;
import io.github.mirancz.libreinfo.util.StorageFile;
import io.github.mirancz.libreinfo.util.request.RequestHelper;

import org.tukaani.xz.XZInputStream;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.function.Consumer;

public class StorageManager {

    private static final Object DATA_LOCK = new Object();
    private static boolean initCalled = false;

    private final Context context;
    private long serverUpdateTime = -1;


    public StorageManager(Context context) {
        this.context = context.getApplicationContext();
    }

    public void init() throws AppException {
        if (Looper.getMainLooper().isCurrentThread()) {
            throw new RuntimeException("Should be called from background thread since blocking operations are performed");
        }
        if (initCalled) {
            throw new IllegalStateException("'init' called multiple times!");
        }
        initCalled = true;

        synchronized (DATA_LOCK) {
            deleteLegacyFiles();
            initInternal();
        }
    }

    /// -- BACKWARDS COMPAT: pre-"data/" layout kept everything directly in filesDir
    private static final String[] LEGACY_FILES = {
            "data", "api", "stop_mapping", "calendar", "calendar_dates", "stop_times",
            "trips", "stops", "lines", "posts", "route_stops"
    };

    private void deleteLegacyFiles() {
        Path root = context.getFilesDir().toPath();
        for (String name : LEGACY_FILES) {
            for (String suffix : new String[]{"", ".meta", ".tmp"}) {
                Path p = root.resolve(name + suffix);
                try {
                    // isRegularFile: the old "data" archive is a file, the new "data" is a directory
                    if (Files.isRegularFile(p)) Files.delete(p);
                } catch (IOException e) {
                    AppLog.e("Failed to delete stale file " + p, e);
                }
            }
        }
    }
    /// -- BACKWARDS END

    private void initInternal() throws AppException {
        try {
            serverUpdateTime = RequestHelper.getDataInfo(context).getLastUpdated();
        } catch (AppException e) {
            AppLog.w("failed to get static update timestamp, using cached data", e);
        }

        DataCachedState state = getDataState();

        if (state.isPresent()) {
            if (!state.isExtracted()) {
                try {
                    inflateData(true);
                } catch (AppException e) {
                    AppLog.e("Failed to inflate data", e);

                    fullDataReload(true);
                    return;
                }
            }

            try {
                loadData(true);
            } catch (AppException e) {
                AppLog.e("Failed to load data", e);

                fullDataReload(true);
                return;
            }

            if (state.isStale()) {
                // TODO extract and try to parse in a different folder
                fullDataReload(false);
            }
        } else {
            fullDataReload(false);
        }
    }

    /**
     * Used by the background worker to update data
     *
     * @return true if updated
     */
    public boolean update() throws AppException {
        if (Looper.getMainLooper().isCurrentThread()) {
            throw new RuntimeException("Should be called from background thread since blocking operations are performed");
        }

        synchronized (DATA_LOCK) {
            deleteLegacyFiles();

            // no catching, if update fails worker should know
            serverUpdateTime = RequestHelper.getDataInfo(context).getLastUpdated();

            DataCachedState state = getDataState();

            if (state.isMissing()) {
                fullDataReload(false);
                return true;
            }

            if (state.isStale()) {
                fullDataReload(true);
                return true;
            }

            return false;
        }
    }

    private void fullDataReload(boolean invalidateCache) throws AppException {
        if (invalidateCache) invalidateCache();

        downloadData();
        inflateData(false);
        loadData(false);
    }

    private void downloadData() throws AppException {
        try (var data = RequestHelper.getData(context)) {
            writeToCache(data, "data");
        } catch (IOException e) {
            throw AppException.dataLoad(e);
        }
    }

    private void loadData(boolean update) throws AppException {
        Function1<AppStorage, Unit> consumer = null;

        if (update) {
            consumer = (ins) -> {
                AppContainer.INSTANCE.getStorageProvider().update(ins);
                return Unit.INSTANCE;
            };
        }

        try {
            IdStorage instance = new StorageBuilder(context, consumer).build(this);
            AppContainer.INSTANCE.getStorageProvider().update(instance);
        } catch (StorageInitException e) {
            throw e.appException();
        }
    }

    private void invalidateCache() throws AppException {
        try {
            Files.deleteIfExists(getCachedPath("data"));

            for (var file : StorageFile.values()) {
                Files.deleteIfExists(getCachedPath(file));
            }
        } catch (IOException e) {
            throw new AppException(new AppError.Internal("Failed to delete cache (uh oh)"), e);
        }
    }

    private DataCachedState getDataState() {
        Path metaPath = getCachedMetaPath( "data");
        if (!getCachedPath("data").toFile().exists() || !metaPath.toFile().exists()) {
            return DataCachedState.MISSING;
        }

        boolean present = true;
        boolean stale = false;

        // if we don't have update time just don't mark as stale
        if (serverUpdateTime != -1) {
            try {
                byte[] timeB = Files.readAllBytes(metaPath);
                long time = bytesToLong(timeB);

                if (time < serverUpdateTime) {
                    stale = true;
                    AppLog.d("found old cache file for 'data'");
                }
            } catch (IOException e) {
                AppLog.e("failed to read data.meta file", e);
                return DataCachedState.MISSING;
            }
        }

        boolean allExtraced = true;

        for (var file : StorageFile.values()) {
            if (!Files.exists(getCachedPath(file))) {
                AppLog.d(file.fileName + " was not previously extracted, falling back");
                allExtraced = false;
                break;
            }
        }

        return new DataCachedState(present, stale, allExtraced);

    }

    private void inflateData(boolean skipExisting) throws AppException {
        AppLog.d("Inflating data...");

        try {
            int version = TransitDataCodec.readSections(getCachedPath("data"), section -> {
                String name = section.name();
                String tmpName = name + ".tmp";

                Path tmpPath = getCachedPath(tmpName);
                Path finalPath = getCachedPath(name);

                long ms = System.currentTimeMillis();
                AppLog.d("extracting " + name);
                int dataLen = section.size();

                if (Files.exists(tmpPath)) {
                    Files.delete(tmpPath);
                    AppLog.d("deleting stale temp entry for " + name);
                } else if (Files.exists(finalPath) && skipExisting) {
                    AppLog.d(name + " already exists, skipping");

                    long skipped = 0;

                    while (skipped != dataLen) {
                        if (skipped > dataLen) {
                            throw new IOException("Skipped more than " + dataLen + " bytes (" + skipped + ")");
                        }

                        long newSkipped = section.is().skip(dataLen - skipped);
                        if (newSkipped == 0) {
                            throw new IOException("Failed to skip " + dataLen + " bytes (" + skipped + ")");
                        }

                        skipped += newSkipped;
                    }

                    return;
                }

                byte[] buffer = new byte[8192];

                int len;

                try (FileOutputStream fos = new FileOutputStream(tmpPath.toFile())) {
                    while ((len = section.is().read(buffer, 0, Math.min(dataLen, buffer.length))) != -1) {
                        dataLen -= len;

                        fos.write(buffer, 0, len);
                        if (dataLen <= 0) break;
                    }

                    if (dataLen > 0) {
                        throw new IOException("Unexpected EOF extracting " + name + ", " + dataLen + " bytes short");
                    }
                }

                // rename to normal name only after fully written
                // (to mitigate half-written files when app is closed etc.)
                Files.move(tmpPath, finalPath, StandardCopyOption.REPLACE_EXISTING);

                AppLog.d("Extracted "+name + " in "+(System.currentTimeMillis()-ms)+"ms");
            });

            Path versionPath = getCachedPath("version_info");
            try (CheckedOutputStream os = new CheckedOutputStream(Files.newOutputStream(versionPath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING))) {
               os.writeInt(version);
            }

        } catch (IOException e) {
            throw AppException.dataLoad(e);
        }
    }

    public <E> E useVersionInfo(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, VERSION_INFO);
    }

    public <E> E useApi(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, API);
    }

    public <E> E useStopMapping(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, STOP_MAPPING);
    }

    public <E> E useCalendar(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, CALENDAR);
    }

    public <E> E useCalendarDates(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, CALENDAR_DATES);
    }

    public <E> E useRoutes(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, ROUTES);
    }

    public <E> E useTrips(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, TRIPS);
    }

    public <E> E useStops(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, STOPS);
    }

    public <E> E useLineAliases(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, LINE_ALIASES);
    }

    public <E> E usePosts(DataUser<AppInputStream, E> dataUser) throws AppException {
        return useCache(dataUser, POSTS);
    }


    private <E> E useCache(DataUser<AppInputStream, E> dataUser, StorageFile file) throws AppException {
        return useCache(dataUser, file.fileName);
    }

    private <E> E useCache(DataUser<AppInputStream, E> dataUser, String... name) throws AppException {
        try (AppInputStream stream = new AppInputStream(new BufferedInputStream(new FileInputStream(getCachedPath(name).toFile())))) {
            return dataUser.use(stream);
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            throw AppException.dataLoad(e);
        }
    }

    @FunctionalInterface
    public interface DataUser<T, E> {
        E use(T t) throws AppException;
    }

    public void writeToCache(InputStream is, String... name) throws AppException {
        Path path = getCachedPath(name);
        Path metaPath = getCachedMetaPath(name);

        var buffer = new byte[8192];
        try (OutputStream out = Files.newOutputStream(path, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
            int n;
            while ((n = is.read(buffer)) != -1) {
                out.write(buffer, 0, n);
            }
        } catch (IOException e) {
            throw new AppException(new AppError.Internal("Failed to write cache"), e);
        }

        try {
            Files.write(metaPath, getCacheTime(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            throw new AppException(new AppError.Internal("Failed to write cache meta"), e);
        }
    }

    private byte[] getCacheTime() {
        long current;

        if (serverUpdateTime != -1) {
            current = serverUpdateTime;
        } else {
            // safety fallback
            current = Long.MIN_VALUE;
        }

        return ByteBuffer.allocate(Long.BYTES).putLong(current).array();
    }

    private long bytesToLong(byte[] bytes) {
        if (bytes.length != 8)
            throw new IllegalArgumentException("Byte array must be 8 bytes long.");

        return ByteBuffer.wrap(bytes).getLong();
    }

    private Path getCachedPath(StorageFile file) {
        return getCachedPath(file.fileName);
    }

    private Path getCachedPath(String... name) {
        Path path = getDataDir(context);

        for (String s : name) {
            path = path.resolve(s);
        }

        try {
            Files.createDirectories(path.getParent());
        } catch (IOException e) {
            AppLog.e("Failed to create directories", e);
        }

        return path;
    }

    private Path getCachedMetaPath(String... name) {
        return getCachedPath(name).getParent().resolve(name[name.length - 1] + ".meta");
    }

    public static Path getDataDir(Context context) {
        return context.getFilesDir().toPath().resolve("data");
    }

    record DataCachedState(boolean present, boolean stale, boolean extracted) {

        public static final DataCachedState MISSING = new DataCachedState(false, false, false);

        public boolean isMissing() {
            return !present;
        }

        public boolean isPresent() {
            return present;
        }

        public boolean isExtracted() {
            return extracted;
        }

        public boolean isStale() {
            return stale;
        }

    }

}
