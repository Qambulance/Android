package com.qambulance.androidapp.data.repository

import com.qambulance.androidapp.AppStrings
import com.qambulance.androidapp.data.model.Hospital
import com.qambulance.androidapp.data.model.LocationCoordinates
import com.qambulance.androidapp.data.model.QuickResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

interface IHospitalRepository {
    suspend fun getNearbyHospitals(location: LocationCoordinates): Result<QuickResponse>
}

class HospitalRepository(
    private val client: OkHttpClient = defaultOkHttpClient(),
    private val baseUrl: String = DEFAULT_BASE_URL,
) : IHospitalRepository {
    companion object {
        const val DEFAULT_BASE_URL = "https://qambulance-backend.de.deplexo.com"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        fun defaultOkHttpClient(): OkHttpClient =
            OkHttpClient
                .Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .callTimeout(90, TimeUnit.SECONDS)
                .build()

        fun parseQuickResponse(jsonString: String): QuickResponse {
            // 1. Try standard org.json if available and not a stub
            try {
                val json = JSONObject(jsonString)
                val ok = json.optBoolean("ok", false)
                val msg = json.optString("msg", "")
                val hospitalsArray = json.optJSONArray("hospitals")
                if (hospitalsArray != null) {
                    val list = mutableListOf<Hospital>()
                    for (i in 0 until hospitalsArray.length()) {
                        val item = hospitalsArray.optJSONObject(i) ?: continue
                        val name = item.optString("name", "").takeIf(String::isNotBlank) ?: continue
                        val lat = item.optDouble("latitude", Double.NaN)
                        val lon = item.optDouble("longitude", Double.NaN)
                        if (!lat.isFinite() ||
                            lat !in -90.0..90.0 ||
                            !lon.isFinite() ||
                            lon !in -180.0..180.0
                        ) {
                            continue
                        }
                        val distance = item.optLong("distance", 0L).coerceAtLeast(0L)
                        list.add(
                            Hospital(
                                name = name,
                                latitude = lat,
                                longitude = lon,
                                distance = distance,
                                phoneNumber = item.optString("phone_number", "").takeIf(String::isNotBlank),
                                directionsUrl = item.optString("directions_url", "").takeIf(String::isNotBlank),
                                address = item.optString("address", "").takeIf(String::isNotBlank),
                                facilityType = item.optString("facility_type", "").takeIf(String::isNotBlank),
                                emergencyDepartment = item.optString("emergency_department", "").takeIf(String::isNotBlank),
                                specialities = item.optString("specialities", "").takeIf(String::isNotBlank),
                            ),
                        )
                    }
                    if (ok || msg.isNotEmpty() || list.isNotEmpty()) {
                        list.sortBy { it.distance }
                        return QuickResponse(ok, list, msg)
                    }
                }
            } catch (_: Throwable) {
                // Ignore and proceed to pure Kotlin fallback
            }

            // 2. Pure Kotlin fallback parser for JVM tests and resilience
            val okRegex = """"ok"\s*:\s*(true|false)""".toRegex()
            val msgRegex = """"msg"\s*:\s*"([^"]*)"""".toRegex()
            val ok =
                okRegex
                    .find(jsonString)
                    ?.groupValues
                    ?.get(1)
                    ?.toBooleanStrictOrNull() ?: false
            val msg =
                msgRegex
                    .find(jsonString)
                    ?.groupValues
                    ?.get(1)
                    .orEmpty()

            val hospitalsList = mutableListOf<Hospital>()
            val hospitalBlockRegex = """\{[^{}]*"name"\s*:\s*"([^"]+)"[^{}]*\}""".toRegex()
            val latRegex = """"latitude"\s*:\s*([0-9.-]+)""".toRegex()
            val lonRegex = """"longitude"\s*:\s*([0-9.-]+)""".toRegex()
            val distRegex = """"distance"\s*:\s*([0-9]+)""".toRegex()

            fun stringValue(
                block: String,
                key: String,
            ): String? =
                """"${Regex.escape(key)}"\s*:\s*"((?:\\.|[^"\\])*)"""
                    .toRegex()
                    .find(block)
                    ?.groupValues
                    ?.get(1)
                    ?.replace("\\\"", "\"")
                    ?.takeIf(String::isNotBlank)

            for (match in hospitalBlockRegex.findAll(jsonString)) {
                val block = match.value
                val name = match.groupValues[1]
                val lat =
                    latRegex
                        .find(block)
                        ?.groupValues
                        ?.get(1)
                        ?.toDoubleOrNull()
                val lon =
                    lonRegex
                        .find(block)
                        ?.groupValues
                        ?.get(1)
                        ?.toDoubleOrNull()
                if (lat == null ||
                    lon == null ||
                    !lat.isFinite() ||
                    lat !in -90.0..90.0 ||
                    !lon.isFinite() ||
                    lon !in -180.0..180.0
                ) {
                    continue
                }
                val dist =
                    distRegex
                        .find(block)
                        ?.groupValues
                        ?.get(1)
                        ?.toLongOrNull() ?: 0L
                hospitalsList.add(
                    Hospital(
                        name = name,
                        latitude = lat,
                        longitude = lon,
                        distance = dist,
                        phoneNumber = stringValue(block, "phone_number"),
                        directionsUrl = stringValue(block, "directions_url"),
                        address = stringValue(block, "address"),
                        facilityType = stringValue(block, "facility_type"),
                        emergencyDepartment = stringValue(block, "emergency_department"),
                        specialities = stringValue(block, "specialities"),
                    ),
                )
            }
            hospitalsList.sortBy { it.distance }
            return QuickResponse(ok = ok, hospitals = hospitalsList, msg = msg)
        }
    }

    override suspend fun getNearbyHospitals(location: LocationCoordinates): Result<QuickResponse> =
        withContext(Dispatchers.IO) {
            val jsonPayload = """{"location":{"latitude":${location.latitude},"longitude":${location.longitude}}}"""

            val request =
                Request
                    .Builder()
                    .url("$baseUrl/quick")
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .post(jsonPayload.toRequestBody(JSON_MEDIA_TYPE))
                    .build()

            try {
                client.newCall(request).execute().use { response ->
                    val responseBody = response.body.string()
                    if (responseBody.isEmpty()) {
                        return@withContext Result.failure(IOException(AppStrings.emptyServerResponse.format(response.code)))
                    }

                    try {
                        val quickResponse = parseQuickResponse(responseBody)
                        if (quickResponse.ok) {
                            Result.success(quickResponse)
                        } else {
                            Result.failure(
                                ServerApiException(quickResponse.msg.ifEmpty { AppStrings.serverReturnedFailure }, quickResponse),
                            )
                        }
                    } catch (e: Exception) {
                        Result.failure(IOException(AppStrings.responseParseFailed.format(e.message), e))
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}

class ServerApiException(
    message: String,
    val response: QuickResponse,
) : IOException(message)
