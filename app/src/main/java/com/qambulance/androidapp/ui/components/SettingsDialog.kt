package com.qambulance.androidapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qambulance.androidapp.AppStrings
import com.qambulance.androidapp.data.model.LocationCoordinates
import com.qambulance.androidapp.maps.MapPreferences
import com.qambulance.androidapp.maps.MapStyleChoice
import com.qambulance.androidapp.ui.SettingsSection
import com.qambulance.androidapp.ui.theme.AppTheme
import com.qambulance.androidapp.ui.theme.AppThemeSetting
import com.qambulance.androidapp.ui.theme.resolvePalette

@Composable
fun SettingsDialog(
    currentTheme: AppThemeSetting,
    onSelectTheme: (AppThemeSetting) -> Unit,
    currentSection: SettingsSection,
    onSelectSection: (SettingsSection) -> Unit,
    hasLocationPermission: Boolean,
    canRequestLocationPermission: Boolean,
    isLocationEnabled: Boolean,
    autoRefreshOnResume: Boolean,
    useRecentLocationFix: Boolean,
    manualLocation: LocationCoordinates?,
    preferManualLocation: Boolean,
    isUsingManualLocation: Boolean,
    onAutoRefreshChange: (Boolean) -> Unit,
    onRecentLocationChange: (Boolean) -> Unit,
    onSaveManualLocation: (String, String) -> Boolean,
    onPreferManualLocationChange: (Boolean) -> Unit,
    onClearManualLocation: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    mapPreferences: MapPreferences,
    onMapPreferencesChange: (MapPreferences) -> Unit,
    onClearSearchHistory: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val themeColors = AppTheme.colors
    var latitudeInput by remember(manualLocation) {
        mutableStateOf(manualLocation?.latitude?.toString().orEmpty())
    }
    var longitudeInput by remember(manualLocation) {
        mutableStateOf(manualLocation?.longitude?.toString().orEmpty())
    }
    var coordinateError by remember { mutableStateOf<String?>(null) }
    var expandedTheme by rememberSaveable { mutableStateOf<AppThemeSetting?>(null) }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(onClick = onDismiss)
                .testTag("settings_dialog_backdrop"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = themeColors.cardBackground,
            shadowElevation = 20.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
            modifier =
                Modifier
                    .fillMaxWidth(0.92f)
                    .padding(vertical = 24.dp)
                    .clickable(enabled = false) {}
                    .testTag("settings_dialog"),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier =
                                Modifier
                                    .size(38.dp)
                                    .background(themeColors.primary.copy(alpha = 0.15f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = AppStrings.themes,
                                tint = themeColors.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = AppStrings.settings,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = themeColors.textPrimary,
                            )
                            Text(
                                text =
                                    if (currentSection == SettingsSection.THEMES) {
                                        AppStrings.customizeAppearance
                                    } else if (currentSection == SettingsSection.LOCATION) {
                                        AppStrings.locationSettingsSummary
                                    } else if (currentSection == SettingsSection.CREDITS) {
                                        AppStrings.credits
                                    } else {
                                        AppStrings.mapSettingsSummary
                                    },
                                fontSize = 12.sp,
                                color = themeColors.textSecondary,
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppStrings.close,
                            tint = themeColors.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = themeColors.cardBorder)
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SettingsSection.values().forEach { section ->
                        val selected = currentSection == section
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) themeColors.primary.copy(alpha = 0.15f) else themeColors.surface,
                            border =
                                androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (selected) themeColors.primary else themeColors.cardBorder,
                                ),
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .clickable { onSelectSection(section) }
                                    .testTag("settings_section_${section.name}"),
                        ) {
                            Text(
                                text =
                                    when (section) {
                                        SettingsSection.THEMES -> AppStrings.themes
                                        SettingsSection.LOCATION -> AppStrings.location
                                        SettingsSection.MAP -> AppStrings.map
                                        SettingsSection.CREDITS -> AppStrings.credits
                                    },
                                color = if (selected) themeColors.primary else themeColors.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 11.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (currentSection) {
                    SettingsSection.THEMES -> {
                        Text(
                            text = "${AppStrings.selectTheme} · ${AppStrings.themeCount.uppercase()}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = themeColors.primary,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp).testTag("theme_options_list"),
                        ) {
                            items(AppThemeSetting.values()) { themeOption ->
                                val isSelected = currentTheme == themeOption
                                val previewPalette = resolvePalette(themeOption, isSystemDark = true)

                                Card(
                                    shape = RoundedCornerShape(14.dp),
                                    colors =
                                        CardDefaults.cardColors(
                                            containerColor =
                                                if (isSelected) {
                                                    themeColors.primary.copy(alpha = 0.12f)
                                                } else {
                                                    themeColors.surface
                                                },
                                        ),
                                    border =
                                        androidx.compose.foundation.BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) themeColors.primary else themeColors.cardBorder,
                                        ),
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectTheme(themeOption) }
                                            .testTag("theme_option_${themeOption.name}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier =
                                            Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { onSelectTheme(themeOption) },
                                                colors =
                                                    RadioButtonDefaults.colors(
                                                        selectedColor = themeColors.primary,
                                                        unselectedColor = themeColors.textSecondary.copy(alpha = 0.6f),
                                                    ),
                                            )

                                            Spacer(modifier = Modifier.width(6.dp))

                                            Column {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(
                                                        text = themeOption.title,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = themeColors.textPrimary,
                                                    )
                                                    if (themeOption == AppThemeSetting.SYSTEM) {
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Surface(
                                                            shape = RoundedCornerShape(6.dp),
                                                            color = themeColors.primary.copy(alpha = 0.2f),
                                                        ) {
                                                            Text(
                                                                text = AppStrings.default,
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = themeColors.primary,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                            )
                                                        }
                                                    }
                                                }

                                                Text(
                                                    text = themeOption.subtitle,
                                                    fontSize = 11.sp,
                                                    color = themeColors.textSecondary,
                                                    maxLines = if (expandedTheme == themeOption) 5 else 2,
                                                )
                                            }
                                        }

                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(start = 6.dp),
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    expandedTheme = if (expandedTheme == themeOption) null else themeOption
                                                },
                                                modifier = Modifier.size(32.dp),
                                            ) {
                                                Icon(
                                                    imageVector =
                                                        if (expandedTheme ==
                                                            themeOption
                                                        ) {
                                                            Icons.Default.ExpandLess
                                                        } else {
                                                            Icons.Default.ExpandMore
                                                        },
                                                    contentDescription =
                                                        if (expandedTheme == themeOption) {
                                                            AppStrings.collapseDescription
                                                        } else {
                                                            AppStrings.expandDescription
                                                        },
                                                    tint = themeColors.textSecondary,
                                                )
                                            }
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .size(16.dp)
                                                        .background(previewPalette.background, CircleShape)
                                                        .border(1.dp, Color.Gray.copy(alpha = 0.5f), CircleShape),
                                            )
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .size(16.dp)
                                                        .background(previewPalette.primary, CircleShape),
                                            )
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .size(16.dp)
                                                        .background(previewPalette.accent, CircleShape),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    SettingsSection.LOCATION -> {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                        ) {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = themeColors.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(AppStrings.manualLocation, fontWeight = FontWeight.Bold, color = themeColors.textPrimary)
                                    Text(
                                        AppStrings.manualLocationDescription,
                                        fontSize = 12.sp,
                                        color = themeColors.textSecondary,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = latitudeInput,
                                            onValueChange = {
                                                latitudeInput = it
                                                coordinateError = null
                                            },
                                            label = { Text(AppStrings.latitude) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("manual_latitude_input"),
                                        )
                                        OutlinedTextField(
                                            value = longitudeInput,
                                            onValueChange = {
                                                longitudeInput = it
                                                coordinateError = null
                                            },
                                            label = { Text(AppStrings.longitude) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("manual_longitude_input"),
                                        )
                                    }
                                    coordinateError?.let { message ->
                                        Text(message, color = themeColors.accent, fontSize = 12.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        androidx.compose.material3.Button(
                                            onClick = {
                                                coordinateError =
                                                    if (onSaveManualLocation(latitudeInput, longitudeInput)) {
                                                        null
                                                    } else {
                                                        AppStrings.validCoordinates
                                                    }
                                            },
                                            modifier = Modifier.testTag("save_manual_location_button"),
                                        ) {
                                            Text(AppStrings.saveLocation)
                                        }
                                        if (manualLocation != null) {
                                            androidx.compose.material3.TextButton(onClick = {
                                                onClearManualLocation()
                                                latitudeInput = ""
                                                longitudeInput = ""
                                                coordinateError = null
                                            }) {
                                                Text(AppStrings.clear)
                                            }
                                        }
                                    }
                                    if (manualLocation != null) {
                                        Text(
                                            AppStrings.savedCoordinates.format(
                                                manualLocation.latitude,
                                                manualLocation.longitude,
                                            ),
                                            color = themeColors.textSecondary,
                                            fontSize = 11.sp,
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    AppStrings.preferManualLocation,
                                                    fontWeight = FontWeight.Bold,
                                                    color = themeColors.textPrimary,
                                                    fontSize = 13.sp,
                                                )
                                                Text(
                                                    AppStrings.preferManualLocationDescription,
                                                    fontSize = 11.sp,
                                                    color = themeColors.textSecondary,
                                                )
                                            }
                                            Switch(
                                                checked = preferManualLocation,
                                                onCheckedChange = onPreferManualLocationChange,
                                                modifier = Modifier.testTag("prefer_manual_location_switch"),
                                            )
                                        }
                                        if (isUsingManualLocation) {
                                            Text(AppStrings.manualSearchLocation, color = themeColors.primary, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = themeColors.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(AppStrings.whyLocationNeeded, fontWeight = FontWeight.Bold, color = themeColors.textPrimary)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        AppStrings.locationPurpose,
                                        fontSize = 12.sp,
                                        color = themeColors.textSecondary,
                                    )
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = themeColors.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(AppStrings.deviceAccess, fontWeight = FontWeight.Bold, color = themeColors.textPrimary)
                                    Text(
                                        "Permission: ${if (hasLocationPermission) {
                                            AppStrings.allowed
                                        } else if (canRequestLocationPermission) {
                                            AppStrings.notGranted
                                        } else {
                                            AppStrings.permissionBlocked
                                        }}",
                                        fontSize = 12.sp,
                                        color = if (hasLocationPermission) themeColors.primary else themeColors.textSecondary,
                                    )
                                    Text(
                                        "${AppStrings.deviceLocationServices}: ${if (isLocationEnabled) AppStrings.on else AppStrings.off}",
                                        fontSize = 12.sp,
                                        color = if (isLocationEnabled) themeColors.primary else themeColors.textSecondary,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        androidx.compose.material3.Button(
                                            onClick =
                                                if (!hasLocationPermission && canRequestLocationPermission) {
                                                    onRequestLocationPermission
                                                } else {
                                                    onOpenAppSettings
                                                },
                                        ) {
                                            Text(
                                                if (!hasLocationPermission &&
                                                    canRequestLocationPermission
                                                ) {
                                                    AppStrings.grantPermission
                                                } else {
                                                    AppStrings.appSettings
                                                },
                                            )
                                        }
                                        androidx.compose.material3.OutlinedButton(onClick = onOpenLocationSettings) {
                                            Text(AppStrings.locationServices)
                                        }
                                    }
                                }
                            }

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = themeColors.surface),
                                border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                            Text(
                                                AppStrings.refreshOnResume,
                                                fontWeight = FontWeight.Bold,
                                                color = themeColors.textPrimary,
                                                fontSize = 13.sp,
                                            )
                                            Text(AppStrings.refreshOnResumeDescription, fontSize = 11.sp, color = themeColors.textSecondary)
                                        }
                                        Switch(checked = autoRefreshOnResume, onCheckedChange = onAutoRefreshChange)
                                    }
                                    HorizontalDivider(color = themeColors.cardBorder)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                            Text(
                                                AppStrings.recentLocationFix,
                                                fontWeight = FontWeight.Bold,
                                                color = themeColors.textPrimary,
                                                fontSize = 13.sp,
                                            )
                                            Text(
                                                AppStrings.recentLocationFixDescription,
                                                fontSize = 11.sp,
                                                color = themeColors.textSecondary,
                                            )
                                        }
                                        Switch(checked = useRecentLocationFix, onCheckedChange = onRecentLocationChange)
                                    }
                                }
                            }
                        }
                    }

                    SettingsSection.MAP -> {
                        val defaultZoomSliderState =
                            rememberSliderState(
                                value = mapPreferences.defaultZoom,
                                steps = 15,
                                trackRange = 2f..18f,
                            )
                        val markerScaleSliderState =
                            rememberSliderState(
                                value = mapPreferences.markerScale,
                                trackRange = .75f..1.5f,
                            )
                        SideEffect {
                            defaultZoomSliderState.value = mapPreferences.defaultZoom
                            markerScaleSliderState.value = mapPreferences.markerScale
                        }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                        ) {
                            SettingsCard(AppStrings.mapAppearance, AppStrings.mapStylesDescription) {
                                MapStyleChoice.values().forEach { style ->
                                    Row(
                                        modifier =
                                            Modifier.fillMaxWidth().clickable {
                                                onMapPreferencesChange(mapPreferences.copy(style = style))
                                            },
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(selected = mapPreferences.style == style, onClick = {
                                            onMapPreferencesChange(mapPreferences.copy(style = style))
                                        })
                                        Text(style.title, color = themeColors.textPrimary)
                                    }
                                }
                                Text(
                                    AppStrings.initialZoom.format(mapPreferences.defaultZoom.toInt()),
                                    fontSize = 12.sp,
                                    color = themeColors.textSecondary,
                                )
                                Slider(
                                    state = defaultZoomSliderState,
                                    onValueChange = { onMapPreferencesChange(mapPreferences.copy(defaultZoom = it)) },
                                )
                                Text(AppStrings.hospitalMarkerSize, fontSize = 12.sp, color = themeColors.textSecondary)
                                Slider(
                                    state = markerScaleSliderState,
                                    onValueChange = { onMapPreferencesChange(mapPreferences.copy(markerScale = it)) },
                                )
                            }
                            SettingsCard(AppStrings.mapControls, AppStrings.mapControlsDescription) {
                                MapToggle(AppStrings.zoomButtons, mapPreferences.showZoomControls) {
                                    onMapPreferencesChange(mapPreferences.copy(showZoomControls = it))
                                }
                                MapToggle(AppStrings.compass, mapPreferences.showCompass) {
                                    onMapPreferencesChange(mapPreferences.copy(showCompass = it))
                                }
                                MapToggle(AppStrings.scaleIndicator, mapPreferences.showScaleIndicator) {
                                    onMapPreferencesChange(mapPreferences.copy(showScaleIndicator = it))
                                }
                                MapToggle(AppStrings.pinchZoom, mapPreferences.zoomGesturesEnabled) {
                                    onMapPreferencesChange(mapPreferences.copy(zoomGesturesEnabled = it))
                                }
                                MapToggle(AppStrings.rotationGestures, mapPreferences.rotationEnabled) {
                                    onMapPreferencesChange(mapPreferences.copy(rotationEnabled = it))
                                }
                                MapToggle(AppStrings.tiltGestures, mapPreferences.tiltEnabled) {
                                    onMapPreferencesChange(mapPreferences.copy(tiltEnabled = it))
                                }
                            }
                            SettingsCard(AppStrings.hospitalDisplay, AppStrings.hospitalDataSource) {
                                MapToggle(AppStrings.showHospitalMarkers, mapPreferences.showHospitals) {
                                    onMapPreferencesChange(mapPreferences.copy(showHospitals = it))
                                }
                                MapToggle(AppStrings.clusterMarkers, mapPreferences.clusteringEnabled) {
                                    onMapPreferencesChange(mapPreferences.copy(clusteringEnabled = it))
                                }
                            }
                            SettingsCard(AppStrings.locationDisplay, AppStrings.locationDisplayDescription) {
                                MapToggle(AppStrings.showLocationIndicator, mapPreferences.showLocationIndicator) {
                                    onMapPreferencesChange(mapPreferences.copy(showLocationIndicator = it))
                                }
                                MapToggle(AppStrings.showRecenterControl, mapPreferences.showLocationControl) {
                                    onMapPreferencesChange(mapPreferences.copy(showLocationControl = it))
                                }
                            }
                            SettingsCard(AppStrings.searchAndData, AppStrings.searchDataDescription) {
                                MapToggle(AppStrings.keepRecentSearches, mapPreferences.searchHistoryEnabled) {
                                    onMapPreferencesChange(mapPreferences.copy(searchHistoryEnabled = it))
                                }
                                MapToggle(AppStrings.reduceMapAnimations, mapPreferences.reduceAnimations) {
                                    onMapPreferencesChange(mapPreferences.copy(reduceAnimations = it))
                                }
                                MapToggle(AppStrings.tapBeforeSearch, mapPreferences.dataSaver) {
                                    onMapPreferencesChange(mapPreferences.copy(dataSaver = it))
                                }
                                androidx.compose.material3.TextButton(onClick = onClearSearchHistory) {
                                    Text(AppStrings.clearSearchHistory)
                                }
                            }
                            Text(
                                AppStrings.unsupportedMapLayers,
                                fontSize = 12.sp,
                                color = themeColors.textSecondary,
                            )
                        }
                    }

                    SettingsSection.CREDITS -> {
                        Column(
                            modifier = Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                        ) {
                            CreditsContent()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    description: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val themeColors = AppTheme.colors
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = themeColors.textPrimary)
            Text(description, fontSize = 12.sp, color = themeColors.textSecondary)
            content()
        }
    }
}

@Composable
private fun MapToggle(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val themeColors = AppTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), color = themeColors.textPrimary, fontSize = 13.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
