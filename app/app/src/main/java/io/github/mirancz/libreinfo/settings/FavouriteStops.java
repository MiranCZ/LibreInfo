package io.github.mirancz.libreinfo.settings;

public class FavouriteStops extends PreferenceFile {

    public FavouriteStops(String preferencesName) {
        super(preferencesName);
    }

    public boolean isFavourite(int stopId) {
        return get().getBoolean(stopId, false);
    }

    public void setFavourite(int stopId, boolean favourite) {
        get().putBoolean(stopId, favourite).flush();
    }

}
