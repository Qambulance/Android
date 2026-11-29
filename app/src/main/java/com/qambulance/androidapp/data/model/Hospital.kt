package com.qambulance.androidapp.data.model

import java.util.Locale

data class Hospital(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val distance: Long,
    val phoneNumber: String? = null,
    val directionsUrl: String? = null,
    val address: String? = null,
    val facilityType: String? = null,
    val emergencyDepartment: String? = null,
    val specialities: String? = null,
) {
    val formattedDistance: String
        get() =
            if (distance < 1000) {
                "$distance m"
            } else {
                String.format(Locale.US, "%.1f km", distance / 1000.0)
            }
}

data class LocationCoordinates(
    val latitude: Double,
    val longitude: Double,
)

data class QuickResponse(
    val ok: Boolean,
    val hospitals: List<Hospital> = emptyList(),
    val msg: String = "",
)
