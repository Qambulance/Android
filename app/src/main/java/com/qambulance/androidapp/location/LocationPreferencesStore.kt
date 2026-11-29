package com.qambulance.androidapp.location

import android.content.Context
import androidx.core.content.edit
import com.qambulance.androidapp.data.model.LocationCoordinates

data class LocationAppPreferences(
    val autoRefreshOnResume: Boolean = true,
    val useRecentLocationFix: Boolean = true,
    val manualLocation: LocationCoordinates? = null,
    val preferManualLocation: Boolean = false,
)

interface LocationPreferencesStore {
    fun load(): LocationAppPreferences

    fun save(preferences: LocationAppPreferences)
}

class AndroidLocationPreferencesStore(
    context: Context,
) : LocationPreferencesStore {
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): LocationAppPreferences {
        val manualLocation =
            preferences.getString(KEY_MANUAL_LATITUDE, null)?.toDoubleOrNull()?.let { latitude ->
                preferences.getString(KEY_MANUAL_LONGITUDE, null)?.toDoubleOrNull()?.let { longitude ->
                    if (latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                        LocationCoordinates(latitude, longitude)
                    } else {
                        null
                    }
                }
            }
        return LocationAppPreferences(
            autoRefreshOnResume = preferences.getBoolean(KEY_AUTO_REFRESH, true),
            useRecentLocationFix = preferences.getBoolean(KEY_RECENT_FIX, true),
            manualLocation = manualLocation,
            preferManualLocation = preferences.getBoolean(KEY_PREFER_MANUAL, false),
        )
    }

    override fun save(preferences: LocationAppPreferences) {
        this.preferences.edit {
            putBoolean(KEY_AUTO_REFRESH, preferences.autoRefreshOnResume)
            putBoolean(KEY_RECENT_FIX, preferences.useRecentLocationFix)
            putBoolean(KEY_PREFER_MANUAL, preferences.preferManualLocation)
            val location = preferences.manualLocation
            if (location == null) {
                remove(KEY_MANUAL_LATITUDE)
                remove(KEY_MANUAL_LONGITUDE)
            } else {
                putString(KEY_MANUAL_LATITUDE, location.latitude.toString())
                putString(KEY_MANUAL_LONGITUDE, location.longitude.toString())
            }
        }
    }

    private companion object {
        const val PREFERENCES_NAME = "location_preferences"
        const val KEY_AUTO_REFRESH = "auto_refresh_on_resume"
        const val KEY_RECENT_FIX = "use_recent_location_fix"
        const val KEY_MANUAL_LATITUDE = "manual_latitude"
        const val KEY_MANUAL_LONGITUDE = "manual_longitude"
        const val KEY_PREFER_MANUAL = "prefer_manual_location"
    }
}

class InMemoryLocationPreferencesStore(
    private var preferences: LocationAppPreferences = LocationAppPreferences(),
) : LocationPreferencesStore {
    override fun load() = preferences

    override fun save(preferences: LocationAppPreferences) {
        this.preferences = preferences
    }
}
