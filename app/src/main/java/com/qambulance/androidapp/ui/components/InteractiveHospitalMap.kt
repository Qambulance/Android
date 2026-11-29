package com.qambulance.androidapp.ui.components

import android.content.ComponentCallbacks2
import android.content.res.Configuration
import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.qambulance.androidapp.AppStrings
import com.qambulance.androidapp.data.model.Hospital
import com.qambulance.androidapp.data.model.LocationCoordinates
import com.qambulance.androidapp.maps.MapStyleChoice
import com.qambulance.androidapp.maps.PlaceSearchResult
import com.qambulance.androidapp.ui.theme.AppTheme
import kotlinx.coroutines.delay
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import timber.log.Timber
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private const val MAP_PERF_TAG = "MapLibreStyle"

/**
 * Returns a vector-style URL or a locally bundled raster style, depending on the selected map.
 */
private fun getMapStyleBuilder(
    context: android.content.Context,
    style: MapStyleChoice,
): Style.Builder {
    val styleUrl = style.styleUrl
    if (styleUrl != null) return Style.Builder().fromUri(styleUrl)
    val satelliteStyleJson =
        context.assets
            .open("satellite-style.json")
            .bufferedReader()
            .use { it.readText() }
    return Style.Builder().fromJson(satelliteStyleJson)
}

@Composable
fun InteractiveHospitalMap(
    userLocation: LocationCoordinates?,
    searchOriginName: String?,
    hospitals: List<Hospital>,
    selectedHospital: Hospital?,
    selectedPlace: PlaceSearchResult?,
    mapStyle: MapStyleChoice,
    defaultZoom: Float,
    markerScale: Float,
    showZoomControls: Boolean,
    showCompass: Boolean,
    showScaleIndicator: Boolean,
    rotationEnabled: Boolean,
    tiltEnabled: Boolean,
    zoomGesturesEnabled: Boolean,
    clusteringEnabled: Boolean,
    reduceAnimations: Boolean,
    showLocationIndicator: Boolean,
    showLocationControl: Boolean,
    savedViewport: LocationCoordinates?,
    savedZoom: Double?,
    onViewportChanged: (LocationCoordinates, Double) -> Unit,
    onHospitalClick: (Hospital) -> Unit,
    onMapLocationClick: (LocationCoordinates) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density.toDouble()
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = AppTheme.colors

    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var isMapReady by remember { mutableStateOf(false) }
    var mapError by remember { mutableStateOf(false) }
    var cameraZoom by remember { mutableFloatStateOf(defaultZoom) }
    var cameraLatitude by remember { mutableFloatStateOf(0f) }
    var cameraFrame by remember { mutableIntStateOf(0) }

    val currentHospitals by rememberUpdatedState(hospitals)
    val currentOnHospitalClick by rememberUpdatedState(onHospitalClick)
    val currentOnMapClick by rememberUpdatedState(onMapLocationClick)
    val currentOnViewportChanged by rememberUpdatedState(onViewportChanged)
    val currentSavedViewport by rememberUpdatedState(savedViewport)
    val currentSavedZoom by rememberUpdatedState(savedZoom)
    val currentUserLocation by rememberUpdatedState(userLocation)
    val currentReduceAnimations by rememberUpdatedState(reduceAnimations)
    val currentDefaultZoom by rememberUpdatedState(defaultZoom)
    val currentMapStyle by rememberUpdatedState(mapStyle)

    // Ensure MapLibre instance is initialized
    remember(context) {
        MapLibre.getInstance(context.applicationContext)
    }

    val mapView =
        remember(context) {
            MapView(context).also { it.onCreate(null) }
        }
    val mapStartedAt = remember(mapView) { SystemClock.elapsedRealtime() }

    // MapView lifecycle management
    DisposableEffect(mapView, lifecycleOwner) {
        val memoryCallbacks =
            object : ComponentCallbacks2 {
                override fun onConfigurationChanged(newConfig: Configuration) = Unit

                @Deprecated("Deprecated in Java")
                override fun onLowMemory() = mapView.onLowMemory()

                @Deprecated("Deprecated in Java")
                override fun onTrimMemory(level: Int) = mapView.onLowMemory()
            }
        context.registerComponentCallbacks(memoryCallbacks)
        val observer =
            LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> mapView.onStart()
                    Lifecycle.Event.ON_RESUME -> mapView.onResume()
                    Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                    Lifecycle.Event.ON_STOP -> mapView.onStop()
                    Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                    else -> Unit
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStart()
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            context.unregisterComponentCallbacks(memoryCallbacks)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
            mapLibreMap = null
        }
    }

    // Async map initialization
    LaunchedEffect(mapView) {
        mapView.getMapAsync { map ->
            mapLibreMap = map

            // Camera idle listener
            map.addOnCameraIdleListener {
                val camera = map.cameraPosition
                cameraZoom = camera.zoom.toFloat()
                val target = camera.target
                if (target != null) {
                    cameraLatitude = target.latitude.toFloat()
                    currentOnViewportChanged(
                        LocationCoordinates(target.latitude, target.longitude),
                        camera.zoom,
                    )
                }
            }
            map.addOnCameraMoveListener {
                val camera = map.cameraPosition
                cameraZoom = camera.zoom.toFloat()
                cameraLatitude = camera.target?.latitude?.toFloat() ?: cameraLatitude
                cameraFrame++
            }

            // Map click listener
            map.addOnMapClickListener { point ->
                currentOnMapClick(LocationCoordinates(point.latitude, point.longitude))
                true
            }

            // Initial camera position
            val initialCenter = currentSavedViewport ?: currentUserLocation
            val initialZoom = currentSavedZoom ?: if (initialCenter != null) 14.5 else currentDefaultZoom.toDouble()
            val target = initialCenter?.let { LatLng(it.latitude, it.longitude) } ?: LatLng(0.0, 0.0)
            map.moveCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition
                        .Builder()
                        .target(target)
                        .zoom(initialZoom)
                        .build(),
                ),
            )
            Timber.tag(MAP_PERF_TAG).i(
                "MapLibre ready callback in %d ms",
                SystemClock.elapsedRealtime() - mapStartedAt,
            )
        }
    }

    LaunchedEffect(mapLibreMap, showCompass, rotationEnabled, tiltEnabled, zoomGesturesEnabled) {
        mapLibreMap?.uiSettings?.apply {
            isScrollGesturesEnabled = true
            isCompassEnabled = showCompass
            isRotateGesturesEnabled = rotationEnabled
            isTiltGesturesEnabled = tiltEnabled
            isZoomGesturesEnabled = zoomGesturesEnabled
        }
    }

    // Dynamic style update
    LaunchedEffect(mapLibreMap, mapStyle) {
        val map = mapLibreMap ?: return@LaunchedEffect
        isMapReady = false
        mapError = false
        map.setStyle(getMapStyleBuilder(context, mapStyle)) {
            isMapReady = true
            mapError = false
            Timber.tag(MAP_PERF_TAG).i(
                "MapLibre style loaded in %d ms: %s",
                SystemClock.elapsedRealtime() - mapStartedAt,
                mapStyle.name,
            )
        }
        delay(15_000)
        if (!isMapReady) mapError = true
    }

    // Camera target updates
    LaunchedEffect(
        mapLibreMap,
        userLocation,
        searchOriginName,
        selectedHospital,
        selectedPlace,
        defaultZoom,
        reduceAnimations,
    ) {
        val map = mapLibreMap ?: return@LaunchedEffect
        val searchOriginTarget =
            if (searchOriginName != null) {
                userLocation?.let { LatLng(it.latitude, it.longitude) }
            } else {
                null
            }
        val target =
            selectedPlace?.let { LatLng(it.latitude, it.longitude) }
                ?: selectedHospital?.let { LatLng(it.latitude, it.longitude) }
                ?: searchOriginTarget
                ?: currentSavedViewport?.let { LatLng(it.latitude, it.longitude) }
                ?: userLocation?.let { LatLng(it.latitude, it.longitude) }
        val zoom =
            if (selectedPlace != null ||
                selectedHospital != null ||
                searchOriginName != null ||
                (userLocation != null && savedViewport == null)
            ) {
                14.5
            } else {
                currentSavedZoom ?: defaultZoom.toDouble()
            }
        if (target != null) {
            moveCamera(map, target, zoom, reduceAnimations)
        } else if (savedViewport == null && userLocation == null) {
            moveCamera(map, LatLng(0.0, 0.0), defaultZoom.toDouble(), true)
        }
    }

    // User location beacon pulse animation
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0.15f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "pulseAlpha",
    )

    BoxWithConstraints(
        modifier =
            modifier
                .clipToBounds()
                .background(colors.mapBackground)
                .testTag("map_view"),
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        // 1. OpenGL Hardware-Accelerated Vector MapView
        AndroidView(factory = { mapView }, modifier = Modifier.fillMaxSize())

        if (!isMapReady && !mapError) {
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = .94f),
                shadowElevation = 4.dp,
            ) {
                CircularProgressIndicator(Modifier.padding(14.dp).size(28.dp), strokeWidth = 3.dp)
            }
        }

        // Theme-aware location and hospital markers are overlaid on the native map.
        if (showLocationIndicator && userLocation != null && isMapReady) {
            val userScreenPos =
                remember(mapLibreMap, userLocation, cameraFrame, widthPx, heightPx) {
                    val map = mapLibreMap
                    if (map != null && mapView.width > 0 && mapView.height > 0) {
                        val p = map.projection.toScreenLocation(LatLng(userLocation.latitude, userLocation.longitude))
                        Offset(p.x, p.y).takeIf {
                            it.x in 0f..mapView.width.toFloat() && it.y in 0f..mapView.height.toFloat()
                        }
                    } else {
                        null
                    }
                }

            userScreenPos?.let { position ->
                Box(
                    modifier =
                        Modifier
                            .graphicsLayer {
                                translationX = position.x - size.width / 2f
                                translationY = position.y - size.height / 2f
                            }.size(40.dp)
                            .testTag("user_location_marker"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(36.dp)
                                .background(colors.primary.copy(alpha = pulseAlpha), CircleShape),
                    )
                    Box(
                        modifier =
                            Modifier
                                .size(16.dp)
                                .background(colors.primary, CircleShape)
                                .border(2.dp, Color.White, CircleShape),
                    )
                }
            }
        }

        selectedPlace?.takeIf { isValidCoordinate(it.latitude, it.longitude) }?.let { place ->
            val placeScreenPosition =
                remember(mapLibreMap, place, cameraFrame, widthPx, heightPx) {
                    val map = mapLibreMap
                    if (map != null && isMapReady && mapView.width > 0 && mapView.height > 0) {
                        val point = map.projection.toScreenLocation(LatLng(place.latitude, place.longitude))
                        Offset(point.x, point.y).takeIf {
                            it.x in 0f..mapView.width.toFloat() && it.y in 0f..mapView.height.toFloat()
                        }
                    } else {
                        null
                    }
                }
            placeScreenPosition?.let { position ->
                Box(
                    modifier =
                        Modifier
                            .graphicsLayer {
                                translationX = position.x - size.width / 2f
                                translationY = position.y - size.height
                            }.size(40.dp)
                            .testTag("selected_place_marker"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Place,
                        contentDescription = AppStrings.selectedPlaceMarkerNamed.format(place.name),
                        tint = colors.primary,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }
        }

        // Rich pins stay inside the map viewport and are positioned relative to their rendered size.
        val validHospitals = hospitals.filter { isValidCoordinate(it.latitude, it.longitude) }
        validHospitals.forEachIndexed { index, hospital ->
            val markerScreenPos =
                remember(mapLibreMap, hospital, cameraFrame, widthPx, heightPx) {
                    val map = mapLibreMap
                    if (map != null && isMapReady && mapView.width > 0 && mapView.height > 0) {
                        val p = map.projection.toScreenLocation(LatLng(hospital.latitude, hospital.longitude))
                        Offset(p.x, p.y).takeIf {
                            it.x in 0f..mapView.width.toFloat() && it.y in 0f..mapView.height.toFloat()
                        }
                    } else {
                        null
                    }
                }

            val isSelected = selectedHospital == hospital
            val pinColor = if (isSelected) colors.primary else colors.accent
            markerScreenPos?.let { position ->
                Box(
                    modifier =
                        Modifier
                            .graphicsLayer {
                                translationX = position.x - size.width / 2f
                                translationY = position.y - size.height
                            }.testTag("hospital_marker_$index")
                            .clickable { currentOnHospitalClick(hospital) },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (isSelected) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colors.cardBackground,
                                shadowElevation = 8.dp,
                                border = androidx.compose.foundation.BorderStroke(2.dp, colors.primary),
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = hospital.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        color = colors.textPrimary,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = hospital.formattedDistance,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.accent,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                        }

                        Box(
                            modifier =
                                Modifier
                                    .size((36f * markerScale).dp)
                                    .shadow(6.dp, CircleShape)
                                    .background(pinColor, CircleShape)
                                    .border(2.dp, colors.cardBackground, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalHospital,
                                contentDescription = AppStrings.hospitalMarkerNamed.format(hospital.name),
                                tint = if (pinColor.luminance() > 0.5f) Color.Black else Color.White,
                                modifier = Modifier.size((20f * markerScale).dp),
                            )
                        }
                    }
                }
            }
        }

        // 3. Distance Scale Indicator
        if (showScaleIndicator && isMapReady && mapLibreMap != null) {
            val metersPerPixel =
                156543.03392 * cos(Math.toRadians(cameraLatitude.toDouble())) /
                    (2.0.pow(cameraZoom.toDouble()))
            val scaleMeters = niceScaleLength(metersPerPixel * 100.0 * density)
            val widthDp = (scaleMeters / metersPerPixel / density).toFloat()
            Surface(
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 86.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = .92f),
                shape = RoundedCornerShape(4.dp),
                shadowElevation = 2.dp,
            ) {
                Column(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                    Text(
                        if (scaleMeters >= 1000) {
                            AppStrings.kilometers.format(scaleMeters / 1000)
                        } else {
                            AppStrings.meters.format(scaleMeters)
                        },
                        style = MaterialTheme.typography.labelSmall,
                    )
                    Box(Modifier.padding(top = 2.dp).size(width = widthDp.dp, height = 2.dp).background(Color.DarkGray))
                }
            }
        }

        // 4. Map Control Floating Action Buttons (Zoom In, Zoom Out, Show All, Recenter)
        Column(
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 86.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.End,
        ) {
            if (showZoomControls) {
                SmallFloatingActionButton(
                    onClick = { mapLibreMap?.animateCamera(CameraUpdateFactory.zoomIn()) },
                    containerColor = colors.cardBackground,
                    contentColor = colors.textPrimary,
                    modifier = Modifier.testTag("zoom_in_button"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = AppStrings.zoomIn)
                }

                SmallFloatingActionButton(
                    onClick = { mapLibreMap?.animateCamera(CameraUpdateFactory.zoomOut()) },
                    containerColor = colors.cardBackground,
                    contentColor = colors.textPrimary,
                    modifier = Modifier.testTag("zoom_out_button"),
                ) {
                    Icon(Icons.Default.Remove, contentDescription = AppStrings.zoomOut)
                }
            }

            if (validHospitals.isNotEmpty()) {
                SmallFloatingActionButton(
                    onClick = {
                        runCatching {
                            val bounds =
                                LatLngBounds
                                    .Builder()
                                    .apply {
                                        validHospitals.forEach { include(LatLng(it.latitude, it.longitude)) }
                                    }.build()
                            mapLibreMap?.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 72))
                        }
                    },
                    containerColor = colors.cardBackground,
                    contentColor = colors.textPrimary,
                ) {
                    Icon(Icons.Default.ZoomOutMap, contentDescription = AppStrings.showAllHospitals)
                }
            }

            if (showLocationControl && userLocation != null) {
                SmallFloatingActionButton(
                    onClick = {
                        mapLibreMap?.let { moveCamera(it, LatLng(userLocation.latitude, userLocation.longitude), 14.5, reduceAnimations) }
                    },
                    containerColor = colors.primary,
                    contentColor = if (colors.isDark) Color.Black else Color.White,
                    modifier = Modifier.testTag("recenter_button"),
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = AppStrings.recenterMap)
                }
            }
        }
    }
}

private data class Offset(
    val x: Float,
    val y: Float,
)

private fun isValidCoordinate(
    latitude: Double,
    longitude: Double,
) = latitude.isFinite() && latitude in -90.0..90.0 && longitude.isFinite() && longitude in -180.0..180.0

private fun niceScaleLength(estimatedMeters: Double): Int {
    if (!estimatedMeters.isFinite() || estimatedMeters <= 0) return 100
    val power = 10.0.pow(floor(log10(estimatedMeters)))
    val ratio = estimatedMeters / power
    val niceRatio =
        when {
            ratio < 1.5 -> 1.0
            ratio < 3.5 -> 2.0
            ratio < 7.5 -> 5.0
            else -> 10.0
        }
    return (niceRatio * power).toInt().coerceAtLeast(1)
}

private fun moveCamera(
    map: MapLibreMap,
    target: LatLng,
    zoom: Double,
    reduceAnimations: Boolean,
) {
    val update = CameraUpdateFactory.newLatLngZoom(target, zoom)
    if (reduceAnimations) map.moveCamera(update) else map.animateCamera(update, 500)
}
