package com.qambulance.qambulance.data

import com.qambulance.qambulance.data.model.LocationCoordinates
import com.qambulance.qambulance.data.repository.HospitalRepository
import com.qambulance.qambulance.data.repository.HttpStatusException
import com.qambulance.qambulance.data.repository.ServerApiException
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.concurrent.TimeUnit

class HospitalRepositoryTest {
    private lateinit var mockWebServer: MockWebServer
    private lateinit var repository: HospitalRepository

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()

        val okHttpClient =
            OkHttpClient
                .Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(5, TimeUnit.SECONDS)
                .build()

        val baseUrl = mockWebServer.url("/").toString().removeSuffix("/")
        repository = HospitalRepository(client = okHttpClient, baseUrl = baseUrl)
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun getNearbyHospitals_sendsValidPostRequestWithLocationPayload() =
        runBlocking {
            val jsonResponse =
                """
                {
                    "ok": true,
                    "msg": "Successfully returned hospitals",
                    "hospitals": [
                        {
                            "name": "Charité Mitte",
                            "latitude": 52.5255,
                            "longitude": 13.3850,
                            "distance": 450,
                            "phone_number": "+49 30 45050",
                            "directions_url": "https://www.google.com/maps/dir/?api=1&destination=52.5255,13.385",
                            "address": "Charitéplatz 1, Berlin",
                            "facility_type": "hospital",
                            "emergency_department": "yes",
                            "specialities": "cardiology"
                        }
                    ]
                }
                """.trimIndent()

            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(jsonResponse),
            )

            val result = repository.getNearbyHospitals(LocationCoordinates(52.5200, 13.4050))
            val recordedRequest = mockWebServer.takeRequest(5, TimeUnit.SECONDS)

            assertNotNull(recordedRequest)
            assertEquals("POST", recordedRequest?.method)
            assertEquals("/quick", recordedRequest?.path)
            assertTrue(recordedRequest?.getHeader("Content-Type")?.contains("application/json") == true)

            val bodyString = recordedRequest?.body?.readUtf8().orEmpty()
            assertTrue(bodyString.contains("\"location\""))
            assertTrue(bodyString.contains("52.52"))
            assertTrue(bodyString.contains("13.405"))

            assertTrue(result.isSuccess)
            val response = result.getOrThrow()
            assertTrue(response.ok)
            assertEquals(1, response.hospitals.size)
            assertEquals("Charité Mitte", response.hospitals[0].name)
            assertEquals(450L, response.hospitals[0].distance)
            assertEquals("450 m", response.hospitals[0].formattedDistance)
            assertEquals("+49 30 45050", response.hospitals[0].phoneNumber)
            assertEquals("Charitéplatz 1, Berlin", response.hospitals[0].address)
            assertEquals("hospital", response.hospitals[0].facilityType)
            assertEquals("yes", response.hospitals[0].emergencyDepartment)
            assertEquals("cardiology", response.hospitals[0].specialities)
        }

    @Test
    fun getNearbyHospitals_sortsHospitalsByDistanceAscending() =
        runBlocking {
            val jsonResponse =
                """
                {
                    "ok": true,
                    "msg": "Successfully returned hospitals",
                    "hospitals": [
                        {
                            "name": "Far Hospital",
                            "latitude": 52.5500,
                            "longitude": 13.4500,
                            "distance": 3200
                        },
                        {
                            "name": "Near Hospital",
                            "latitude": 52.5210,
                            "longitude": 13.4060,
                            "distance": 180
                        },
                        {
                            "name": "Medium Hospital",
                            "latitude": 52.5300,
                            "longitude": 13.4200,
                            "distance": 1250
                        }
                    ]
                }
                """.trimIndent()

            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(jsonResponse),
            )

            val result = repository.getNearbyHospitals(LocationCoordinates(52.5200, 13.4050))
            assertTrue(result.isSuccess)
            val hospitals = result.getOrThrow().hospitals

            assertEquals(3, hospitals.size)
            assertEquals("Near Hospital", hospitals[0].name)
            assertEquals(180L, hospitals[0].distance)
            assertEquals("180 m", hospitals[0].formattedDistance)

            assertEquals("Medium Hospital", hospitals[1].name)
            assertEquals(1250L, hospitals[1].distance)
            assertEquals("1.3 km", hospitals[1].formattedDistance)

            assertEquals("Far Hospital", hospitals[2].name)
            assertEquals(3200L, hospitals[2].distance)
            assertEquals("3.2 km", hospitals[2].formattedDistance)
        }

    @Test
    fun getNearbyHospitals_handlesOverpassFailureResponse() =
        runBlocking {
            val failureJson =
                """
                {
                    "ok": false,
                    "hospitals": [],
                    "msg": "Failed to contact Overpass API"
                }
                """.trimIndent()

            repeat(16) {
                mockWebServer.enqueue(
                    MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(failureJson),
                )
            }

            val result = repository.getNearbyHospitals(LocationCoordinates(52.5200, 13.4050))
            assertTrue(result.isFailure)
            assertEquals(16, mockWebServer.requestCount)

            val exception = result.exceptionOrNull()
            assertTrue(exception is ServerApiException)
            val serverException = exception as ServerApiException
            assertEquals("Failed to contact Overpass API", serverException.message)
            assertFalse(serverException.response.ok)
            assertTrue(serverException.response.hospitals.isEmpty())
        }

    @Test
    fun getNearbyHospitals_retriesTransientHttpFailureAndSucceeds() =
        runBlocking {
            val successJson = """{"ok":true,"msg":"ok","hospitals":[]}"""
            mockWebServer.enqueue(MockResponse().setResponseCode(503))
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(successJson),
            )

            val result = repository.getNearbyHospitals(LocationCoordinates(52.5200, 13.4050))

            assertTrue(result.isSuccess)
            assertEquals(2, mockWebServer.requestCount)
        }

    @Test
    fun getNearbyHospitals_retriesTimeoutAndSucceeds() =
        runBlocking {
            mockWebServer.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":true,"msg":"ok","hospitals":[]}"""),
            )
            repository =
                HospitalRepository(
                    client = OkHttpClient.Builder().readTimeout(100, TimeUnit.MILLISECONDS).build(),
                    baseUrl = mockWebServer.url("/").toString().removeSuffix("/"),
                )

            val result = repository.getNearbyHospitals(LocationCoordinates(52.5200, 13.4050))

            assertTrue(result.isSuccess)
            assertEquals(2, mockWebServer.requestCount)
        }

    @Test
    fun getNearbyHospitals_doesNotRetryForbiddenResponse() =
        runBlocking {
            mockWebServer.enqueue(MockResponse().setResponseCode(403).setBody("Forbidden"))
            mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true,"hospitals":[]}"""))

            val result = repository.getNearbyHospitals(LocationCoordinates(52.5200, 13.4050))

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is HttpStatusException)
            assertEquals(403, (result.exceptionOrNull() as HttpStatusException).statusCode)
            assertEquals(1, mockWebServer.requestCount)
        }

    @Test
    fun getNearbyHospitals_doesNotRetryForbiddenErrorReportedByApi() =
        runBlocking {
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":false,"hospitals":[],"msg":"Overpass returned 403 Forbidden"}"""),
            )
            mockWebServer.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true,"hospitals":[]}"""))

            val result = repository.getNearbyHospitals(LocationCoordinates(52.5200, 13.4050))

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is ServerApiException)
            assertEquals(1, mockWebServer.requestCount)
        }

    @Test
    fun getNearbyHospitals_handlesMethodNotAllowedResponse() =
        runBlocking {
            val methodNotAllowedJson =
                """
                {
                    "ok": false,
                    "hospitals": [],
                    "msg": "Invalid method GET, use POST"
                }
                """.trimIndent()

            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(405)
                    .setHeader("Content-Type", "application/json")
                    .setBody(methodNotAllowedJson),
            )

            val result = repository.getNearbyHospitals(LocationCoordinates(52.5200, 13.4050))
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull() is HttpStatusException)
            assertEquals(405, (result.exceptionOrNull() as HttpStatusException).statusCode)
            assertEquals(1, mockWebServer.requestCount)
        }
}
