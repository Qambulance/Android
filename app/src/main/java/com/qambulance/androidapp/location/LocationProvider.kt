package com.qambulance.androidapp.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.qambulance.androidapp.data.model.LocationCoordinates
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

interface ILocationProvider {
    fun hasLocationPermission(): Boolean

    fun isLocationEnabled(): Boolean

    suspend fun getCurrentLocation(allowRecentFix: Boolean = true): LocationCoordinates?
}

class LocationProvider(
    private val context: Context,
) : ILocationProvider {
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    override fun hasLocationPermission(): Boolean {
        val fineLocation =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED

        val coarseLocation =
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED

        return fineLocation || coarseLocation
    }

    override fun isLocationEnabled(): Boolean =
        try {
            locationManager?.isLocationEnabled == true
        } catch (_: RuntimeException) {
            false
        }

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(allowRecentFix: Boolean): LocationCoordinates? {
        if (!hasLocationPermission() || locationManager == null) {
            return null
        }

        // Try getting last known location first from GPS or Network
        val providers =
            listOf(
                LocationManager.GPS_PROVIDER,
                LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER,
            )

        var bestLocation: Location? = null
        for (provider in providers) {
            try {
                if (locationManager.isProviderEnabled(provider)) {
                    val loc = locationManager.getLastKnownLocation(provider)
                    if (loc != null && (bestLocation == null || loc.accuracy < bestLocation.accuracy)) {
                        bestLocation = loc
                    }
                }
            } catch (_: SecurityException) {
            }
        }

        if (allowRecentFix && bestLocation != null && System.currentTimeMillis() - bestLocation.time in 0..120_000) {
            return LocationCoordinates(bestLocation.latitude, bestLocation.longitude)
        }

        // If no last known location, request a single location update with timeout
        return try {
            withTimeoutOrNull(20_000) {
                suspendCancellableCoroutine { continuation ->
                    val listener =
                        object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                locationManager.removeUpdates(this)
                                if (continuation.isActive) {
                                    continuation.resume(LocationCoordinates(location.latitude, location.longitude))
                                }
                            }

                            @Deprecated("Deprecated in Java")
                            override fun onStatusChanged(
                                provider: String?,
                                status: Int,
                                extras: Bundle?,
                            ) {}

                            override fun onProviderEnabled(provider: String) {}

                            override fun onProviderDisabled(provider: String) {}
                        }

                    val provider =
                        when {
                            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
                            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
                            else -> null
                        }

                    if (provider != null) {
                        try {
                            locationManager.requestLocationUpdates(
                                provider,
                                0L,
                                0f,
                                listener,
                                Looper.getMainLooper(),
                            )
                            continuation.invokeOnCancellation {
                                locationManager.removeUpdates(listener)
                            }
                        } catch (_: SecurityException) {
                            continuation.resume(null)
                        }
                    } else {
                        continuation.resume(null)
                    }
                }
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
    }
}
