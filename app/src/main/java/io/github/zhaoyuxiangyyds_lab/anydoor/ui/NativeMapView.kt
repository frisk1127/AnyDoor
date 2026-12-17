package io.github.zhaoyuxiangyyds_lab.anydoor.ui

import io.github.zhaoyuxiangyyds_lab.anydoor.AnyDoorController

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.viewinterop.AndroidView
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File
import kotlin.math.hypot
import kotlin.math.ln

private fun amapTileSource(name: String, baseUrl: String): OnlineTileSourceBase {
    return object : OnlineTileSourceBase(
        name,
        3,
        18,
        256,
        ".png",
        arrayOf(
            baseUrl.replace("{s}", "1"),
            baseUrl.replace("{s}", "2"),
            baseUrl.replace("{s}", "3"),
            baseUrl.replace("{s}", "4"),
        ),
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            val z = MapTileIndex.getZoom(pMapTileIndex)
            val x = MapTileIndex.getX(pMapTileIndex)
            val y = MapTileIndex.getY(pMapTileIndex)
            return "${getBaseUrl()}x=$x&y=$y&z=$z"
        }
    }
}

private val AMAP_STD = amapTileSource(
    "AmapStd",
    "https://webrd0{s}.is.autonavi.com/appmaptile?lang=zh_cn&size=1&scale=1&style=8&",
)
private val AMAP_SAT_BASE = amapTileSource(
    "AmapSatBase",
    "https://webst0{s}.is.autonavi.com/appmaptile?style=6&",
)
private val AMAP_SAT_LABEL = amapTileSource(
    "AmapSatLabel",
    "https://webst0{s}.is.autonavi.com/appmaptile?style=8&",
)

private fun circleBadgeDrawable(
    ctx: Context,
    text: String?,
    fillColor: Int,
    strokeColor: Int,
    textColor: Int,
    sizeDp: Float,
): BitmapDrawable {
    val d = ctx.resources.displayMetrics.density
    val px = (sizeDp * d).toInt().coerceAtLeast(16)
    val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    val r = px / 2f - 2f * d
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor; style = Paint.Style.FILL }
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = 2f * d
    }
    canvas.drawCircle(px / 2f, px / 2f, r, fill)
    canvas.drawCircle(px / 2f, px / 2f, r, stroke)
    if (!text.isNullOrEmpty()) {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = (sizeDp * 0.44f) * d
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }
        val fm = tp.fontMetrics
        val y = px / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(text, px / 2f, y, tp)
    }
    return BitmapDrawable(ctx.resources, bmp)
}

@Composable
fun NativeMapView(
    controller: AnyDoorController,
    onMapTap: (Double, Double) -> Unit,
    onDeleteWaypoint: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ctx = LocalContext.current
    val density = LocalDensity.current.density
    val latestOnMapTap by rememberUpdatedState(onMapTap)
    val latestOnDeleteWaypoint by rememberUpdatedState(onDeleteWaypoint)

    remember {
        val cfg = Configuration.getInstance()
        cfg.userAgentValue = ctx.packageName
        val base = File(ctx.cacheDir, "osmdroid").apply { mkdirs() }
        cfg.osmdroidBasePath = base
        cfg.osmdroidTileCache = File(base, "tiles").apply { mkdirs() }
        true
    }

    val mapView = remember {
        MapView(ctx).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            maxZoomLevel = 21.0
            isTilesScaledToDpi = true
            controller.target?.let {
                val (mlat, mlng) = GeoConvert.toMap(it.lat, it.lng, controller.mapLayer)
                this.controller.setZoom(16.0)
                this.controller.setCenter(GeoPoint(mlat, mlng))
            } ?: run {
                this.controller.setZoom(12.0)
                this.controller.setCenter(GeoPoint(39.9087, 116.3975))
            }
        }
    }

    val satLabelOverlay = remember {
        TilesOverlay(MapTileProviderBasic(ctx, AMAP_SAT_LABEL), ctx).apply {
            loadingBackgroundColor = AndroidColor.TRANSPARENT
            loadingLineColor = AndroidColor.TRANSPARENT
        }
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // Apply layer changes
    LaunchedEffect(controller.mapLayer) {
        when (controller.mapLayer) {
            MapLayerType.AMAP -> {
                mapView.setTileSource(AMAP_STD)
                mapView.overlays.remove(satLabelOverlay)
            }
            MapLayerType.AMAP_SAT -> {
                mapView.setTileSource(AMAP_SAT_BASE)
                if (!mapView.overlays.contains(satLabelOverlay)) {
                    mapView.overlays.add(0, satLabelOverlay)
                }
            }
            MapLayerType.OSM -> {
                mapView.setTileSource(TileSourceFactory.MAPNIK)
                mapView.overlays.remove(satLabelOverlay)
            }
        }
        mapView.invalidate()
    }

    // Apply camera commands
    LaunchedEffect(controller.cameraSeq) {
        val targetCmd = controller.cameraTarget
        val boundsCmd = controller.cameraBounds
        if (targetCmd != null) {
            val (pt, zoom) = targetCmd
            val (mlat, mlng) = GeoConvert.toMap(pt.lat, pt.lng, controller.mapLayer)
            mapView.controller.setZoom(zoom)
            mapView.controller.animateTo(GeoPoint(mlat, mlng))
        } else if (boundsCmd != null && boundsCmd.size >= 2) {
            val mapped = boundsCmd.map {
                val (mlat, mlng) = GeoConvert.toMap(it.lat, it.lng, controller.mapLayer)
                GeoPoint(mlat, mlng)
            }
            val box = BoundingBox.fromGeoPointsSafe(mapped)
            mapView.post {
                try {
                    mapView.zoomToBoundingBox(box, true, (64 * density).toInt())
                } catch (_: Throwable) {}
            }
        }
    }

    // Rebuild map overlays when state changes
    val routePts = controller.activeRoutePts
    val targetPt = controller.target
    val curLat = controller.service.curLat
    val curLng = controller.service.curLng
    val isRunning = controller.isRunning
    val realPt = controller.realPos
    val editorMode = controller.mapEditorMode
    val homeTab = controller.homeTab
    val layer = controller.mapLayer

    LaunchedEffect(routePts, targetPt, curLat, curLng, isRunning, realPt, editorMode, homeTab, layer) {
        val keepSat = mapView.overlays.contains(satLabelOverlay)
        mapView.overlays.clear()
        if (keepSat) mapView.overlays.add(satLabelOverlay)

        // Tap listener
        mapView.overlays.add(
            MapEventsOverlay(object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                    val (wLat, wLng) = GeoConvert.fromMap(p.latitude, p.longitude, controller.mapLayer)
                    latestOnMapTap(wLat, wLng)
                    return true
                }
                override fun longPressHelper(p: GeoPoint): Boolean = false
            }),
        )

        // Route polyline & markers
        if (routePts.isNotEmpty() && (homeTab == HomeTab.ROUTE || editorMode != MapEditorMode.NONE || controller.isRouteRunning)) {
            val geoPts = routePts.map {
                val (mlat, mlng) = GeoConvert.toMap(it.lat, it.lng, layer)
                GeoPoint(mlat, mlng)
            }
            if (geoPts.size >= 2) {
                val poly = Polyline(mapView).apply {
                    setPoints(geoPts)
                    outlinePaint.color = AndroidColor.parseColor("#3B82F6")
                    outlinePaint.strokeWidth = 4.5f * density
                    outlinePaint.strokeCap = Paint.Cap.ROUND
                    outlinePaint.strokeJoin = Paint.Join.ROUND
                }
                mapView.overlays.add(poly)
            }
            if (editorMode == MapEditorMode.TAP) {
                geoPts.forEachIndexed { idx, gp ->
                    val m = Marker(mapView).apply {
                        position = gp
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = circleBadgeDrawable(
                            ctx,
                            (idx + 1).toString(),
                            AndroidColor.WHITE,
                            AndroidColor.parseColor("#FF4D8D"),
                            AndroidColor.parseColor("#FF4D8D"),
                            24f,
                        )
                        isDraggable = true
                        setOnMarkerClickListener { _, _ ->
                            latestOnDeleteWaypoint(idx)
                            true
                        }
                        setOnMarkerDragListener(object : Marker.OnMarkerDragListener {
                            override fun onMarkerDrag(marker: Marker) {}
                            override fun onMarkerDragStart(marker: Marker) {}
                            override fun onMarkerDragEnd(marker: Marker) {
                                val pos = marker.position
                                val (wLat, wLng) = GeoConvert.fromMap(pos.latitude, pos.longitude, layer)
                                controller.updateManualPoint(idx, wLat, wLng)
                            }
                        })
                    }
                    mapView.overlays.add(m)
                }
            } else if (geoPts.isNotEmpty()) {
                val startMarker = Marker(mapView).apply {
                    position = geoPts.first()
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                    icon = circleBadgeDrawable(ctx, "起", AndroidColor.parseColor("#16A34A"), AndroidColor.WHITE, AndroidColor.WHITE, 24f)
                    setInfoWindow(null)
                }
                mapView.overlays.add(startMarker)
                if (geoPts.size >= 2 && GeoConvert.haversine(routePts.first(), routePts.last()) > 5.0) {
                    val endMarker = Marker(mapView).apply {
                        position = geoPts.last()
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        icon = circleBadgeDrawable(ctx, "终", AndroidColor.parseColor("#EF4444"), AndroidColor.WHITE, AndroidColor.WHITE, 24f)
                        setInfoWindow(null)
                    }
                    mapView.overlays.add(endMarker)
                }
            }
        }

        // Target pin (hidden in route mode / map editor to keep map clean)
        if (targetPt != null && homeTab == HomeTab.POINT && editorMode == MapEditorMode.NONE) {
            val (mlat, mlng) = GeoConvert.toMap(targetPt.lat, targetPt.lng, layer)
            val pin = Marker(mapView).apply {
                position = GeoPoint(mlat, mlng)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = circleBadgeDrawable(ctx, "●", AndroidColor.parseColor("#FF4D8D"), AndroidColor.WHITE, AndroidColor.WHITE, 28f)
                setInfoWindow(null)
            }
            mapView.overlays.add(pin)
        }

        // Real GPS dot
        if (realPt != null) {
            val (mlat, mlng) = GeoConvert.toMap(realPt.lat, realPt.lng, layer)
            val rm = Marker(mapView).apply {
                position = GeoPoint(mlat, mlng)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = circleBadgeDrawable(ctx, null, AndroidColor.parseColor("#10B981"), AndroidColor.WHITE, AndroidColor.WHITE, 16f)
                setInfoWindow(null)
            }
            mapView.overlays.add(rm)
        }

        // Active simulated moving dot
        if (isRunning && curLat != null && curLng != null) {
            val (mlat, mlng) = GeoConvert.toMap(curLat, curLng, layer)
            val cm = Marker(mapView).apply {
                position = GeoPoint(mlat, mlng)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                icon = circleBadgeDrawable(ctx, null, AndroidColor.parseColor("#2563EB"), AndroidColor.WHITE, AndroidColor.WHITE, 18f)
                setInfoWindow(null)
            }
            mapView.overlays.add(cm)
        }

        mapView.invalidate()
    }

    var strokePts by remember { mutableStateOf<List<ScreenPt>>(emptyList()) }

    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
        )

        // Freehand draw + two-finger zoom/pan overlay
        if (editorMode == MapEditorMode.DRAW) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(layer, density) {
                        awaitPointerEventScope {
                            var drawing = false
                            var wasPinch = false
                            var pinchStartDist = 0f
                            var pinchStartZoom = 16.0
                            var lastMid: Offset? = null
                            val currentStroke = ArrayList<ScreenPt>()

                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                event.changes.forEach { it.consume() }

                                if (pressed.size >= 2) {
                                    if (drawing) {
                                        drawing = false
                                        currentStroke.clear()
                                        strokePts = emptyList()
                                    }
                                    val p1 = pressed[0].position
                                    val p2 = pressed[1].position
                                    val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
                                    val dist = hypot((p2.x - p1.x).toDouble(), (p2.y - p1.y).toDouble()).toFloat().coerceAtLeast(10f)
                                    if (!wasPinch || lastMid == null) {
                                        wasPinch = true
                                        pinchStartDist = dist
                                        pinchStartZoom = mapView.zoomLevelDouble
                                        lastMid = mid
                                    } else {
                                        val prevMid = lastMid!!
                                        val dx = (prevMid.x - mid.x).toInt()
                                        val dy = (prevMid.y - mid.y).toInt()
                                        if (dx != 0 || dy != 0) mapView.scrollBy(dx, dy)
                                        val zoomDelta = ln((dist / pinchStartDist).toDouble()) / ln(2.0)
                                        val targetZoom = (pinchStartZoom + zoomDelta).coerceIn(mapView.minZoomLevel, mapView.maxZoomLevel)
                                        mapView.controller.setZoom(targetZoom)
                                        lastMid = mid
                                    }
                                } else if (pressed.size == 1) {
                                    lastMid = null
                                    if (!wasPinch) {
                                        val pos = pressed[0].position
                                        if (!drawing) {
                                            drawing = true
                                            currentStroke.clear()
                                            currentStroke.add(ScreenPt(pos.x, pos.y))
                                            strokePts = currentStroke.toList()
                                        } else {
                                            val last = currentStroke.last()
                                            if (hypot((pos.x - last.x).toDouble(), (pos.y - last.y).toDouble()) >= 3.0 * density) {
                                                currentStroke.add(ScreenPt(pos.x, pos.y))
                                                strokePts = currentStroke.toList()
                                            }
                                        }
                                    }
                                } else {
                                    // All fingers lifted
                                    if (drawing && !wasPinch && currentStroke.isNotEmpty()) {
                                        val simplified = if (currentStroke.size == 1) {
                                            currentStroke.toList()
                                        } else {
                                            GeoConvert.simplifyScreenPts(
                                                GeoConvert.smoothScreenPts(currentStroke),
                                                3.2f * density,
                                            )
                                        }
                                        val proj = mapView.projection
                                        val out = ArrayList<LatLngPoint>()
                                        var lastKept: ScreenPt? = null
                                        simplified.forEachIndexed { idx, sp ->
                                            val edge = idx == 0 || idx == simplified.lastIndex
                                            if (!edge && lastKept != null &&
                                                hypot((sp.x - lastKept!!.x).toDouble(), (sp.y - lastKept!!.y).toDouble()) < 8.0 * density
                                            ) {
                                                return@forEachIndexed
                                            }
                                            val gp = proj.fromPixels(sp.x.toInt(), sp.y.toInt())
                                            val (wLat, wLng) = GeoConvert.fromMap(gp.latitude, gp.longitude, layer)
                                            out.add(LatLngPoint(wLat, wLng))
                                            lastKept = sp
                                        }
                                        controller.addManualPointsBatch(out)
                                    }
                                    drawing = false
                                    wasPinch = false
                                    lastMid = null
                                    currentStroke.clear()
                                    strokePts = emptyList()
                                }
                            }
                        }
                    },
            ) {
                if (strokePts.size >= 2) {
                    val path = Path().apply {
                        moveTo(strokePts.first().x, strokePts.first().y)
                        for (i in 1 until strokePts.size) lineTo(strokePts[i].x, strokePts[i].y)
                    }
                    drawPath(
                        path = path,
                        color = BrandPink,
                        style = Stroke(width = 4.5f * density, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
    }
}
