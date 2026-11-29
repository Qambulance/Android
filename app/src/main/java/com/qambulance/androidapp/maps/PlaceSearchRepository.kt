package com.qambulance.androidapp.maps

import com.qambulance.androidapp.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class PlaceSearchResult(
    val name: String,
    val secondaryText: String,
    val category: String?,
    val latitude: Double,
    val longitude: Double,
)

enum class MapStyleChoice(
    val title: String,
    val styleUrl: String?,
    val attribution: String,
) {
    STANDARD(
        AppStrings.standardMapStyle,
        "https://tiles.openfreemap.org/styles/bright",
        AppStrings.openFreeMapAttribution,
    ),
    LIGHT(
        AppStrings.lightMapStyle,
        "https://tiles.openfreemap.org/styles/positron",
        AppStrings.openFreeMapAttribution,
    ),
    DARK(
        AppStrings.darkMapStyle,
        "https://basemaps.cartocdn.com/gl/dark-matter-gl-style/style.json",
        AppStrings.cartoAttribution,
    ),
    SATELLITE(
        AppStrings.satelliteMapStyle,
        null,
        AppStrings.satelliteMapAttribution,
    ),
}

class PlaceSearchRepository(
    private val client: OkHttpClient =
        OkHttpClient
            .Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .callTimeout(15, TimeUnit.SECONDS)
            .build(),
    private val endpoint: String = "https://photon.komoot.io/api/",
) {
    private val cache = LinkedHashMap<String, List<PlaceSearchResult>>(32, .75f, true)

    suspend fun search(
        query: String,
        biasLatitude: Double? = null,
        biasLongitude: Double? = null,
    ): Result<List<PlaceSearchResult>> =
        withContext(Dispatchers.IO) {
            val normalized = query.trim().lowercase()
            if (normalized.length < 2) return@withContext Result.success(emptyList())
            val cacheKey = "$normalized:${biasLatitude?.let { "%.2f".format(it) }}:${biasLongitude?.let { "%.2f".format(it) }}"
            synchronized(cache) { cache[cacheKey]?.let { return@withContext Result.success(it) } }
            runCatching {
                val url =
                    endpoint
                        .toHttpUrl()
                        .newBuilder()
                        .addQueryParameter("q", query.trim())
                        .addQueryParameter("limit", "8")
                        .apply {
                            if (biasLatitude != null && biasLongitude != null) {
                                addQueryParameter("lat", biasLatitude.toString())
                                addQueryParameter("lon", biasLongitude.toString())
                            }
                        }.build()
                val request =
                    Request
                        .Builder()
                        .url(url)
                        .header("Accept", "application/geo+json")
                        .header("User-Agent", "Qambulance-Android/1.0 (place search)")
                        .build()
                client.newCall(request).execute().use { response ->
                    check(response.isSuccessful) { "Place search is unavailable (HTTP ${response.code})" }
                    val body = response.body.string()
                    val features = JSONObject(body).optJSONArray("features")
                    val results =
                        buildList {
                            for (index in 0 until (features?.length() ?: 0)) {
                                val feature = features?.optJSONObject(index) ?: continue
                                val geometry = feature.optJSONObject("geometry") ?: continue
                                val coordinates = geometry.optJSONArray("coordinates") ?: continue
                                if (coordinates.length() < 2) continue
                                val lon = coordinates.optDouble(0, Double.NaN)
                                val lat = coordinates.optDouble(1, Double.NaN)
                                if (!lat.isFinite() ||
                                    lat !in -90.0..90.0 ||
                                    !lon.isFinite() ||
                                    lon !in -180.0..180.0
                                ) {
                                    continue
                                }
                                val properties = feature.optJSONObject("properties") ?: JSONObject()
                                val name = properties.optString("name", "").trim()
                                if (name.isEmpty()) continue
                                val address =
                                    listOf("housenumber", "street", "district", "city", "state", "country")
                                        .mapNotNull { properties.optString(it, "").takeIf(String::isNotBlank) }
                                        .distinct()
                                        .joinToString(", ")
                                val category =
                                    properties.optString("osm_value", "").takeIf(String::isNotBlank)
                                        ?: properties.optString("type", "").takeIf(String::isNotBlank)
                                add(PlaceSearchResult(name, address, category, lat, lon))
                            }
                        }
                    synchronized(cache) {
                        cache[cacheKey] = results
                        while (cache.size > 50) cache.remove(cache.keys.first())
                    }
                    results
                }
            }
        }
}
