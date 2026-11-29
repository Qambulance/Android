package com.qambulance.androidapp.maps

import android.content.Context
import androidx.core.content.edit

data class MapPreferences(
    val style: MapStyleChoice = MapStyleChoice.STANDARD,
    val defaultZoom: Float = 2f,
    val markerScale: Float = 1f,
    val showZoomControls: Boolean = true,
    val showCompass: Boolean = true,
    val showScaleIndicator: Boolean = true,
    val rotationEnabled: Boolean = true,
    val tiltEnabled: Boolean = true,
    val zoomGesturesEnabled: Boolean = true,
    val clusteringEnabled: Boolean = true,
    val showHospitals: Boolean = true,
    val showLocationIndicator: Boolean = true,
    val showLocationControl: Boolean = true,
    val reduceAnimations: Boolean = false,
    val dataSaver: Boolean = false,
    val searchHistoryEnabled: Boolean = true,
)

class MapPreferencesStore(
    context: Context,
) {
    private val preferences = context.getSharedPreferences("map_preferences", Context.MODE_PRIVATE)

    fun load(): MapPreferences =
        MapPreferences(
            style =
                runCatching { MapStyleChoice.valueOf(preferences.getString("style", null) ?: "STANDARD") }
                    .getOrDefault(MapStyleChoice.STANDARD),
            defaultZoom = preferences.getFloat("default_zoom", 2f).coerceIn(2f, 18f),
            markerScale = preferences.getFloat("marker_scale", 1f).coerceIn(.75f, 1.5f),
            showZoomControls = preferences.getBoolean("zoom_controls", true),
            showCompass = preferences.getBoolean("compass", true),
            showScaleIndicator = preferences.getBoolean("scale", true),
            rotationEnabled = preferences.getBoolean("rotation", true),
            tiltEnabled = preferences.getBoolean("tilt", true),
            zoomGesturesEnabled = preferences.getBoolean("zoom_gestures", true),
            clusteringEnabled = preferences.getBoolean("clustering", true),
            showHospitals = preferences.getBoolean("show_hospitals", true),
            showLocationIndicator = preferences.getBoolean("show_location_indicator", true),
            showLocationControl = preferences.getBoolean("show_location_control", true),
            reduceAnimations = preferences.getBoolean("reduce_animations", false),
            dataSaver = preferences.getBoolean("data_saver", false),
            searchHistoryEnabled = preferences.getBoolean("search_history", true),
        )

    fun save(value: MapPreferences) {
        preferences.edit {
            putString("style", value.style.name)
            putFloat("default_zoom", value.defaultZoom)
            putFloat("marker_scale", value.markerScale)
            putBoolean("zoom_controls", value.showZoomControls)
            putBoolean("compass", value.showCompass)
            putBoolean("scale", value.showScaleIndicator)
            putBoolean("rotation", value.rotationEnabled)
            putBoolean("tilt", value.tiltEnabled)
            putBoolean("zoom_gestures", value.zoomGesturesEnabled)
            putBoolean("clustering", value.clusteringEnabled)
            putBoolean("show_hospitals", value.showHospitals)
            putBoolean("show_location_indicator", value.showLocationIndicator)
            putBoolean("show_location_control", value.showLocationControl)
            putBoolean("reduce_animations", value.reduceAnimations)
            putBoolean("data_saver", value.dataSaver)
            putBoolean("search_history", value.searchHistoryEnabled)
        }
    }
}
