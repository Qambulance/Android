package com.qambulance.androidapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.qambulance.androidapp.AppStrings
import com.qambulance.androidapp.data.model.Hospital
import com.qambulance.androidapp.ui.theme.AppTheme
import java.util.Locale

/**
 * Reusable visual card component for a hospital.
 */
@Composable
fun HospitalVisualCard(
    hospital: Hospital,
    modifier: Modifier = Modifier,
    isDetailed: Boolean = false,
    onClick: (() -> Unit)? = null,
    onCall: () -> Unit = {},
    onDirections: () -> Unit = {},
    onShare: () -> Unit = {},
    onCopy: () -> Unit = {},
) {
    val themeColors = AppTheme.colors

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = themeColors.cardBackground),
        border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .testTag("hospital_card_${hospital.name.replace(" ", "_")}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(if (isDetailed) 48.dp else 40.dp)
                                .background(themeColors.accent.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalHospital,
                            contentDescription = AppStrings.hospitalIcon,
                            tint = themeColors.accent,
                            modifier = Modifier.size(if (isDetailed) 28.dp else 22.dp),
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = hospital.name,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (isDetailed) 18.sp else 15.sp,
                            color = themeColors.textPrimary,
                            maxLines = if (isDetailed) 2 else 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = AppStrings.emergencyMedicalUnit,
                            fontSize = 11.sp,
                            color = themeColors.textSecondary,
                        )
                    }
                }

                // Distance Badge
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = themeColors.accent.copy(alpha = 0.15f),
                    modifier = Modifier.padding(start = 8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.NearMe,
                            contentDescription = AppStrings.distance,
                            tint = themeColors.accent,
                            modifier = Modifier.size(12.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = hospital.formattedDistance,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = themeColors.accent,
                        )
                    }
                }
            }

            if (isDetailed) {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = themeColors.cardBorder)
                Spacer(modifier = Modifier.height(14.dp))

                hospital.address?.let { address ->
                    Text(AppStrings.address, fontSize = 11.sp, color = themeColors.textSecondary)
                    Text(address, fontSize = 13.sp, color = themeColors.textPrimary)
                }
                hospital.facilityType?.let { Text(AppStrings.facility.format(it), fontSize = 12.sp, color = themeColors.textSecondary) }
                hospital.emergencyDepartment?.let {
                    Text(
                        AppStrings.emergencyDepartment.format(it),
                        fontSize = 12.sp,
                        color = themeColors.textSecondary,
                    )
                }
                hospital.specialities?.let { Text(AppStrings.specialities.format(it), fontSize = 12.sp, color = themeColors.textSecondary) }

                // Coordinates and actual backend distance; no estimated travel time is shown.
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        Text(text = AppStrings.coordinates, fontSize = 11.sp, color = themeColors.textSecondary)
                        Text(
                            text = String.format(Locale.US, "%.4f, %.4f", hospital.latitude, hospital.longitude),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = themeColors.textPrimary,
                        )
                    }

                    if (hospital.phoneNumber.isNullOrBlank()) {
                        Text(
                            AppStrings.phoneUnavailable,
                            fontSize = 11.sp,
                            color = themeColors.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isDetailed) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Button(
                            onClick = onCall,
                            enabled = hospital.phoneNumber.isUsableHospitalNumber(),
                            colors = ButtonDefaults.buttonColors(containerColor = themeColors.accent),
                            shape = RoundedCornerShape(12.dp),
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .testTag("action_call_button"),
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = AppStrings.call, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (hospital.phoneNumber.isUsableHospitalNumber()) AppStrings.call else AppStrings.callUnavailable,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Button(
                            onClick = onDirections,
                            enabled = hospital.latitude in -90.0..90.0 && hospital.longitude in -180.0..180.0,
                            colors = ButtonDefaults.buttonColors(containerColor = themeColors.primary),
                            shape = RoundedCornerShape(12.dp),
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .testTag("action_route_button"),
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = AppStrings.navigate, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                AppStrings.navigate,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (themeColors.isDark) Color.Black else Color.White,
                            )
                        }
                    }
                }
                if (isDetailed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        androidx.compose.material3.OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                            Text(AppStrings.share)
                        }
                        androidx.compose.material3.OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                            Text(AppStrings.copyAddress)
                        }
                    }
                }
            }
        }
    }
}

private fun String?.isUsableHospitalNumber(): Boolean = !isNullOrBlank() && count(Char::isDigit) >= 3

/**
 * Reusable visual list of hospitals opened from the map controls.
 */
@Composable
fun HospitalListVisual(
    hospitals: List<Hospital>,
    onDismiss: () -> Unit,
    onSelectHospital: (Hospital) -> Unit,
    modifier: Modifier = Modifier,
) {
    val themeColors = AppTheme.colors

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .clickable(onClick = onDismiss)
                .testTag("hospital_list_visual_backdrop"),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = themeColors.surface,
            shadowElevation = 20.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.78f)
                    .clickable(enabled = false) {}
                    .testTag("hospital_list_visual_sheet"),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .padding(top = 12.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = AppStrings.nearestHospitals,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Black,
                                color = themeColors.textPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = themeColors.accent.copy(alpha = 0.15f),
                            ) {
                                Text(
                                    text = "${hospitals.size}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = themeColors.accent,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Text(
                            text = AppStrings.hospitalSearchRadius,
                            fontSize = 12.sp,
                            color = themeColors.textSecondary,
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_hospital_list_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppStrings.close,
                            tint = themeColors.textSecondary,
                        )
                    }
                }

                HorizontalDivider(color = themeColors.cardBorder)

                if (hospitals.isEmpty()) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.LocalHospital,
                                contentDescription = AppStrings.hospitalIcon,
                                tint = themeColors.textSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = AppStrings.noHospitalsLoaded,
                                fontSize = 15.sp,
                                color = themeColors.textSecondary,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = AppStrings.loadHospitalsPrompt,
                                fontSize = 12.sp,
                                color = themeColors.textSecondary.copy(alpha = 0.8f),
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .testTag("hospitals_lazy_list"),
                    ) {
                        itemsIndexed(hospitals) { index, hospital ->
                            HospitalVisualCard(
                                hospital = hospital,
                                isDetailed = false,
                                onClick = { onSelectHospital(hospital) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Single hospital visual detail popup (same kind of visual, but for that specific hospital only).
 */
@Composable
fun HospitalDetailVisual(
    hospital: Hospital,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onCall: () -> Unit = {},
    onDirections: () -> Unit = {},
    onShare: () -> Unit = {},
    onCopy: () -> Unit = {},
) {
    val themeColors = AppTheme.colors
    var sheetState by remember(hospital) { mutableIntStateOf(1) }
    val sheetHeights = listOf(.34f, .58f, .86f)

    Box(
        modifier = modifier.fillMaxSize().testTag("hospital_detail_visual_backdrop"),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = themeColors.surface,
            shadowElevation = 20.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, themeColors.cardBorder),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(sheetHeights[sheetState])
                    .draggable(
                        orientation = Orientation.Vertical,
                        state =
                            rememberDraggableState { delta ->
                                if (delta < -12f) sheetState = (sheetState + 1).coerceAtMost(2)
                                if (delta > 12f) sheetState = (sheetState - 1).coerceAtLeast(0)
                            },
                    ).testTag("hospital_detail_visual_sheet"),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
            ) {
                // Header with close button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = AppStrings.hospitalDetails,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = themeColors.textPrimary,
                    )

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_hospital_detail_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = AppStrings.close,
                            tint = themeColors.textSecondary,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // The Hospital Card in detailed mode
                HospitalVisualCard(
                    hospital = hospital,
                    isDetailed = true,
                    onCall = onCall,
                    onDirections = onDirections,
                    onShare = onShare,
                    onCopy = onCopy,
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
