package com.qambulance.androidapp.ui

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.qambulance.androidapp.AppStrings
import com.qambulance.androidapp.data.model.Hospital
import com.qambulance.androidapp.data.model.LocationCoordinates
import com.qambulance.androidapp.data.repository.HospitalRepository
import com.qambulance.androidapp.data.repository.IHospitalRepository
import com.qambulance.androidapp.location.ILocationProvider
import com.qambulance.androidapp.location.InMemoryLocationPreferencesStore
import com.qambulance.androidapp.location.LocationAppPreferences
import com.qambulance.androidapp.location.LocationPreferencesStore
import com.qambulance.androidapp.ui.theme.AppThemeSetting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

data class MainUiState(
    val isLoadingScreen: Boolean = true,
    val isRequestingHospitals: Boolean = false,
    val userLocation: LocationCoordinates? = null,
    val searchOriginName: String? = null,
    val isUsingManualLocation: Boolean = false,
    val hospitals: List<Hospital> = emptyList(),
    val selectedHospital: Hospital? = null,
    val isHospitalListVisible: Boolean = false,
    val showPermissionDialog: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val canRequestLocationPermission: Boolean = true,
    val isLocationEnabled: Boolean = false,
    val locationPreferences: LocationAppPreferences = LocationAppPreferences(),
    val isSettingsOpen: Boolean = false,
    val settingsSection: SettingsSection = SettingsSection.THEMES,
    val selectedTheme: AppThemeSetting = AppThemeSetting.SYSTEM,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
)

enum class SettingsSection { THEMES, LOCATION, MAP, CREDITS }

class MainViewModel(
    private val repository: IHospitalRepository = HospitalRepository(),
    private val locationProvider: ILocationProvider? = null,
    private val locationPreferencesStore: LocationPreferencesStore = InMemoryLocationPreferencesStore(),
) : ViewModel() {
    private var hospitalRequestVersion = 0
    private val initialLocationPreferences = locationPreferencesStore.load()
    private val _uiState =
        MutableStateFlow(
            MainUiState(
                locationPreferences = initialLocationPreferences,
                userLocation =
                    initialLocationPreferences.manualLocation.takeIf {
                        initialLocationPreferences.preferManualLocation
                    },
                isUsingManualLocation =
                    initialLocationPreferences.preferManualLocation &&
                        initialLocationPreferences.manualLocation != null,
            ),
        )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        // Automatically check location if location provider is present
        locationProvider?.let { provider ->
            if (!provider.hasLocationPermission()) {
                _uiState.update {
                    it.copy(showPermissionDialog = it.locationPreferences.manualLocation == null)
                }
                if (_uiState.value.locationPreferences.manualLocation != null) refreshLocation()
            } else {
                refreshLocation()
            }
        }
    }

    fun dismissLoadingScreen() {
        _uiState.update { it.copy(isLoadingScreen = false) }
    }

    fun refreshLocation() {
        viewModelScope.launch {
            if (_uiState.value.searchOriginName != null) return@launch
            val provider = locationProvider
            val preferences = _uiState.value.locationPreferences
            if (preferences.preferManualLocation && preferences.manualLocation != null) {
                updateDisplayedLocation(preferences.manualLocation, isManual = true)
                return@launch
            }
            val deviceLocation =
                if (
                    provider != null && provider.hasLocationPermission() && provider.isLocationEnabled()
                ) {
                    provider.getCurrentLocation(allowRecentFix = preferences.useRecentLocationFix)
                } else {
                    null
                }
            val location = deviceLocation ?: preferences.manualLocation
            updateDisplayedLocation(location, isManual = deviceLocation == null && location != null)
        }
    }

    fun onLocationPermissionResult(
        granted: Boolean,
        canRequestAgain: Boolean = true,
    ) {
        val manualLocationAvailable = _uiState.value.locationPreferences.manualLocation != null
        _uiState.update {
            it.copy(
                hasLocationPermission = granted,
                canRequestLocationPermission = canRequestAgain,
                isLocationEnabled = locationProvider?.isLocationEnabled() == true,
                showPermissionDialog = !granted && !manualLocationAvailable,
            )
        }
        if (granted) {
            refreshLocation()
        }
    }

    fun updateLocationAccessState(
        hasPermission: Boolean,
        canRequestPermission: Boolean,
        locationEnabled: Boolean,
    ) {
        _uiState.update {
            it.copy(
                hasLocationPermission = hasPermission,
                canRequestLocationPermission = canRequestPermission,
                isLocationEnabled = locationEnabled,
                showPermissionDialog = if (hasPermission) false else it.showPermissionDialog,
            )
        }
    }

    fun showLocationPermissionDialog() {
        _uiState.update { it.copy(showPermissionDialog = true) }
    }

    fun setSettingsSection(section: SettingsSection) {
        _uiState.update { it.copy(settingsSection = section) }
    }

    fun setAutoRefreshOnResume(enabled: Boolean) {
        updateLocationPreferences { it.copy(autoRefreshOnResume = enabled) }
    }

    fun setUseRecentLocationFix(enabled: Boolean) {
        updateLocationPreferences { it.copy(useRecentLocationFix = enabled) }
    }

    fun saveManualLocation(
        latitudeText: String,
        longitudeText: String,
    ): Boolean {
        val latitude = latitudeText.trim().toDoubleOrNull()
        val longitude = longitudeText.trim().toDoubleOrNull()
        if (latitude == null ||
            longitude == null ||
            !latitude.isFinite() ||
            !longitude.isFinite() ||
            latitude !in -90.0..90.0 ||
            longitude !in -180.0..180.0
        ) {
            return false
        }

        updateLocationPreferences {
            it.copy(manualLocation = LocationCoordinates(latitude, longitude))
        }
        _uiState.update { it.copy(showPermissionDialog = false, searchOriginName = null) }
        refreshLocation()
        return true
    }

    fun setPreferManualLocation(enabled: Boolean) {
        if (enabled && _uiState.value.locationPreferences.manualLocation == null) return
        updateLocationPreferences { it.copy(preferManualLocation = enabled) }
        refreshLocation()
    }

    fun clearManualLocation() {
        updateLocationPreferences { it.copy(manualLocation = null, preferManualLocation = false) }
        refreshLocation()
    }

    private fun updateDisplayedLocation(
        location: LocationCoordinates?,
        isManual: Boolean,
    ) {
        _uiState.update {
            it.copy(
                userLocation = location,
                searchOriginName = null,
                isUsingManualLocation = isManual,
                hospitals = emptyList(),
                selectedHospital = null,
            )
        }
    }

    private fun updateLocationPreferences(update: (LocationAppPreferences) -> LocationAppPreferences) {
        val preferences = update(_uiState.value.locationPreferences)
        locationPreferencesStore.save(preferences)
        _uiState.update { it.copy(locationPreferences = preferences) }
    }

    fun dismissPermissionDialog() {
        _uiState.update { it.copy(showPermissionDialog = false) }
    }

    fun selectHospital(hospital: Hospital?) {
        _uiState.update {
            it.copy(
                selectedHospital = hospital,
                // If a hospital is selected directly, hide the general list
                isHospitalListVisible = if (hospital != null) false else it.isHospitalListVisible,
            )
        }
    }

    fun setHospitalListVisible(visible: Boolean) {
        _uiState.update {
            it.copy(
                isHospitalListVisible = visible,
                // When showing full list, clear individual selection
                selectedHospital = if (visible) null else it.selectedHospital,
            )
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun selectTheme(theme: AppThemeSetting) {
        _uiState.update { it.copy(selectedTheme = theme) }
    }

    fun searchHospitalsAt(
        location: LocationCoordinates,
        placeName: String,
    ) {
        if (!isValidLocation(location)) {
            _uiState.update {
                it.copy(isRequestingHospitals = false, errorMessage = AppStrings.invalidSearchCoordinates)
            }
            return
        }

        _uiState.update {
            it.copy(
                userLocation = location,
                searchOriginName = placeName.ifBlank { AppStrings.selectedLocation },
                isUsingManualLocation = true,
                hospitals = emptyList(),
                selectedHospital = null,
                isHospitalListVisible = false,
                statusMessage = null,
                errorMessage = null,
            )
        }
        callAmbulanceQuick()
    }

    fun clearSearchOrigin() {
        hospitalRequestVersion++
        _uiState.update {
            it.copy(
                searchOriginName = null,
                hospitals = emptyList(),
                selectedHospital = null,
                isRequestingHospitals = false,
                statusMessage = null,
            )
        }
        refreshLocation()
    }

    fun setSettingsOpen(open: Boolean) {
        _uiState.update { it.copy(isSettingsOpen = open) }
    }

    /**
     * Request nearby hospitals from https://qambulance-backend.de.deplexo.com/quick
     */
    fun callAmbulanceQuick() {
        val requestVersion = ++hospitalRequestVersion
        viewModelScope.launch {
            val requestState = _uiState.value
            val searchOriginName = requestState.searchOriginName
            val placeLocation = searchOriginName?.let { requestState.userLocation }
            _uiState.update {
                it.copy(
                    isRequestingHospitals = true,
                    errorMessage = null,
                    statusMessage =
                        if (placeLocation != null) {
                            AppStrings.requestingHospitalsNear.format(searchOriginName.orEmpty())
                        } else {
                            AppStrings.gettingLocation
                        },
                )
            }

            val provider = locationProvider
            val preferences = requestState.locationPreferences
            val hasPermission = provider?.hasLocationPermission() == true
            val deviceLocation =
                if (placeLocation == null &&
                    provider != null &&
                    !preferences.preferManualLocation &&
                    hasPermission &&
                    provider.isLocationEnabled()
                ) {
                    provider.getCurrentLocation(allowRecentFix = preferences.useRecentLocationFix)
                } else {
                    null
                }
            if (requestVersion != hospitalRequestVersion) return@launch
            val currentLocation =
                placeLocation ?: if (preferences.preferManualLocation) {
                    preferences.manualLocation
                } else {
                    deviceLocation ?: preferences.manualLocation
                }
            if (currentLocation == null) {
                _uiState.update {
                    it.copy(
                        isRequestingHospitals = false,
                        userLocation = null,
                        isUsingManualLocation = false,
                        hospitals = emptyList(),
                        hasLocationPermission = hasPermission,
                        isLocationEnabled = provider?.isLocationEnabled() == true,
                        showPermissionDialog = !hasPermission,
                        statusMessage = null,
                        errorMessage =
                            if (!hasPermission) {
                                AppStrings.permissionOrManualLocation
                            } else {
                                AppStrings.unavailableLocation
                            },
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    userLocation = currentLocation,
                    isUsingManualLocation = placeLocation != null || deviceLocation == null,
                    isLocationEnabled = provider?.isLocationEnabled() == true,
                    hasLocationPermission = hasPermission,
                    statusMessage =
                        if (placeLocation != null) {
                            AppStrings.requestingHospitalsNear.format(searchOriginName.orEmpty())
                        } else {
                            AppStrings.requestingHospitals
                        },
                )
            }
            val hospitalsRequestStartedAt = SystemClock.elapsedRealtime()
            val result = repository.getNearbyHospitals(currentLocation)
            if (requestVersion != hospitalRequestVersion) return@launch

            result.fold(
                onSuccess = { response ->
                    Timber.tag("QambulanceMapPerf").i(
                        "Hospital API completed in %d ms; count=%d",
                        SystemClock.elapsedRealtime() - hospitalsRequestStartedAt,
                        response.hospitals.size,
                    )
                    val returnedHospitals = response.hospitals
                    if (returnedHospitals.isNotEmpty()) {
                        _uiState.update {
                            it.copy(
                                isRequestingHospitals = false,
                                hospitals = returnedHospitals,
                                statusMessage = AppStrings.foundNearbyHospitals.format(returnedHospitals.size),
                                errorMessage = null,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isRequestingHospitals = false,
                                hospitals = emptyList(),
                                statusMessage = AppStrings.noNearbyHospitals,
                                errorMessage = null,
                            )
                        }
                    }
                },
                onFailure = { error ->
                    Timber.tag("QambulanceMapPerf").w(
                        error,
                        "Hospital API failed after %d ms",
                        SystemClock.elapsedRealtime() - hospitalsRequestStartedAt,
                    )
                    _uiState.update {
                        it.copy(
                            isRequestingHospitals = false,
                            hospitals = emptyList(),
                            errorMessage =
                                AppStrings.apiRequestFailed.format(
                                    error.message ?: AppStrings.unknownRequestError,
                                ),
                            statusMessage = null,
                        )
                    }
                },
            )
        }
    }

    private fun isValidLocation(location: LocationCoordinates): Boolean =
        location.latitude.isFinite() &&
            location.longitude.isFinite() &&
            location.latitude in -90.0..90.0 &&
            location.longitude in -180.0..180.0
}

class MainViewModelFactory(
    private val repository: IHospitalRepository,
    private val locationProvider: ILocationProvider?,
    private val locationPreferencesStore: LocationPreferencesStore = InMemoryLocationPreferencesStore(),
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(repository, locationProvider, locationPreferencesStore) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
