package com.masabinhok.gati.map

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.masabinhok.gati.core.model.LatLng
import com.masabinhok.gati.map.pack.InstalledPack
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.android.geometry.LatLng as MlLatLng

/** A line drawn on the map (a route or a recorded track). */
data class MapLine(val id: String, val points: List<LatLng>, val color: Color, val widthDp: Float = 5f)

/** A dot on the map (a place, a start/end point...). */
data class MapPin(val id: String, val point: LatLng, val color: Color, val label: String? = null)

/** Where the camera should look. A new object = move the camera. */
sealed interface MapCamera {
    /** Show all these points, with some padding around them. */
    data class Fit(val points: List<LatLng>, val paddingPx: Int = 120) : MapCamera
    data class Center(val point: LatLng, val zoom: Double = 14.0) : MapCamera
    /** Riding mode: follow you, rotated to your heading, tilted forward. */
    data class Follow(val point: LatLng, val bearing: Double, val zoom: Double = 16.5) : MapCamera
}

/** Kathmandu valley, shown when there's nothing else to look at. */
val DefaultCamera = MapCamera.Center(LatLng(27.7041, 85.3145), 11.5)

/**
 * The offline map. Everything it shows comes from the map pack on the phone;
 * it never needs the internet.
 *
 * Lines, pins and your position are drawn as GeoJSON layers on top of the
 * style, which is cheap to update every second during a ride.
 */
@Composable
fun GatiMap(
    pack: InstalledPack,
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    lines: List<MapLine> = emptyList(),
    pins: List<MapPin> = emptyList(),
    me: LatLng? = null,
    camera: MapCamera = DefaultCamera,
    onLongPress: ((LatLng) -> Unit)? = null,
    onTap: ((LatLng) -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    val longPress by rememberUpdatedState(onLongPress)
    val tap by rememberUpdatedState(onTap)

    val mapView = remember {
        ensureMapLibre(context)
        MapView(context).apply {
            onCreate(null)
            getMapAsync { m ->
                m.uiSettings.isLogoEnabled = false
                m.uiSettings.isCompassEnabled = true
                m.addOnMapLongClickListener { p -> longPress?.invoke(LatLng(p.latitude, p.longitude)); longPress != null }
                m.addOnMapClickListener { p -> tap?.invoke(LatLng(p.latitude, p.longitude)); tap != null }
                map = m
            }
        }
    }

    // Forward the screen's lifecycle to the MapView (it pauses rendering when hidden).
    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // (Re)load the style when the pack or theme changes.
    LaunchedEffect(map, pack.tiles.path, darkTheme) {
        val m = map ?: return@LaunchedEffect
        style = null
        val json = MapStyle.build("pmtiles://file://${pack.tiles.absolutePath}", darkTheme)
        m.setStyle(Style.Builder().fromJson(json)) { s -> addOverlayLayers(s, darkTheme); style = s }
    }

    LaunchedEffect(style, lines) { style?.let { updateLines(it, lines) } }
    LaunchedEffect(style, pins) { style?.let { updatePins(it, pins) } }
    LaunchedEffect(style, me) { style?.let { updateMe(it, me) } }
    LaunchedEffect(map, camera) { map?.let { moveCamera(it, camera) } }

    AndroidView(factory = { mapView }, modifier = modifier)
}

private fun ensureMapLibre(context: Context) {
    MapLibre.getInstance(context.applicationContext)
}

private const val LINES = "gati-lines"
private const val PINS = "gati-pins"
private const val ME = "gati-me"

/** Routes, pins and your position, coloured for the light or dark map. */
private fun addOverlayLayers(style: Style, dark: Boolean) {
    val ink = if (dark) "#0D1214" else "#FFFFFF"
    val text = if (dark) "#E8EEF0" else "#12181C"
    style.addSource(GeoJsonSource(LINES))
    style.addSource(GeoJsonSource(PINS))
    style.addSource(GeoJsonSource(ME))
    style.addLayer(
        LineLayer("$LINES-casing", LINES).withProperties(
            PropertyFactory.lineColor(ink),
            PropertyFactory.lineWidth(Expression.sum(Expression.get("width"), Expression.literal(3))),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            PropertyFactory.lineOpacity(0.9f),
        ),
    )
    style.addLayer(
        LineLayer(LINES, LINES).withProperties(
            PropertyFactory.lineColor(Expression.toColor(Expression.get("color"))),
            PropertyFactory.lineWidth(Expression.get("width")),
            PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )
    style.addLayer(
        CircleLayer(PINS, PINS).withProperties(
            PropertyFactory.circleColor(Expression.toColor(Expression.get("color"))),
            PropertyFactory.circleRadius(8f),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(2.5f),
        ),
    )
    style.addLayer(
        SymbolLayer("$PINS-label", PINS).withProperties(
            PropertyFactory.textField(Expression.get("label")),
            PropertyFactory.textFont(arrayOf("NotoSansMedium")),
            PropertyFactory.textSize(13f),
            PropertyFactory.textOffset(arrayOf(0f, 1.4f)),
            PropertyFactory.textColor(text),
            PropertyFactory.textHaloColor(ink),
            PropertyFactory.textHaloWidth(1.5f),
            PropertyFactory.textOptional(true),
        ),
    )
    style.addLayer(
        CircleLayer("$ME-halo", ME).withProperties(
            PropertyFactory.circleColor("#0F8B8D"),
            PropertyFactory.circleOpacity(0.25f),
            PropertyFactory.circleRadius(20f),
        ),
    )
    style.addLayer(
        CircleLayer(ME, ME).withProperties(
            PropertyFactory.circleColor("#0F8B8D"),
            PropertyFactory.circleRadius(8f),
            PropertyFactory.circleStrokeColor("#FFFFFF"),
            PropertyFactory.circleStrokeWidth(3f),
        ),
    )
}

private fun hex(color: Color) = String.format("#%06X", 0xFFFFFF and color.toArgb())

private fun updateLines(style: Style, lines: List<MapLine>) {
    val features = lines.filter { it.points.size >= 2 }.map { l ->
        Feature.fromGeometry(LineString.fromLngLats(l.points.map { Point.fromLngLat(it.lng, it.lat) })).apply {
            addStringProperty("color", hex(l.color))
            addNumberProperty("width", l.widthDp)
        }
    }
    style.getSourceAs<GeoJsonSource>(LINES)?.setGeoJson(FeatureCollection.fromFeatures(features))
}

private fun updatePins(style: Style, pins: List<MapPin>) {
    val features = pins.map { p ->
        Feature.fromGeometry(Point.fromLngLat(p.point.lng, p.point.lat)).apply {
            addStringProperty("color", hex(p.color))
            addStringProperty("label", p.label.orEmpty())
        }
    }
    style.getSourceAs<GeoJsonSource>(PINS)?.setGeoJson(FeatureCollection.fromFeatures(features))
}

private fun updateMe(style: Style, me: LatLng?) {
    val features = listOfNotNull(me?.let { Feature.fromGeometry(Point.fromLngLat(it.lng, it.lat)) })
    style.getSourceAs<GeoJsonSource>(ME)?.setGeoJson(FeatureCollection.fromFeatures(features))
}

private fun moveCamera(map: MapLibreMap, camera: MapCamera) {
    when (camera) {
        is MapCamera.Center -> map.easeCamera(CameraUpdateFactory.newLatLngZoom(MlLatLng(camera.point.lat, camera.point.lng), camera.zoom), 600)
        is MapCamera.Follow -> map.easeCamera(
            CameraUpdateFactory.newCameraPosition(
                CameraPosition.Builder()
                    .target(MlLatLng(camera.point.lat, camera.point.lng))
                    .zoom(camera.zoom).bearing(camera.bearing).tilt(45.0).build(),
            ),
            900,
        )
        is MapCamera.Fit -> {
            val pts = camera.points
            val spread = if (pts.size < 2) 0.0 else maxOf(pts.maxOf { it.lat } - pts.minOf { it.lat }, pts.maxOf { it.lng } - pts.minOf { it.lng })
            when {
                pts.isEmpty() -> Unit
                // One point, or points almost on top of each other (< ~50 m): a zero-size
                // box would zoom in impossibly far, so use street level instead.
                pts.size == 1 || spread < 0.0005 -> map.easeCamera(CameraUpdateFactory.newLatLngZoom(MlLatLng(pts[0].lat, pts[0].lng), 16.5), 600)
                else -> {
                    val bounds = LatLngBounds.Builder().includes(pts.map { MlLatLng(it.lat, it.lng) }).build()
                    map.easeCamera(CameraUpdateFactory.newLatLngBounds(bounds, camera.paddingPx), 600)
                }
            }
        }
    }
}
