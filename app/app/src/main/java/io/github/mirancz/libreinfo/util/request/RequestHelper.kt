package io.github.mirancz.libreinfo.util.request

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import io.github.mirancz.libreinfo.BuildConfig
import io.github.mirancz.libreinfo.activity.SearchOption
import io.github.mirancz.libreinfo.exception.AppError
import io.github.mirancz.libreinfo.exception.RequestException
import io.github.mirancz.libreinfo.parsing.types.dto.ReleaseInfoResponse
import io.github.mirancz.libreinfo.parsing.types.dto.StopDelaysResponse
import io.github.mirancz.libreinfo.parsing.types.response.ConnectionsResponse
import io.github.mirancz.libreinfo.parsing.types.response.DataInfoResponse
import io.github.mirancz.libreinfo.parsing.types.response.DiversionsResponse
import io.github.mirancz.libreinfo.parsing.types.response.EventsResponse
import io.github.mirancz.libreinfo.parsing.types.response.NewsResponse
import io.github.mirancz.libreinfo.parsing.types.response.RouteDelaysResponse
import io.github.mirancz.libreinfo.parsing.types.response.RoutePathResponse
import io.github.mirancz.libreinfo.parsing.types.response.ServerDeparturesResponse
import io.github.mirancz.libreinfo.parsing.types.response.VehicleInfoResponse
import io.github.mirancz.libreinfo.parsing.types.response.VehiclesResponse
import io.github.mirancz.libreinfo.parsing.types.response.VersionInfoResponse
import io.github.mirancz.libreinfo.model.Stop
import io.github.mirancz.libreinfo.util.AppLog
import io.github.mirancz.libreinfo.util.IOUtil
import io.github.mirancz.libreinfo.util.json
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.serializer
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStream
import java.net.SocketTimeoutException
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

object RequestHelper {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private var requestCache: ConcurrentHashMap<String, Pair<Any, Long>> = ConcurrentHashMap()

    @Throws(RequestException::class)
    @JvmStatic
    fun getLastStaticUpdate(context: Context): Long {
        return makeRequest<DataInfoResponse>(context, Endpoint.STATIC_GTFS.resolve("info")).lastUpdated
    }

    @JvmStatic
    @Throws(RequestException::class)
    fun getData(context: Context): InputStream {
        return readUrl(context, Endpoint.STATIC_GTFS.resolve("data"))
    }


    @Throws(RequestException::class)
    fun getNews(context: Context, force: Boolean = false): NewsResponse {
        return makeOwnCachedRequest(context, "news", 60, force)
    }

    @Throws(RequestException::class)
    fun getEvents(context: Context, force: Boolean = false): EventsResponse {
        return makeOwnCachedRequest(context, "events", 30, force)
    }

    @Throws(RequestException::class)
    fun getDiversions(context: Context, force: Boolean = false): DiversionsResponse {
        return makeOwnCachedRequest(context, "diversions", 120, force)
    }

    @Throws(RequestException::class)
    fun getRoutePath(context: Context, serviceId: Int, lineId: Int, routeId: Int ,cacheTtl: Int = 300, force: Boolean = false): RoutePathResponse {
        return makeOwnCachedRequest(context, "routePath?serviceId=$serviceId&lineId=$lineId&routeId=$routeId", cacheTtl, force)
    }

    @Throws(RequestException::class)
    fun getRouteDelays(context: Context, cacheTtl: Int = 30, force: Boolean = false): RouteDelaysResponse {
        return makeOwnCachedRequest(context, "routeDelays", cacheTtl, force)
    }

    @JvmStatic
    @Throws(RequestException::class)
    fun getVehicles(context: Context, force: Boolean = false): VehiclesResponse {
        return makeOwnCachedRequest(context, "vehicles", 5, force)
    }

    @Throws(RequestException::class)
    fun getVehicleInfo(context: Context, lineId: Int, routeId: Int): VehicleInfoResponse {
        return makeOwnRequest(
            context,
            "vehicleInfo?lineId=$lineId&routeId=$routeId"
        )
    }

    @Throws(RequestException::class)
    fun getDepartures(context: Context, stopId: Short): ServerDeparturesResponse {
        return makeOwnRequest(
            context,
            "departures?stopId=${stopId}"
        )
    }


    @Throws(RequestException::class)
    fun getStopDelays(context: Context, stopId: Int): StopDelaysResponse {
        return getStopDelays(context, stopId.toShort())
    }

    @Throws(RequestException::class)
    fun getStopDelays(context: Context, stopId: Short): StopDelaysResponse {
        return makeOwnRequest(
            context,
            "stopDelays?stopId=${stopId}"
        )
    }


    @Serializable
    sealed interface ConnectionPoint {

        @Serializable
        data class Stop(val stop: io.github.mirancz.libreinfo.model.Stop) : ConnectionPoint {
            override fun toSearchOption(): SearchOption {
                return SearchOption.PickedStop(stop)
            }
        }

        @Serializable
        data class Location(val latitude: Double, val longitude: Double) : ConnectionPoint {
            override fun toSearchOption(): SearchOption {
                TODO("refactor like this whole thing aaaagh")
            }
        }

        @Serializable
        data class UserLocation(val latitude: Double, val longitude: Double) : ConnectionPoint {
            override fun toSearchOption(): SearchOption {
                return SearchOption.UserLocation
            }
        }

        fun toSearchOption(): SearchOption

    }

    @Throws(RequestException::class)
    fun findConnections(
        context: Context,
        fromStop: ConnectionPoint,
        toStop: ConnectionPoint,
        time: String?,
        isArrival: Boolean,
        cursor: String? = null
    ): ConnectionsResponse {
        val cursorParam = cursor?.let { "&pageCursor=${Uri.encode(it)}" } ?: ""

        val fromStr = when (fromStop) {
            is ConnectionPoint.Location -> "fromLocation=${fromStop.latitude},${fromStop.longitude}"
            is ConnectionPoint.UserLocation -> "fromLocation=${fromStop.latitude},${fromStop.longitude}"
            is ConnectionPoint.Stop -> "fromStop=${fromStop.stop.getParentStationStr()}"
        }

        val toStr = when (toStop) {
            is ConnectionPoint.Location -> "toLocation=${toStop.latitude},${toStop.longitude}"
            is ConnectionPoint.UserLocation -> "toLocation=${toStop.latitude},${toStop.longitude}"
            is ConnectionPoint.Stop -> "toStop=${toStop.stop.getParentStationStr()}"
        }

        return makeOwnRequest(
            context,
            "findConnections?$fromStr&$toStr&time=$time&arriveBy=$isArrival$cursorParam"
        )
    }

    @JvmStatic
    @Throws(RequestException::class)
    fun getLatestReleaseInfo(context: Context): ReleaseInfoResponse {
        return makeRequest(
            context,
            Endpoint.GITHUB_API.resolve("repos", "MiranCZ", "LibreInfo", "releases", "latest")
        )
    }

    @JvmStatic
    @Throws(RequestException::class)
    fun getVersionInfo(context: Context, versionUrl: String): VersionInfoResponse {
        return makeRequest(context, Endpoint(versionUrl, EndpointName.Literal("Release version meta")))
    }

    @JvmStatic
    @Throws(RequestException::class)
    fun <T> readJsonUrl(
        context: Context,
        URL: String,
        endpointName: String,
        deserializer: DeserializationStrategy<T>
    ): T {
        return makeRequest(context, Endpoint(URL, EndpointName.Literal(endpointName)), deserializer)
    }

    @JvmStatic
    @Throws(RequestException::class)
    fun readUrl(context: Context, URL: String, endpointName: String): InputStream {
        return readUrl(context, Endpoint(URL, EndpointName.Literal(endpointName)))
    }

    @Throws(RequestException::class)
    private inline fun <reified T> makeOwnCachedRequest(context: Context, endpoint: String, cacheAliveSec: Int, forceRequest: Boolean): T {
        val key = T::class.qualifiedName + "%" + endpoint

        val cached = requestCache[key]
        if (cached != null && !forceRequest) {
            val value = cached.first
            val created = cached.second

            if ((System.currentTimeMillis() - created)/1000 < cacheAliveSec) {
                if (value is T) {
                    return value as T
                }
            }
        }

        val requestResult: T = makeRequest(context, Endpoint.APP_SERVER.resolve(endpoint))

        requestCache[key] = Pair(requestResult as Any, System.currentTimeMillis())

        return requestResult
    }

    @Throws(RequestException::class)
    private inline fun <reified T> makeRequest(context: Context, endpoint: Endpoint): T =
        makeRequest(context, endpoint, serializer<T>())

    @Throws(RequestException::class)
    private inline fun <reified T> makeOwnRequest(context: Context, endpoint: String): T =
        makeRequest(context, Endpoint.APP_SERVER.resolve(endpoint))

    @Throws(RequestException::class)
    private fun <T> makeOwnRequest(
        context: Context,
        endpoint: String,
        deserializer: DeserializationStrategy<T>
    ): T {
        val resolved = Endpoint.APP_SERVER.resolve(endpoint)
        return makeRequest(context, resolved, deserializer)
    }

    @Throws(RequestException::class)
    private fun <T> makeRequest(
        context: Context,
        endpoint: Endpoint,
        deserializer: DeserializationStrategy<T>
    ): T {

        println("REQUESTING $endpoint")

        try {
            readUrl(context, endpoint).use { stream ->
                val output = String(IOUtil.readAllBytes(stream), StandardCharsets.UTF_8)

                if (output.isBlank()) {
                    throw RequestException(AppError.ReadFailed(endpoint.name))
                }

                return json.decodeFromString(deserializer, output)
            }
        } catch (e: RequestException) {
            throw e
        } catch (e: SerializationException) {
            AppLog.e("Failed to parse response from " + endpoint.url, e)
            throw RequestException(AppError.InvalidResponse(endpoint.name), e)
        } catch (e: IOException) {
            AppLog.e("IO error reading from " + endpoint.url, e)
            throw RequestException(AppError.ReadFailed(endpoint.name), e)
        } catch (e: Exception) {
            AppLog.e("Unexpected error reading from " + endpoint.url, e)
            throw RequestException(AppError.UnknownRequest(endpoint.name), e)
        }
    }

    @Throws(RequestException::class)
    private fun readUrl(context: Context, endpoint: Endpoint): InputStream {
        if (!hasNetwork(context)) {
            AppLog.d("assuming network is unreachable for " + endpoint.url)
            throw RequestException(AppError.Offline(endpoint.name))
        }

        // TODO make this into a setting
        val timeoutMs = 10000L

        val request = Request.Builder()
            .url(endpoint.url)
            .header("User-Agent", getUserAgent())
            .header("X-App-Version", BuildConfig.VERSION_CODE.toString())
            .build()

        val call = httpClient.newBuilder()
            .connectTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .readTimeout(timeoutMs, TimeUnit.MILLISECONDS)
            .build()
            .newCall(request)

        val deadline = System.currentTimeMillis() + timeoutMs

        try {
            var response = call.execute()

            // retry for "too many requests"
            while (response.code == 429) {
                val remainingMs = deadline - System.currentTimeMillis()
                if (remainingMs <= 0) break

                val retryAfterStr = response.header("Retry-After")

                if (retryAfterStr?.toLongOrNull() == null) break

                val waitMs = retryAfterStr.toLong() * 1000

                if (remainingMs < waitMs) break

                response.close()

                Thread.sleep(waitMs)
                response = call.clone().execute()

            }

            if (response.code == 410) {
                response.close()
                throw RequestException(AppError.OldClient(endpoint.name))
            }

            if (!response.isSuccessful) {
                val code = response.code
                response.close()
                throw RequestException(AppError.HttpStatus(endpoint.name, code))
            }

            return response.body.byteStream()
        } catch (e: SocketTimeoutException) {
            throw RequestException(AppError.Timeout(endpoint.name, (timeoutMs / 1000).toInt()), e)
        } catch (e: IOException) {
            AppLog.e("Failed to reach " + endpoint.url, e)
            throw RequestException(AppError.Unreachable(endpoint.name), e)
        }
    }

    private fun getUserAgent(): String {
        if (BuildConfig.DEBUG) {
            return "LibreInfo-DEBUG"
        }

        return "LibreInfo-v${BuildConfig.VERSION_NAME}-${BuildConfig.FLAVOR}"
    }

    private fun hasNetwork(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager?

        if (cm == null) return true //not sure if its safe to assume wifi is not connected here


        val network = cm.getActiveNetwork()
        if (network == null) return false

        val capabilities = cm.getNetworkCapabilities(network)

        return capabilities != null && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}