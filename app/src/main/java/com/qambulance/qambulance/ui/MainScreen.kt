package com.qambulance.qambulance.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.qambulance.qambulance.AppStrings
import com.qambulance.qambulance.data.model.Hospital
import com.qambulance.qambulance.data.model.LocationCoordinates
import com.qambulance.qambulance.maps.MapPreferencesStore
import com.qambulance.qambulance.maps.PlaceSearchResult
import com.qambulance.qambulance.ui.components.AmbulanceCallButton
import com.qambulance.qambulance.ui.components.HospitalBuildingIcon
import com.qambulance.qambulance.ui.components.HospitalDetailVisual
import com.qambulance.qambulance.ui.components.HospitalListVisual
import com.qambulance.qambulance.ui.components.InteractiveHospitalMap
import com.qambulance.qambulance.ui.components.LoadingScreen
import com.qambulance.qambulance.ui.components.PermissionDialog
import com.qambulance.qambulance.ui.components.PlaceSearchBox
import com.qambulance.qambulance.ui.components.SettingsDialog
import com.qambulance.qambulance.ui.theme.AndroidAppTheme
import com.qambulance.qambulance.ui.theme.AppTheme

@Composable
fun MainScreen(
    viewModel: MainViewModel,
    onRequestLocationPermission: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenAppSettings: () -> Unit = {},
    onOpenLocationSettings: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsState()

    AndroidAppTheme(themeSetting = uiState.selectedTheme) {
        val themeColors = AppTheme.colors
        val context = LocalContext.current
        val mapPreferencesStore = remember(context) { MapPreferencesStore(context) }
        var mapPreferences by remember { mutableStateOf(mapPreferencesStore.load()) }
        var selectedPlace by remember { mutableStateOf<PlaceSearchResult?>(null) }
        var isMapExpanded by rememberSaveable { mutableStateOf(false) }
        var clearHistoryRequest by rememberSaveable { mutableIntStateOf(0) }
        var viewportLatitude by rememberSaveable { mutableStateOf<Double?>(null) }
        var viewportLongitude by rememberSaveable { mutableStateOf<Double?>(null) }
        var viewportZoom by rememberSaveable { mutableStateOf<Double?>(null) }
        val snackbarHostState = remember { SnackbarHostState() }

        // Show status / error messages in snackbar
        LaunchedEffect(uiState.errorMessage, uiState.statusMessage) {
            val msg = uiState.errorMessage ?: uiState.statusMessage
            if (msg != null) {
                snackbarHostState.showSnackbar(msg)
                viewModel.clearMessages()
            }
        }

        Box(modifier = modifier.fillMaxSize().background(themeColors.background)) {
            // Main Content (Visible below the loading screen)
            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                containerColor = themeColors.background,
                modifier = Modifier.fillMaxSize(),
            ) { innerPadding ->
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .testTag("main_screen_container"),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Top Section: Header & Ambulance Call Button Card
                        if (!isMapExpanded) {
                            Surface(
                                color = themeColors.cardBackground,
                                shadowElevation = 10.dp,
                                border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(top = 8.dp, bottom = 12.dp),
                                ) {
                                    // Top App Bar: Brand + Settings Gear
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 4.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .size(30.dp)
                                                        .background(themeColors.accent.copy(alpha = 0.15f), CircleShape),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Emergency,
                                                    contentDescription = null,
                                                    tint = themeColors.accent,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = AppStrings.appName,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 1.2.sp,
                                                fontSize = 17.sp,
                                                color = themeColors.textPrimary,
                                            )
                                        }

                                        // Theme Pill & Settings Button
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            TextButton(
                                                onClick = { viewModel.setHospitalListVisible(true) },
                                                modifier = Modifier.testTag("open_hospitals_button"),
                                            ) {
                                                HospitalBuildingIcon(
                                                    contentDescription = AppStrings.openHospitals,
                                                    tint = themeColors.accent,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text =
                                                        if (uiState.hospitals.isEmpty()) {
                                                            AppStrings.hospitals
                                                        } else {
                                                            "${AppStrings.hospitals} (${uiState.hospitals.size})"
                                                        },
                                                    color = themeColors.textPrimary,
                                                    fontSize = 12.sp,
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = themeColors.primary.copy(alpha = 0.14f),
                                                modifier =
                                                    Modifier
                                                        .clickable { viewModel.setSettingsOpen(true) }
                                                        .padding(end = 4.dp),
                                            ) {
                                                Text(
                                                    text = uiState.selectedTheme.title,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = themeColors.primary,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                )
                                            }

                                            IconButton(
                                                onClick = { viewModel.setSettingsOpen(true) },
                                                modifier = Modifier.testTag("settings_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Settings,
                                                    contentDescription = AppStrings.themeSettings,
                                                    tint = themeColors.textSecondary,
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    // The single circular ambulance call button
                                    AmbulanceCallButton(
                                        onClick = { viewModel.callAmbulanceQuick() },
                                        isLoading = uiState.isRequestingHospitals,
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    // Status / Count indicator
                                    uiState.searchOriginName?.let { name ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = AppStrings.activeSearchLocation.format(name),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = themeColors.primary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            TextButton(onClick = {
                                                viewportLatitude = null
                                                viewportLongitude = null
                                                viewportZoom = null
                                                viewModel.clearSearchOrigin()
                                            }) {
                                                Text(AppStrings.useDeviceLocation)
                                            }
                                        }
                                    }
                                    if (uiState.hospitals.isNotEmpty()) {
                                        Text(
                                            text = AppStrings.hospitalCount.format(uiState.hospitals.size),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = themeColors.accent,
                                            modifier = Modifier.testTag("hospitals_count_indicator"),
                                        )
                                    } else if (uiState.searchOriginName == null) {
                                        Text(
                                            text =
                                                if (uiState.userLocation == null) {
                                                    AppStrings.locationAccessHint
                                                } else if (uiState.isUsingManualLocation) {
                                                    AppStrings.manualLocationHint
                                                } else {
                                                    AppStrings.locateHospitalsHint
                                                },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = themeColors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }

                        // Map Section: Placed directly below the button
                        Box(
                            modifier =
                                if (isMapExpanded) {
                                    Modifier.fillMaxSize()
                                } else {
                                    Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                },
                        ) {
                            InteractiveHospitalMap(
                                userLocation = uiState.userLocation,
                                searchOriginName = uiState.searchOriginName,
                                hospitals = if (mapPreferences.showHospitals) uiState.hospitals else emptyList(),
                                selectedHospital = uiState.selectedHospital,
                                selectedPlace = selectedPlace,
                                mapStyle = mapPreferences.style,
                                defaultZoom = mapPreferences.defaultZoom,
                                markerScale = mapPreferences.markerScale,
                                showZoomControls = mapPreferences.showZoomControls,
                                showCompass = mapPreferences.showCompass,
                                showScaleIndicator = mapPreferences.showScaleIndicator,
                                rotationEnabled = mapPreferences.rotationEnabled,
                                tiltEnabled = mapPreferences.tiltEnabled,
                                zoomGesturesEnabled = mapPreferences.zoomGesturesEnabled,
                                clusteringEnabled = mapPreferences.clusteringEnabled,
                                showLocationIndicator = mapPreferences.showLocationIndicator,
                                showLocationControl = mapPreferences.showLocationControl,
                                reduceAnimations = mapPreferences.reduceAnimations,
                                savedViewport =
                                    if (viewportLatitude != null && viewportLongitude != null) {
                                        LocationCoordinates(viewportLatitude!!, viewportLongitude!!)
                                    } else {
                                        null
                                    },
                                savedZoom = viewportZoom,
                                onViewportChanged = { coordinates, zoom ->
                                    viewportLatitude = coordinates.latitude
                                    viewportLongitude = coordinates.longitude
                                    viewportZoom = zoom
                                },
                                onHospitalClick = { hospital ->
                                    selectedPlace = null
                                    viewModel.selectHospital(hospital)
                                },
                                onMapLocationClick = { coordinates ->
                                    selectedPlace =
                                        PlaceSearchResult(
                                            name = AppStrings.selectedLocation,
                                            secondaryText = "${coordinates.latitude}, ${coordinates.longitude}",
                                            category = null,
                                            latitude = coordinates.latitude,
                                            longitude = coordinates.longitude,
                                        )
                                    viewModel.selectHospital(null)
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                            Column(
                                modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PlaceSearchBox(
                                        locationBias = uiState.userLocation,
                                        historyEnabled = mapPreferences.searchHistoryEnabled,
                                        dataSaver = mapPreferences.dataSaver,
                                        isMapExpanded = isMapExpanded,
                                        onClearHistory = clearHistoryRequest,
                                        onSelect = { place ->
                                            val hospital = uiState.hospitals.firstOrNull { it.name.equals(place.name, ignoreCase = true) }
                                            if (hospital != null) {
                                                selectedPlace = null
                                                viewModel.selectHospital(hospital)
                                            } else {
                                                selectedPlace = place
                                                viewModel.selectHospital(null)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(shape = CircleShape, shadowElevation = 4.dp, color = themeColors.cardBackground) {
                                        IconButton(
                                            onClick = { isMapExpanded = !isMapExpanded },
                                            modifier = Modifier.testTag("map_fullscreen_toggle"),
                                        ) {
                                            Icon(
                                                imageVector =
                                                    if (isMapExpanded) {
                                                        Icons.Default.CloseFullscreen
                                                    } else {
                                                        Icons.Default.OpenInFull
                                                    },
                                                contentDescription = if (isMapExpanded) AppStrings.close else AppStrings.expandMap,
                                            )
                                        }
                                    }
                                }
                                if (isMapExpanded) {
                                    Surface(shape = RoundedCornerShape(14.dp), color = themeColors.cardBackground.copy(alpha = .94f)) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                AppStrings.mapAttribution.format(mapPreferences.style.attribution),
                                                fontSize = 11.sp,
                                                color = themeColors.textSecondary,
                                            )
                                            TextButton(onClick = {
                                                viewModel.setHospitalListVisible(true)
                                                isMapExpanded = false
                                            }) {
                                                Text("${AppStrings.hospitals} (${uiState.hospitals.size})")
                                            }
                                            TextButton(onClick = { viewModel.callAmbulanceQuick() }) {
                                                Text(AppStrings.refresh)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Hospitals list opened from the explicit map control
            AnimatedVisibility(
                visible = uiState.isHospitalListVisible,
                enter = fadeIn() + slideInVertically(initialOffsetY = { -it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { -it }),
            ) {
                HospitalListVisual(
                    hospitals = uiState.hospitals,
                    onDismiss = { viewModel.setHospitalListVisible(false) },
                    onSelectHospital = { hospital ->
                        viewModel.selectHospital(hospital)
                    },
                )
            }

            // Single Hospital Visual: When user clicks a hospital on the map
            AnimatedVisibility(
                visible = uiState.selectedHospital != null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            ) {
                uiState.selectedHospital?.let { hospital ->
                    HospitalDetailVisual(
                        hospital = hospital,
                        onDismiss = { viewModel.selectHospital(null) },
                        onCall = { hospital.phoneNumber?.let { callHospital(context, it) } },
                        onDirections = { openDirections(context, hospital, uiState.userLocation) },
                        onShare = { shareHospital(context, hospital) },
                        onCopy = { copyHospitalAddress(context, hospital) },
                    )
                }
            }

            AnimatedVisibility(
                visible = selectedPlace != null && uiState.selectedHospital == null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
            ) {
                selectedPlace?.let { place ->
                    Surface(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(12.dp),
                        shape = RoundedCornerShape(22.dp),
                        color = themeColors.cardBackground,
                        shadowElevation = 16.dp,
                    ) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(place.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = themeColors.textPrimary)
                                    Text(
                                        place.secondaryText.ifBlank { "${place.latitude}, ${place.longitude}" },
                                        color = themeColors.textSecondary,
                                        fontSize = 12.sp,
                                    )
                                    place.category?.let { Text(it, color = themeColors.textSecondary, fontSize = 12.sp) }
                                }
                                IconButton(
                                    onClick = { selectedPlace = null },
                                ) { Icon(Icons.Default.CloseFullscreen, AppStrings.closePlaceDetails) }
                            }
                            androidx.compose.material3.Button(
                                onClick = {
                                    viewModel.searchHospitalsAt(
                                        LocationCoordinates(place.latitude, place.longitude),
                                        place.name,
                                    )
                                    selectedPlace = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(AppStrings.searchHospitalsHere) }
                            androidx.compose.material3.OutlinedButton(
                                onClick = { openPlaceDirections(context, place, uiState.userLocation) },
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(AppStrings.directionsInMaps) }
                            Text(AppStrings.externalNavigationHint, color = themeColors.textSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }

            // Settings Theme Menu Modal
            AnimatedVisibility(
                visible = uiState.isSettingsOpen,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                SettingsDialog(
                    currentTheme = uiState.selectedTheme,
                    onSelectTheme = { theme ->
                        viewModel.selectTheme(theme)
                    },
                    currentSection = uiState.settingsSection,
                    onSelectSection = viewModel::setSettingsSection,
                    hasLocationPermission = uiState.hasLocationPermission,
                    canRequestLocationPermission = uiState.canRequestLocationPermission,
                    isLocationEnabled = uiState.isLocationEnabled,
                    autoRefreshOnResume = uiState.locationPreferences.autoRefreshOnResume,
                    useRecentLocationFix = uiState.locationPreferences.useRecentLocationFix,
                    manualLocation = uiState.locationPreferences.manualLocation,
                    preferManualLocation = uiState.locationPreferences.preferManualLocation,
                    isUsingManualLocation = uiState.isUsingManualLocation,
                    onAutoRefreshChange = viewModel::setAutoRefreshOnResume,
                    onRecentLocationChange = viewModel::setUseRecentLocationFix,
                    onSaveManualLocation = viewModel::saveManualLocation,
                    onPreferManualLocationChange = viewModel::setPreferManualLocation,
                    onClearManualLocation = viewModel::clearManualLocation,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onOpenAppSettings = onOpenAppSettings,
                    onOpenLocationSettings = onOpenLocationSettings,
                    mapPreferences = mapPreferences,
                    onMapPreferencesChange = { updated ->
                        mapPreferences = updated
                        mapPreferencesStore.save(updated)
                    },
                    onClearSearchHistory = { clearHistoryRequest += 1 },
                    onDismiss = { viewModel.setSettingsOpen(false) },
                )
            }

            // Location Permission Dialog
            if (uiState.showPermissionDialog) {
                PermissionDialog(
                    canRequestPermission = uiState.canRequestLocationPermission,
                    onRequestPermission = {
                        viewModel.dismissPermissionDialog()
                        onRequestLocationPermission()
                    },
                    onOpenAppSettings = onOpenAppSettings,
                    onDismiss = {
                        viewModel.dismissPermissionDialog()
                    },
                )
            }

            // Initial Loading Screen (Scream lol) - Orange screen with logo placeholder
            AnimatedVisibility(
                visible = uiState.isLoadingScreen,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                LoadingScreen(
                    onFinished = { viewModel.dismissLoadingScreen() },
                )
            }
        }
    }
}

private fun callHospital(
    context: android.content.Context,
    phone: String,
) {
    val normalized = phone.trim()
    if (normalized.isEmpty() || normalized.count(Char::isDigit) < 3) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", normalized, null))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, AppStrings.noDialer, Toast.LENGTH_SHORT).show()
    }
}

private fun openDirections(
    context: android.content.Context,
    hospital: Hospital,
    origin: LocationCoordinates?,
) {
    if (hospital.latitude !in -90.0..90.0 || hospital.longitude !in -180.0..180.0) return
    val supplied = hospital.directionsUrl?.toUri()
    val trustedDirectionsUri =
        supplied?.takeIf { uri ->
            uri.scheme in setOf("https", "http") &&
                (
                    uri.host == "google.com" ||
                        uri.host?.endsWith(".google.com") == true ||
                        uri.host == "google.de" ||
                        uri.host?.endsWith(".google.de") == true ||
                        uri.host == "maps.app.goo.gl"
                )
        }
    val destinationUri =
        trustedDirectionsUri?.let { uri ->
            uri
                .buildUpon()
                .apply {
                    if (origin != null && uri.path?.contains("/dir") == true) {
                        appendQueryParameter("origin", "${origin.latitude},${origin.longitude}")
                    }
                }.build()
        } ?: "geo:${hospital.latitude},${hospital.longitude}?q=${hospital.latitude},${hospital.longitude}".toUri()
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, destinationUri))
    } catch (_: ActivityNotFoundException) {
        val fallback = "https://www.google.com/maps/dir/?api=1&destination=${hospital.latitude},${hospital.longitude}".toUri()
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, fallback))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, AppStrings.noMapsApp, Toast.LENGTH_SHORT).show()
        }
    }
}

private fun openPlaceDirections(
    context: android.content.Context,
    place: PlaceSearchResult,
    origin: LocationCoordinates?,
) {
    val destination = "${place.latitude},${place.longitude}"
    val uri =
        "https://www.google.com/maps/dir/?api=1&destination=$destination"
            .toUri()
            .buildUpon()
            .apply {
                origin?.let { appendQueryParameter("origin", "${it.latitude},${it.longitude}") }
            }.build()
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, AppStrings.noMapsApp, Toast.LENGTH_SHORT).show()
    }
}

private fun shareHospital(
    context: android.content.Context,
    hospital: Hospital,
) {
    val text =
        buildList {
            add(hospital.name)
            hospital.address?.takeIf(String::isNotBlank)?.let(::add)
            add("${hospital.latitude}, ${hospital.longitude}")
        }.joinToString("\n")
    val intent =
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
    runCatching { context.startActivity(Intent.createChooser(intent, AppStrings.shareHospitalLocation)) }
}

private fun copyHospitalAddress(
    context: android.content.Context,
    hospital: Hospital,
) {
    val text =
        hospital.address?.takeIf(String::isNotBlank)
            ?: "${hospital.latitude}, ${hospital.longitude}"
    (context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? ClipboardManager)
        ?.setPrimaryClip(ClipData.newPlainText(hospital.name, text))
}
