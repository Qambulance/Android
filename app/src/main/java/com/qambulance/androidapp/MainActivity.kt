package com.qambulance.androidapp

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.edit
import com.qambulance.androidapp.data.repository.HospitalRepository
import com.qambulance.androidapp.location.AndroidLocationPreferencesStore
import com.qambulance.androidapp.location.LocationProvider
import com.qambulance.androidapp.ui.MainScreen
import com.qambulance.androidapp.ui.MainViewModel
import com.qambulance.androidapp.ui.MainViewModelFactory
import com.qambulance.androidapp.ui.theme.AndroidAppTheme
import org.maplibre.android.MapLibre
import timber.log.Timber

class MainActivity : ComponentActivity() {
    private lateinit var locationProvider: LocationProvider
    private val permissionPreferences by lazy {
        getSharedPreferences("location_permission_state", MODE_PRIVATE)
    }

    private val requestPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) {
            syncLocationAccessState()
            val granted = locationProvider.hasLocationPermission()
            viewModel.onLocationPermissionResult(granted, canRequestLocationPermission())
        }

    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory(
            repository = HospitalRepository(),
            locationProvider = locationProvider,
            locationPreferencesStore = AndroidLocationPreferencesStore(applicationContext),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapLibre.getInstance(this)
        locationProvider = LocationProvider(applicationContext)

        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsState()
            AndroidAppTheme(themeSetting = uiState.selectedTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MainScreen(
                        viewModel = viewModel,
                        onRequestLocationPermission = {
                            requestLocationPermission()
                        },
                        onOpenAppSettings = { openApplicationSettings() },
                        onOpenLocationSettings = { openLocationSettings() },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::locationProvider.isInitialized) {
            syncLocationAccessState()
            val state = viewModel.uiState.value
            if (state.locationPreferences.autoRefreshOnResume) {
                viewModel.refreshLocation()
            }
        }
    }

    private fun requestLocationPermission() {
        if (locationProvider.hasLocationPermission()) {
            syncLocationAccessState()
            viewModel.refreshLocation()
            return
        }

        if (permissionPreferences.getBoolean(KEY_PERMISSION_REQUESTED, false) &&
            !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) &&
            !shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
        ) {
            syncLocationAccessState()
            viewModel.showLocationPermissionDialog()
            return
        }

        permissionPreferences.edit {
            putBoolean(KEY_PERMISSION_REQUESTED, true)
        }
        requestPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
        )
    }

    private fun canRequestLocationPermission(): Boolean {
        if (locationProvider.hasLocationPermission()) return true
        if (!permissionPreferences.getBoolean(KEY_PERMISSION_REQUESTED, false)) return true
        return shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) ||
            shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    private fun syncLocationAccessState() {
        viewModel.updateLocationAccessState(
            hasPermission = locationProvider.hasLocationPermission(),
            canRequestPermission = canRequestLocationPermission(),
            locationEnabled = locationProvider.isLocationEnabled(),
        )
    }

    private fun openApplicationSettings() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            },
        )
    }

    private fun openLocationSettings() {
        startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }

    private companion object {
        init {
            if (BuildConfig.DEBUG) Timber.plant(Timber.DebugTree())
        }

        const val KEY_PERMISSION_REQUESTED = "location_permission_requested"
    }
}
