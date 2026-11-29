package com.qambulance.androidapp.ui

import com.qambulance.androidapp.data.model.Hospital
import com.qambulance.androidapp.data.model.LocationCoordinates
import com.qambulance.androidapp.data.model.QuickResponse
import com.qambulance.androidapp.data.repository.IHospitalRepository
import com.qambulance.androidapp.location.ILocationProvider
import com.qambulance.androidapp.location.InMemoryLocationPreferencesStore
import com.qambulance.androidapp.location.LocationAppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private class FakeHospitalRepository(
        var resultToReturn: Result<QuickResponse> =
            Result.success(
                QuickResponse(
                    ok = true,
                    hospitals =
                        listOf(
                            Hospital("Hospital A", 52.51, 13.41, 300),
                            Hospital("Hospital B", 52.52, 13.42, 900),
                        ),
                    msg = "Successfully returned hospitals",
                ),
            ),
    ) : IHospitalRepository {
        var requestedLocation: LocationCoordinates? = null

        override suspend fun getNearbyHospitals(location: LocationCoordinates): Result<QuickResponse> {
            requestedLocation = location
            return resultToReturn
        }
    }

    private class FakeLocationProvider(
        private val location: LocationCoordinates? = LocationCoordinates(52.5200, 13.4050),
        private val permissionGranted: Boolean = true,
        private val locationEnabled: Boolean = true,
    ) : ILocationProvider {
        override fun hasLocationPermission() = permissionGranted

        override fun isLocationEnabled() = locationEnabled

        override suspend fun getCurrentLocation(allowRecentFix: Boolean) = location
    }

    @Test
    fun initialState_hasLoadingScreenActiveAndNoAssumedLocation() {
        val fakeRepo = FakeHospitalRepository()
        val viewModel = MainViewModel(repository = fakeRepo, locationProvider = null)

        val state = viewModel.uiState.value
        assertTrue(state.isLoadingScreen)
        assertFalse(state.isRequestingHospitals)
        assertFalse(state.isHospitalListVisible)
        assertNull(state.selectedHospital)
        assertNull(state.userLocation)
        assertTrue(state.hospitals.isEmpty())
    }

    @Test
    fun dismissLoadingScreen_setsLoadingScreenToFalse() {
        val fakeRepo = FakeHospitalRepository()
        val viewModel = MainViewModel(repository = fakeRepo, locationProvider = null)

        assertTrue(viewModel.uiState.value.isLoadingScreen)
        viewModel.dismissLoadingScreen()
        assertFalse(viewModel.uiState.value.isLoadingScreen)
    }

    @Test
    fun callAmbulanceQuick_success_populatesHospitalsAndUpdatesStatus() =
        runTest {
            val testHospitals =
                listOf(
                    Hospital("Hospital Alpha", 52.515, 13.415, 250),
                    Hospital("Hospital Beta", 52.525, 13.425, 850),
                )
            val fakeRepo =
                FakeHospitalRepository(
                    resultToReturn =
                        Result.success(
                            QuickResponse(ok = true, hospitals = testHospitals, msg = "Success"),
                        ),
                )
            val viewModel = MainViewModel(repository = fakeRepo, locationProvider = FakeLocationProvider())

            viewModel.callAmbulanceQuick()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isRequestingHospitals)
            assertEquals(2, state.hospitals.size)
            assertEquals("Hospital Alpha", state.hospitals[0].name)
            assertEquals("Hospital Beta", state.hospitals[1].name)
            assertEquals(LocationCoordinates(52.5200, 13.4050), fakeRepo.requestedLocation)
            assertEquals("Found 2 nearby hospitals.", state.statusMessage)
            assertNull(state.errorMessage)
        }

    @Test
    fun callAmbulanceQuick_failure_leavesHospitalsEmptyAndSetsErrorMessage() =
        runTest {
            val fakeRepo =
                FakeHospitalRepository(
                    resultToReturn = Result.failure(IOException("Failed to contact Overpass API")),
                )
            val viewModel = MainViewModel(repository = fakeRepo, locationProvider = FakeLocationProvider())

            viewModel.callAmbulanceQuick()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isRequestingHospitals)
            assertTrue(state.hospitals.isEmpty())
            assertTrue(state.errorMessage?.contains("Failed to contact Overpass API") == true)
        }

    @Test
    fun callAmbulanceQuick_emptySuccess_leavesHospitalsEmpty() =
        runTest {
            val fakeRepo =
                FakeHospitalRepository(
                    resultToReturn =
                        Result.success(
                            QuickResponse(ok = true, hospitals = emptyList(), msg = "Successfully returned hospitals"),
                        ),
                )
            val viewModel = MainViewModel(repository = fakeRepo, locationProvider = FakeLocationProvider())

            viewModel.callAmbulanceQuick()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isRequestingHospitals)
            assertTrue(state.hospitals.isEmpty())
            assertEquals("No hospitals found nearby. Try another location.", state.statusMessage)
            assertNull(state.errorMessage)
        }

    @Test
    fun callAmbulanceQuick_withoutLocation_doesNotCallRepository() =
        runTest {
            val fakeRepo = FakeHospitalRepository()
            val viewModel =
                MainViewModel(
                    repository = fakeRepo,
                    locationProvider = FakeLocationProvider(location = null),
                )

            viewModel.callAmbulanceQuick()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isRequestingHospitals)
            assertNull(state.userLocation)
            assertNull(fakeRepo.requestedLocation)
            assertTrue(state.errorMessage?.contains("couldn't get your location") == true)
        }

    @Test
    fun callAmbulanceQuick_usesSavedManualCoordinatesWhenDeviceLocationUnavailable() =
        runTest {
            val manualLocation = LocationCoordinates(-33.8688, 151.2093)
            val fakeRepo = FakeHospitalRepository()
            val viewModel =
                MainViewModel(
                    repository = fakeRepo,
                    locationProvider = FakeLocationProvider(permissionGranted = false),
                    locationPreferencesStore =
                        InMemoryLocationPreferencesStore(
                            LocationAppPreferences(manualLocation = manualLocation),
                        ),
                )

            viewModel.callAmbulanceQuick()
            advanceUntilIdle()

            assertEquals(manualLocation, fakeRepo.requestedLocation)
            assertEquals(manualLocation, viewModel.uiState.value.userLocation)
            assertTrue(viewModel.uiState.value.isUsingManualLocation)
            assertFalse(viewModel.uiState.value.showPermissionDialog)
        }

    @Test
    fun callAmbulanceQuick_usesManualCoordinatesWhenPreferenceIsEnabled() =
        runTest {
            val manualLocation = LocationCoordinates(35.6762, 139.6503)
            val fakeRepo = FakeHospitalRepository()
            val viewModel =
                MainViewModel(
                    repository = fakeRepo,
                    locationProvider = FakeLocationProvider(),
                    locationPreferencesStore =
                        InMemoryLocationPreferencesStore(
                            LocationAppPreferences(
                                manualLocation = manualLocation,
                                preferManualLocation = true,
                            ),
                        ),
                )

            viewModel.callAmbulanceQuick()
            advanceUntilIdle()

            assertEquals(manualLocation, fakeRepo.requestedLocation)
            assertTrue(viewModel.uiState.value.isUsingManualLocation)
        }

    @Test
    fun searchHospitalsAt_usesPlaceCoordinatesWithoutChangingSavedManualLocation() =
        runTest {
            val savedLocation = LocationCoordinates(35.6762, 139.6503)
            val placeLocation = LocationCoordinates(48.8584, 2.2945)
            val store =
                InMemoryLocationPreferencesStore(
                    LocationAppPreferences(manualLocation = savedLocation),
                )
            val fakeRepo = FakeHospitalRepository()
            val viewModel =
                MainViewModel(
                    repository = fakeRepo,
                    locationProvider = FakeLocationProvider(),
                    locationPreferencesStore = store,
                )

            viewModel.searchHospitalsAt(placeLocation, "Eiffel Tower")
            advanceUntilIdle()

            assertEquals(placeLocation, fakeRepo.requestedLocation)
            assertEquals("Eiffel Tower", viewModel.uiState.value.searchOriginName)
            assertEquals(placeLocation, viewModel.uiState.value.userLocation)
            assertEquals(savedLocation, store.load().manualLocation)

            viewModel.clearSearchOrigin()
            advanceUntilIdle()
            assertNull(viewModel.uiState.value.searchOriginName)
            assertEquals(LocationCoordinates(52.5200, 13.4050), viewModel.uiState.value.userLocation)
        }

    @Test
    fun searchHospitalsAt_rejectsInvalidCoordinates() =
        runTest {
            val fakeRepo = FakeHospitalRepository()
            val viewModel = MainViewModel(repository = fakeRepo, locationProvider = null)

            viewModel.searchHospitalsAt(LocationCoordinates(91.0, 0.0), "Invalid place")
            advanceUntilIdle()

            assertNull(fakeRepo.requestedLocation)
            assertEquals("This place has invalid coordinates and cannot be searched.", viewModel.uiState.value.errorMessage)
        }

    @Test
    fun saveManualLocation_rejectsCoordinatesOutsideWorldBounds() {
        val store = InMemoryLocationPreferencesStore()
        val viewModel =
            MainViewModel(
                repository = FakeHospitalRepository(),
                locationProvider = null,
                locationPreferencesStore = store,
            )

        assertFalse(viewModel.saveManualLocation("91", "0"))
        assertFalse(viewModel.saveManualLocation("0", "181"))
        assertNull(store.load().manualLocation)
    }

    @Test
    fun selectHospital_showsIndividualVisualAndHidesGeneralList() {
        val fakeRepo = FakeHospitalRepository()
        val viewModel = MainViewModel(repository = fakeRepo, locationProvider = null)
        val hospital = Hospital("Test Hospital", 52.5, 13.4, 500)

        viewModel.setHospitalListVisible(true)
        assertTrue(viewModel.uiState.value.isHospitalListVisible)

        // Selecting a hospital for individual visual
        viewModel.selectHospital(hospital)
        val state = viewModel.uiState.value
        assertEquals(hospital, state.selectedHospital)
        assertFalse(state.isHospitalListVisible)

        // Dismissing individual visual
        viewModel.selectHospital(null)
        assertNull(viewModel.uiState.value.selectedHospital)
    }

    @Test
    fun setHospitalListVisible_showsGeneralListAndClearsIndividualSelection() {
        val fakeRepo = FakeHospitalRepository()
        val viewModel = MainViewModel(repository = fakeRepo, locationProvider = null)
        val hospital = Hospital("Test Hospital", 52.5, 13.4, 500)

        viewModel.selectHospital(hospital)
        assertNotNull(viewModel.uiState.value.selectedHospital)

        // Use the explicit hospitals control to show the full list
        viewModel.setHospitalListVisible(true)
        val state = viewModel.uiState.value
        assertTrue(state.isHospitalListVisible)
        assertNull(state.selectedHospital)

        viewModel.setHospitalListVisible(false)
        assertFalse(viewModel.uiState.value.isHospitalListVisible)
    }

    @Test
    fun locationPermissionResult_denied_showsPermissionDialog() {
        val fakeRepo = FakeHospitalRepository()
        val viewModel = MainViewModel(repository = fakeRepo, locationProvider = null)

        viewModel.onLocationPermissionResult(granted = false)
        assertTrue(viewModel.uiState.value.showPermissionDialog)

        viewModel.dismissPermissionDialog()
        assertFalse(viewModel.uiState.value.showPermissionDialog)
    }

    @Test
    fun themeSettings_selectionAndDialogToggle() {
        val fakeRepo = FakeHospitalRepository()
        val viewModel = MainViewModel(repository = fakeRepo, locationProvider = null)

        // Default theme is SYSTEM
        assertEquals(com.qambulance.androidapp.ui.theme.AppThemeSetting.SYSTEM, viewModel.uiState.value.selectedTheme)
        assertFalse(viewModel.uiState.value.isSettingsOpen)

        // Open settings
        viewModel.setSettingsOpen(true)
        assertTrue(viewModel.uiState.value.isSettingsOpen)

        // Select Dark Islands
        viewModel.selectTheme(com.qambulance.androidapp.ui.theme.AppThemeSetting.DARK_ISLANDS)
        assertEquals(com.qambulance.androidapp.ui.theme.AppThemeSetting.DARK_ISLANDS, viewModel.uiState.value.selectedTheme)

        // Select Cyber Emergency
        viewModel.selectTheme(com.qambulance.androidapp.ui.theme.AppThemeSetting.CYBER_EMERGENCY)
        assertEquals(com.qambulance.androidapp.ui.theme.AppThemeSetting.CYBER_EMERGENCY, viewModel.uiState.value.selectedTheme)

        // Select Amber Sunrise
        viewModel.selectTheme(com.qambulance.androidapp.ui.theme.AppThemeSetting.AMBER_SUNRISE)
        assertEquals(com.qambulance.androidapp.ui.theme.AppThemeSetting.AMBER_SUNRISE, viewModel.uiState.value.selectedTheme)

        // Close settings
        viewModel.setSettingsOpen(false)
        assertFalse(viewModel.uiState.value.isSettingsOpen)
    }

    @Test
    fun locationSettings_preferencesAreAppLevelAndPersistedInStore() {
        val store = InMemoryLocationPreferencesStore()
        val viewModel =
            MainViewModel(
                repository = FakeHospitalRepository(),
                locationProvider = null,
                locationPreferencesStore = store,
            )

        viewModel.setSettingsSection(SettingsSection.LOCATION)
        viewModel.setAutoRefreshOnResume(false)
        viewModel.setUseRecentLocationFix(false)

        assertEquals(SettingsSection.LOCATION, viewModel.uiState.value.settingsSection)
        assertEquals(LocationAppPreferences(false, false), store.load())
        assertFalse(viewModel.uiState.value.hasLocationPermission)
    }
}
