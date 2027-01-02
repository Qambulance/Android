package com.qambulance.qambulance

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.qambulance.qambulance.maps.MapPreferences
import com.qambulance.qambulance.maps.MapPreferencesStore
import com.qambulance.qambulance.maps.MapStyleChoice
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapPreferencesStoreTest {
    @Test
    fun preferencesPersistAcrossStoreInstances() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        context
            .getSharedPreferences("map_preferences", android.content.Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
        val expected =
            MapPreferences(
                style = MapStyleChoice.SATELLITE,
                defaultZoom = 9f,
                markerScale = 1.25f,
                showZoomControls = false,
                showCompass = false,
                showScaleIndicator = false,
                rotationEnabled = false,
                tiltEnabled = false,
                zoomGesturesEnabled = true,
                clusteringEnabled = false,
                showHospitals = false,
                showLocationIndicator = false,
                showLocationControl = false,
                reduceAnimations = true,
                dataSaver = true,
                searchHistoryEnabled = false,
            )

        MapPreferencesStore(context).save(expected)

        assertEquals(expected, MapPreferencesStore(context).load())
        context
            .getSharedPreferences("map_preferences", android.content.Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }
}
