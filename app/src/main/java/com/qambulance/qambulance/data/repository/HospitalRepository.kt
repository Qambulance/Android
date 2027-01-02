package com.qambulance.qambulance.data.repository

import com.qambulance.qambulance.AppStrings
import com.qambulance.qambulance.data.model.Hospital
import com.qambulance.qambulance.data.model.LocationCoordinates
import com.qambulance.qambulance.data.model.QuickResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import timber.log.Timber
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
        private const val INITIAL_ATTEMPTS = 6
        private const val TOTAL_ATTEMPTS = 16
        private const val RETRY_DELAY_MILLIS = 3_000L
        private val CLIENT_ERROR_CODE_REGEX = Regex("""\b4\d{2}\b""")
        private val TERMINAL_API_ERROR_REGEX =
            Regex("""\b(forbidden|unauthorized|method not allowed|invalid method|bad request|not found)\b""", RegexOption.IGNORE_CASE)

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

            var lastFailure: IOException? = null
            for (attempt in 1..TOTAL_ATTEMPTS) {
                currentCoroutineContext().ensureActive()
                val result = executeRequest(request)
                val failure = result.exceptionOrNull() as? IOException ?: return@withContext result

                if (!shouldRetry(failure)) {
                    Timber.tag("HospitalRepository").w(
                        failure,
                        "Hospital request stopped at attempt %d/%d after a non-retryable failure",
                        attempt,
                        TOTAL_ATTEMPTS,
                    )
                    return@withContext Result.failure(failure)
                }

                lastFailure = failure
                if (attempt == TOTAL_ATTEMPTS) {
                    Timber.tag("HospitalRepository").w(failure, "Hospital request failed after %d attempts", TOTAL_ATTEMPTS)
                    return@withContext Result.failure(failure)
                }

                Timber.tag("HospitalRepository").i(
                    "Hospital request attempt %d/%d failed (%s); retrying",
                    attempt,
                    TOTAL_ATTEMPTS,
                    failure.message ?: failure.javaClass.simpleName,
                )
                if (attempt == INITIAL_ATTEMPTS) {
                    Timber.tag("HospitalRepository").i("Waiting %d ms before the final retry phase", RETRY_DELAY_MILLIS)
                    delay(RETRY_DELAY_MILLIS)
                }
            }
            Result.failure(lastFailure ?: IOException(AppStrings.serverReturnedFailure))
        }

    private fun executeRequest(request: Request): Result<QuickResponse> =
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return Result.failure(HttpStatusException(response.code, response.message.ifBlank { "HTTP ${response.code}" }))
                }

                val responseBody = response.body.string()
                if (responseBody.isEmpty()) {
                    return Result.failure(IOException(AppStrings.emptyServerResponse.format(response.code)))
                }

                val quickResponse = parseQuickResponse(responseBody)
                if (quickResponse.ok) {
                    Result.success(quickResponse)
                } else {
                    Result.failure(
                        ServerApiException(quickResponse.msg.ifEmpty { AppStrings.serverReturnedFailure }, quickResponse),
                    )
                }
            }
        } catch (e: IOException) {
            Result.failure(e)
        }

    private fun shouldRetry(failure: IOException): Boolean =
        when (failure) {
            is HttpStatusException -> failure.statusCode == 408 || failure.statusCode in 500..599
            is ServerApiException -> !isTerminalApiFailure(failure.message.orEmpty())
            else -> true
        }

    private fun isTerminalApiFailure(message: String): Boolean =
        CLIENT_ERROR_CODE_REGEX
            .findAll(message)
            .any { it.value != "408" } ||
            TERMINAL_API_ERROR_REGEX.containsMatchIn(message)
}

class HttpStatusException(
    val statusCode: Int,
    message: String,
) : IOException(message)

class ServerApiException(
    message: String,
    val response: QuickResponse,
) : IOException(message)
