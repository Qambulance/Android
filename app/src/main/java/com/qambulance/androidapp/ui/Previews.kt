package com.qambulance.androidapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.qambulance.androidapp.data.model.Hospital
import com.qambulance.androidapp.data.model.LocationCoordinates
import com.qambulance.androidapp.data.model.QuickResponse
import com.qambulance.androidapp.data.repository.IHospitalRepository
import com.qambulance.androidapp.location.ILocationProvider
import com.qambulance.androidapp.ui.components.AmbulanceCallButton
import com.qambulance.androidapp.ui.components.HospitalDetailVisual
import com.qambulance.androidapp.ui.components.HospitalListVisual
import com.qambulance.androidapp.ui.components.LoadingScreen
import com.qambulance.androidapp.ui.components.SettingsDialog
import com.qambulance.androidapp.ui.theme.AndroidAppTheme
import com.qambulance.androidapp.ui.theme.AppTheme
import com.qambulance.androidapp.ui.theme.AppThemeSetting

private val previewHospitals =
    listOf(
        Hospital(
            name = "Charité - Campus Mitte Emergency",
            latitude = 52.5255,
            longitude = 13.3850,
            distance = 420,
        ),
        Hospital(
            name = "St. Hedwig Emergency Hospital",
            latitude = 52.5280,
            longitude = 13.3980,
            distance = 860,
        ),
        Hospital(
            name = "DRK Kliniken Emergency Medical Center",
            latitude = 52.5120,
            longitude = 13.4250,
            distance = 1530,
        ),
        Hospital(
            name = "Vivantes Klinikum Trauma Center",
            latitude = 52.5080,
            longitude = 13.3910,
            distance = 2450,
        ),
    )

private class PreviewRepo : IHospitalRepository {
    override suspend fun getNearbyHospitals(location: LocationCoordinates): Result<QuickResponse> =
        Result.success(QuickResponse(ok = true, hospitals = previewHospitals, msg = "OK"))
}

private class PreviewLocationProvider : ILocationProvider {
    override fun hasLocationPermission() = true

    override fun isLocationEnabled() = true

    override suspend fun getCurrentLocation(allowRecentFix: Boolean) = LocationCoordinates(52.5200, 13.4050)
}

private fun createPreviewViewModel(theme: AppThemeSetting): MainViewModel {
    val vm = MainViewModel(repository = PreviewRepo(), locationProvider = PreviewLocationProvider())
    vm.dismissLoadingScreen()
    vm.selectTheme(theme)
    vm.callAmbulanceQuick()
    return vm
}

@Preview(name = "1. Main Screen - Dark Islands (Default Dark)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun Preview_MainScreen_DarkIslands() {
    val vm = createPreviewViewModel(AppThemeSetting.DARK_ISLANDS)
    AndroidAppTheme(themeSetting = AppThemeSetting.DARK_ISLANDS) {
        MainScreen(viewModel = vm, onRequestLocationPermission = {})
    }
}

@Preview(name = "2. Main Screen - Light Islands (Default Light)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun Preview_MainScreen_LightIslands() {
    val vm = createPreviewViewModel(AppThemeSetting.LIGHT_ISLANDS)
    AndroidAppTheme(themeSetting = AppThemeSetting.LIGHT_ISLANDS) {
        MainScreen(viewModel = vm, onRequestLocationPermission = {})
    }
}

@Preview(name = "3. Main Screen - Cyber Emergency (Dark 2)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun Preview_MainScreen_CyberEmergency() {
    val vm = createPreviewViewModel(AppThemeSetting.CYBER_EMERGENCY)
    AndroidAppTheme(themeSetting = AppThemeSetting.CYBER_EMERGENCY) {
        MainScreen(viewModel = vm, onRequestLocationPermission = {})
    }
}

@Preview(name = "4. Main Screen - Amber Sunrise (Light 2)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun Preview_MainScreen_AmberSunrise() {
    val vm = createPreviewViewModel(AppThemeSetting.AMBER_SUNRISE)
    AndroidAppTheme(themeSetting = AppThemeSetting.AMBER_SUNRISE) {
        MainScreen(viewModel = vm, onRequestLocationPermission = {})
    }
}

@Preview(name = "5. Main Screen - Eclipse Stealth (Dark 3)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun Preview_MainScreen_EclipseStealth() {
    val vm = createPreviewViewModel(AppThemeSetting.ECLIPSE_STEALTH)
    AndroidAppTheme(themeSetting = AppThemeSetting.ECLIPSE_STEALTH) {
        MainScreen(viewModel = vm, onRequestLocationPermission = {})
    }
}

@Preview(name = "6. Loading Screen (Orange Screen with Logo Placeholder)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun Preview_LoadingScreen() {
    LoadingScreen(onFinished = {}, autoDismissMillis = 0L)
}

@Preview(name = "7. Ambulance Call Button - Idle", showBackground = true)
@Composable
fun Preview_AmbulanceCallButton_Idle() {
    AndroidAppTheme(themeSetting = AppThemeSetting.DARK_ISLANDS) {
        Box(modifier = Modifier.padding(24.dp).background(AppTheme.colors.cardBackground)) {
            AmbulanceCallButton(onClick = {}, isLoading = false)
        }
    }
}

@Preview(name = "8. Ambulance Call Button - Requesting", showBackground = true)
@Composable
fun Preview_AmbulanceCallButton_Requesting() {
    AndroidAppTheme(themeSetting = AppThemeSetting.CYBER_EMERGENCY) {
        Box(modifier = Modifier.padding(24.dp).background(AppTheme.colors.cardBackground)) {
            AmbulanceCallButton(onClick = {}, isLoading = true)
        }
    }
}

@Preview(name = "9. Single Hospital Visual Detail", showBackground = true, widthDp = 390, heightDp = 480)
@Composable
fun Preview_HospitalDetailVisual() {
    AndroidAppTheme(themeSetting = AppThemeSetting.DARK_ISLANDS) {
        HospitalDetailVisual(
            hospital = previewHospitals[0],
            onDismiss = {},
        )
    }
}

@Preview(name = "10. Nearby Hospitals List Visual", showBackground = true, widthDp = 390, heightDp = 600)
@Composable
fun Preview_HospitalListVisual() {
    AndroidAppTheme(themeSetting = AppThemeSetting.LIGHT_ISLANDS) {
        HospitalListVisual(
            hospitals = previewHospitals,
            onDismiss = {},
            onSelectHospital = {},
        )
    }
}

@Preview(name = "11. Theme Settings Menu (5 Themes)", showBackground = true, widthDp = 390, heightDp = 680)
@Composable
fun Preview_SettingsDialog() {
    AndroidAppTheme(themeSetting = AppThemeSetting.DARK_ISLANDS) {
        SettingsDialog(
            currentTheme = AppThemeSetting.SYSTEM,
            onSelectTheme = {},
            currentSection = SettingsSection.THEMES,
            onSelectSection = {},
            hasLocationPermission = true,
            canRequestLocationPermission = true,
            isLocationEnabled = true,
            autoRefreshOnResume = true,
            useRecentLocationFix = true,
            manualLocation = null,
            preferManualLocation = false,
            isUsingManualLocation = false,
            onAutoRefreshChange = {},
            onRecentLocationChange = {},
            onSaveManualLocation = { _, _ -> true },
            onPreferManualLocationChange = {},
            onClearManualLocation = {},
            onRequestLocationPermission = {},
            onOpenAppSettings = {},
            onOpenLocationSettings = {},
            mapPreferences =
                com.qambulance.androidapp.maps
                    .MapPreferences(),
            onMapPreferencesChange = {},
            onClearSearchHistory = {},
            onDismiss = {},
        )
    }
}

@Preview(
    name = "12. Normal User - App Launch Experience",
    showBackground = true,
    showSystemUi = true,
    device = "id:pixel_9_pro",
)
@Composable
fun Preview_NormalUserAppLaunch() {
    // Show the untouched app state: no request has been made and no sample
    // hospitals have been injected into the preview.
    val vm = MainViewModel()

    AndroidAppTheme(
        themeSetting = AppThemeSetting.LIGHT_ISLANDS,
    ) {
        MainScreen(
            viewModel = vm,
            onRequestLocationPermission = {},
        )
    }
}
