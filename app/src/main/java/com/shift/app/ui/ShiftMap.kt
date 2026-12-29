package com.shift.app.ui

import android.graphics.PointF
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.shift.app.R
import com.shift.app.data.GeoPoint
import org.maplibre.android.annotations.Polyline
import org.maplibre.android.annotations.PolylineOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import kotlin.math.roundToInt

/** Lets a screen control the embedded map (camera moves). */
class MapController {
    var map: MapLibreMap? = null

    fun animateTo(p: GeoPoint, zoom: Double = 14.0) {
        map?.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(p.lat, p.lon), zoom), 500)
    }

    fun zoomBy(delta: Double) {
        map?.animateCamera(CameraUpdateFactory.zoomBy(delta), 200)
    }
}

private fun rasterStyleJson(style: String): String {
    val light = style == "LIGHT"
    val bg = if (light) "#EEF1EC" else "#101418"
    val kind = if (light) "World_Light_Gray" else "World_Dark_Gray"
    val baseTiles = "https://services.arcgisonline.com/ArcGIS/rest/services/Canvas/${kind}_Base/MapServer/tile/{z}/{y}/{x}"
    val refTiles = "https://services.arcgisonline.com/ArcGIS/rest/services/Canvas/${kind}_Reference/MapServer/tile/{z}/{y}/{x}"
    val attr = "© Esri, HERE, Garmin, © OpenStreetMap contributors"
    return "{\"version\":8,\"name\":\"SHIFT\",\"sources\":{" +
        "\"base\":{\"type\":\"raster\",\"tiles\":[\"$baseTiles\"],\"tileSize\":256,\"minzoom\":0,\"maxzoom\":16,\"attribution\":\"$attr\"}," +
        "\"ref\":{\"type\":\"raster\",\"tiles\":[\"$refTiles\"],\"tileSize\":256,\"minzoom\":0,\"maxzoom\":16}}," +
        "\"layers\":[{\"id\":\"bg\",\"type\":\"background\",\"paint\":{\"background-color\":\"$bg\"}}," +
        "{\"id\":\"base\",\"type\":\"raster\",\"source\":\"base\"}," +
        "{\"id\":\"ref\",\"type\":\"raster\",\"source\":\"ref\"}]}"
}

/**
 * Interactive MapLibre map with:
 * - tap to select a coordinate
 * - a draggable target pin (Compose overlay projected from map coordinates)
 * - markers for the real location and the active mock location
 * - route polyline
 */
@Composable
fun ShiftMapView(
    controller: MapController,
    initialCenter: GeoPoint,
    initialZoom: Double,
    target: GeoPoint?,
    real: GeoPoint?,
    active: GeoPoint?,
    routePoints: List<GeoPoint>?,
    styleName: String,
    bottomAttributionInsetDp: Int = 200,
    onTap: (GeoPoint) -> Unit,
    onDragTarget: (GeoPoint) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val density = LocalDensity.current
    val mapView = remember { MapView(context) }
    val onTapState = rememberUpdatedState(onTap)
    val onDragState = rememberUpdatedState(onDragTarget)

    var ready by remember { mutableStateOf(false) }
    var cameraTick by remember { mutableIntStateOf(0) }
    var styleVersion by remember { mutableIntStateOf(0) }
    var routeLine by remember { mutableStateOf<Polyline?>(null) }
    var routeCasing by remember { mutableStateOf<Polyline?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> runCatching { mapView.onStart() }
                Lifecycle.Event.ON_RESUME -> runCatching { mapView.onResume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { mapView.onPause() }
                Lifecycle.Event.ON_STOP -> runCatching { mapView.onStop() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val state = lifecycleOwner.lifecycle.currentState
            runCatching { if (state.isAtLeast(Lifecycle.State.RESUMED)) mapView.onPause() }
            runCatching { if (state.isAtLeast(Lifecycle.State.STARTED)) mapView.onStop() }
            runCatching { mapView.onDestroy() }
            controller.map = null
        }
    }

    Box(modifier) {
        AndroidView(
            factory = {
                mapView.onCreate(null)
                val state = lifecycleOwner.lifecycle.currentState
                if (state.isAtLeast(Lifecycle.State.STARTED)) runCatching { mapView.onStart() }
                if (state.isAtLeast(Lifecycle.State.RESUMED)) runCatching { mapView.onResume() }
                mapView.getMapAsync { map ->
                    controller.map = map
                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(initialCenter.lat, initialCenter.lon))
                        .zoom(initialZoom)
                        .build()
                    val bottomPx = with(density) { bottomAttributionInsetDp.dp.roundToPx() }
                    val sidePx = with(density) { 12.dp.roundToPx() }
                    runCatching {
                        map.uiSettings.setAttributionMargins(sidePx, 0, 0, bottomPx)
                        map.uiSettings.isAttributionEnabled = true
                        map.uiSettings.isLogoEnabled = false
                        map.uiSettings.isCompassEnabled = false
                        map.uiSettings.isRotateGesturesEnabled = false
                        map.uiSettings.isTiltGesturesEnabled = false
                    }
                    map.addOnMapClickListener { ll ->
                        onTapState.value(GeoPoint(ll.latitude, ll.longitude))
                        true
                    }
                    map.addOnCameraMoveListener { cameraTick++ }
                    map.addOnCameraIdleListener { cameraTick++ }
                    ready = true
                }
                mapView
            },
            modifier = Modifier.fillMaxSize()
        )

        // Load / switch style
        LaunchedEffect(ready, styleName) {
            if (!ready) return@LaunchedEffect
            val map = controller.map ?: return@LaunchedEffect
            styleVersion = 0
            runCatching {
                map.setStyle(Style.Builder().fromJson(rasterStyleJson(styleName))) { _ ->
                    styleVersion++
                    cameraTick++
                }
            }
        }

        // Route polyline (recreated after each style load)
        LaunchedEffect(styleVersion, routePoints) {
            val map = controller.map ?: return@LaunchedEffect
            runCatching { routeCasing?.let { map.removePolyline(it) } }
            runCatching { routeLine?.let { map.removePolyline(it) } }
            routeCasing = null
            routeLine = null
            val pts = routePoints
            if (styleVersion > 0 && pts != null && pts.size >= 2) {
                val lls = pts.map { LatLng(it.lat, it.lon) }
                runCatching {
                    routeCasing = map.addPolyline(
                        PolylineOptions().addAll(lls).color(0xCC0E1317.toInt()).width(9f)
                    )
                    routeLine = map.addPolyline(
                        PolylineOptions().addAll(lls).color(0xFFA3F36B.toInt()).width(5f)
                    )
                }
            }
        }

        val tick = cameraTick
        if (ready) {
            // Real location marker
            real?.let { p ->
                val pos = remember(tick, p) {
                    controller.map?.projection?.toScreenLocation(LatLng(p.lat, p.lon))
                }
                if (pos != null) {
                    val outer = with(density) { 22.dp.roundToPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(pos.x.roundToInt() - outer / 2, pos.y.roundToInt() - outer / 2) }
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF2E6BFF).copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.5.dp, Color(0xFF2E6BFF), CircleShape)
                        )
                    }
                }
            }

            // Active mock location marker
            active?.let { p ->
                val pos = remember(tick, p) {
                    controller.map?.projection?.toScreenLocation(LatLng(p.lat, p.lon))
                }
                if (pos != null) {
                    val outer = with(density) { 36.dp.roundToPx() }
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(pos.x.roundToInt() - outer / 2, pos.y.roundToInt() - outer / 2) }
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFA3F36B).copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFA3F36B).copy(alpha = 0.55f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFA3F36B))
                                    .border(2.dp, Color(0xFF101418), CircleShape)
                            )
                        }
                    }
                }
            }

            // Draggable target pin
            target?.let { t ->
                val targetScreen = remember(tick, t) {
                    controller.map?.projection?.toScreenLocation(LatLng(t.lat, t.lon))
                        ?.let { Offset(it.x, it.y) }
                }
                if (targetScreen != null) {
                    val pinW = with(density) { 36.dp.roundToPx() }
                    val pinH = with(density) { 46.dp.roundToPx() }
                    var dragPos by remember { mutableStateOf<Offset?>(null) }
                    val currentScreen = rememberUpdatedState(targetScreen)
                    val drawPos = dragPos ?: targetScreen
                    Image(
                        painter = painterResource(R.drawable.ic_pin_marker),
                        contentDescription = "Target location pin",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (drawPos.x - pinW / 2f).roundToInt(),
                                    (drawPos.y - pinH).roundToInt()
                                )
                            }
                            .size(36.dp, 46.dp)
                            .pointerInputDrag(
                                onStart = {
                                    dragPos = currentScreen.value
                                    runCatching { controller.map?.uiSettings?.setScrollGesturesEnabled(false) }
                                },
                                onMove = { delta ->
                                    val base = dragPos ?: currentScreen.value
                                    val next = base + delta
                                    dragPos = next
                                    val ll = controller.map?.projection?.fromScreenLocation(PointF(next.x, next.y))
                                    if (ll != null) onDragState.value(GeoPoint(ll.latitude, ll.longitude))
                                },
                                onEnd = {
                                    dragPos = null
                                    runCatching { controller.map?.uiSettings?.setScrollGesturesEnabled(true) }
                                }
                            )
                    )
                }
            }
        }
    }
}

private fun Modifier.pointerInputDrag(
    onStart: () -> Unit,
    onMove: (Offset) -> Unit,
    onEnd: () -> Unit
): Modifier = this.then(
    Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { _ -> onStart() },
            onDrag = { change, dragAmount ->
                change.consume()
                onMove(dragAmount)
            },
            onDragEnd = { onEnd() },
            onDragCancel = { onEnd() }
        )
    }
)
