package io.github.zhaoyuxiangyyds_lab.anydoor.ui

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class LatLngPoint(
    val lat: Double,
    val lng: Double,
    val crossing: Int = 0,
)

data class NamedPoint(
    val lat: Double,
    val lng: Double,
    val name: String = "",
    val addr: String = "",
    val time: Long = 0L,
)

enum class RouteMode(
    val id: String,
    val label: String,
    val defSpeed: Double,
    val minSpeed: Double,
    val maxSpeed: Double,
    val defaultStride: Double,
    val chips: List<Int>,
) {
    WALKING("walking", "步行", 5.0, 2.0, 8.0, 0.7, listOf(3, 5, 6)),
    RUNNING("running", "跑步", 10.0, 6.0, 20.0, 1.1, listOf(8, 10, 12, 15)),
    BICYCLING("bicycling", "骑行", 18.0, 8.0, 35.0, 0.0, listOf(12, 18, 25)),
    DRIVING("driving", "驾车", 45.0, 15.0, 120.0, 0.0, listOf(30, 45, 60, 80, 100));

    companion object {
        fun fromId(id: String?): RouteMode = entries.firstOrNull { it.id == id } ?: WALKING
    }
}

enum class RouteLoop(val id: String, val label: String) {
    NONE("none", "停在终点"),
    PINGPONG("pingpong", "原路返回"),
    LOOP("loop", "循环");

    companion object {
        fun fromId(id: String?): RouteLoop = entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class MapLayerType(val id: String, val label: String) {
    AMAP("amap", "高德 · 标准"),
    AMAP_SAT("amapSat", "高德 · 卫星"),
    OSM("osm", "OpenStreetMap");

    val usesGcj: Boolean get() = this == AMAP || this == AMAP_SAT

    companion object {
        fun fromId(id: String?): MapLayerType = entries.firstOrNull { it.id == id } ?: AMAP
    }
}

enum class CrsType(val id: String, val label: String) {
    WGS84("wgs84", "WGS84"),
    GCJ02("gcj02", "GCJ02"),
    BD09("bd09", "BD09");

    fun next(): CrsType = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromId(id: String?): CrsType = entries.firstOrNull { it.id == id } ?: WGS84
    }
}

enum class HomeTab { POINT, ROUTE }
enum class RouteTab(val id: String) { PLAN("plan"), MANUAL("manual") }
enum class MapEditorMode { NONE, TAP, DRAW }
enum class AppPage { HOME, ROUTE, FAVORITES, HISTORY, PRIVACY, SETTINGS, ENV, ABOUT }

data class SavedRoute(
    val name: String,
    val points: List<LatLngPoint>,
    val speed: Double,
    val loop: RouteLoop,
    val mode: RouteMode,
    val planned: Boolean,
    val start: NamedPoint? = null,
    val end: NamedPoint? = null,
    val vias: List<NamedPoint> = emptyList(),
)

data class PlannedAlternative(
    val label: String,
    val points: List<LatLngPoint>,
    val distance: Double,
    val duration: Double,
)

data class ServiceSnapshot(
    val running: Boolean = false,
    val routeActive: Boolean = false,
    val paused: Boolean = false,
    val joystick: Boolean = false,
    val curLat: Double? = null,
    val curLng: Double? = null,
    val speed: Double = 0.0,
    val bearing: Double = 0.0,
    val routeDone: Double = 0.0,
    val routeTotal: Double = 0.0,
    val steps: Double = 0.0,
    val burstLeft: Double = 0.0,
    val mockError: String = "",
)

data class ScreenPt(val x: Float, val y: Float)

object GeoConvert {
    private const val A = 6378245.0
    private const val EE = 0.00669342162296594323
    private const val X_PI = PI * 3000.0 / 180.0

    private fun outOfChina(lat: Double, lng: Double): Boolean =
        lng < 72.004 || lng > 137.8347 || lat < 0.8293 || lat > 55.8271

    private fun tLat(x: Double, y: Double): Double {
        var r = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y + 0.2 * sqrt(abs(x))
        r += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        r += (20.0 * sin(y * PI) + 40.0 * sin(y / 3.0 * PI)) * 2.0 / 3.0
        r += (160.0 * sin(y / 12.0 * PI) + 320.0 * sin(y * PI / 30.0)) * 2.0 / 3.0
        return r
    }

    private fun tLng(x: Double, y: Double): Double {
        var r = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y + 0.1 * sqrt(abs(x))
        r += (20.0 * sin(6.0 * x * PI) + 20.0 * sin(2.0 * x * PI)) * 2.0 / 3.0
        r += (20.0 * sin(x * PI) + 40.0 * sin(x / 3.0 * PI)) * 2.0 / 3.0
        r += (150.0 * sin(x / 12.0 * PI) + 300.0 * sin(x / 30.0 * PI)) * 2.0 / 3.0
        return r
    }

    fun wgs2gcj(lat: Double, lng: Double): Pair<Double, Double> {
        if (outOfChina(lat, lng)) return lat to lng
        var dLat = tLat(lng - 105.0, lat - 35.0)
        var dLng = tLng(lng - 105.0, lat - 35.0)
        val rLat = lat / 180.0 * PI
        var m = sin(rLat)
        m = 1.0 - EE * m * m
        val sm = sqrt(m)
        dLat = (dLat * 180.0) / ((A * (1.0 - EE)) / (m * sm) * PI)
        dLng = (dLng * 180.0) / (A / sm * cos(rLat) * PI)
        return (lat + dLat) to (lng + dLng)
    }

    fun gcj2wgs(lat: Double, lng: Double): Pair<Double, Double> {
        if (outOfChina(lat, lng)) return lat to lng
        val (glat, glng) = wgs2gcj(lat, lng)
        return (lat * 2.0 - glat) to (lng * 2.0 - glng)
    }

    fun wgs2bd(lat: Double, lng: Double): Pair<Double, Double> {
        val (glat, glng) = wgs2gcj(lat, lng)
        val z = sqrt(glng * glng + glat * glat) + 0.00002 * sin(glat * X_PI)
        val t = atan2(glat, glng) + 0.000003 * cos(glng * X_PI)
        return (z * sin(t) + 0.006) to (z * cos(t) + 0.0065)
    }

    fun bd2wgs(lat: Double, lng: Double): Pair<Double, Double> {
        val x = lng - 0.0065
        val y = lat - 0.006
        val z = sqrt(x * x + y * y) - 0.00002 * sin(y * X_PI)
        val t = atan2(y, x) - 0.000003 * cos(x * X_PI)
        return gcj2wgs(z * sin(t), z * cos(t))
    }

    fun toMap(lat: Double, lng: Double, layer: MapLayerType): Pair<Double, Double> =
        if (layer.usesGcj) wgs2gcj(lat, lng) else lat to lng

    fun fromMap(lat: Double, lng: Double, layer: MapLayerType): Pair<Double, Double> =
        if (layer.usesGcj) gcj2wgs(lat, lng) else lat to lng

    fun haversine(a: LatLngPoint, b: LatLngPoint): Double {
        val r = 6371008.8
        val p1 = Math.toRadians(a.lat)
        val p2 = Math.toRadians(b.lat)
        val dp = Math.toRadians(b.lat - a.lat)
        val dl = Math.toRadians(b.lng - a.lng)
        val h = sin(dp / 2.0) * sin(dp / 2.0) + cos(p1) * cos(p2) * sin(dl / 2.0) * sin(dl / 2.0)
        return 2.0 * r * atan2(sqrt(h), sqrt(1.0 - h))
    }

    fun totalDistance(pts: List<LatLngPoint>): Double {
        var sum = 0.0
        for (i in 1 until pts.size) sum += haversine(pts[i - 1], pts[i])
        return sum
    }

    fun formatDistance(meters: Double): String =
        if (meters >= 1000.0) String.format("%.2f km", meters / 1000.0) else "${meters.toInt()} m"

    fun formatDuration(sec: Double): String = when {
        !sec.isFinite() -> "--"
        sec < 60 -> "${sec.toInt()} 秒"
        sec < 3600 -> "${(sec / 60).toInt()} 分钟"
        else -> String.format("%.1f 小时", sec / 3600.0)
    }

    fun formatCoord(lat: Double, lng: Double, crs: CrsType): String {
        val (a, b) = when (crs) {
            CrsType.WGS84 -> lat to lng
            CrsType.GCJ02 -> wgs2gcj(lat, lng)
            CrsType.BD09 -> wgs2bd(lat, lng)
        }
        return String.format("%.6f, %.6f", a, b)
    }

    fun parseCoord(q: String, crs: CrsType): Triple<Double, Double, String>? {
        val m = Regex("""^\s*(-?\d{1,3}(?:\.\d+)?)\s*[,，\s]\s*(-?\d{1,3}(?:\.\d+)?)\s*$""").matchEntire(q)
            ?: return null
        val x = m.groupValues[1].toDoubleOrNull() ?: return null
        val y = m.groupValues[2].toDoubleOrNull() ?: return null
        var lat = if (abs(x) <= 90.0 && abs(y) <= 180.0) x else y
        var lng = if (abs(x) <= 90.0 && abs(y) <= 180.0) y else x
        if (abs(lat) > 90.0) {
            val t = lat; lat = lng; lng = t
        }
        return when (crs) {
            CrsType.WGS84 -> Triple(lat, lng, "WGS84")
            CrsType.GCJ02 -> {
                val (wLat, wLng) = gcj2wgs(lat, lng)
                Triple(wLat, wLng, "GCJ02→WGS84")
            }
            CrsType.BD09 -> {
                val (wLat, wLng) = bd2wgs(lat, lng)
                Triple(wLat, wLng, "BD09→WGS84")
            }
        }
    }

    fun smoothScreenPts(pts: List<ScreenPt>): List<ScreenPt> {
        if (pts.size < 3) return pts
        val out = ArrayList<ScreenPt>(pts.size)
        out.add(pts.first())
        for (i in 1 until pts.lastIndex) {
            out.add(
                ScreenPt(
                    pts[i - 1].x * 0.25f + pts[i].x * 0.5f + pts[i + 1].x * 0.25f,
                    pts[i - 1].y * 0.25f + pts[i].y * 0.5f + pts[i + 1].y * 0.25f,
                ),
            )
        }
        out.add(pts.last())
        return out
    }

    fun simplifyScreenPts(pts: List<ScreenPt>, eps: Float): List<ScreenPt> {
        if (pts.size <= 2) return pts
        var maxDist = 0f
        var idx = 0
        val a = pts.first()
        val b = pts.last()
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        for (i in 1 until pts.lastIndex) {
            val d = if (lenSq == 0f) {
                hypot((pts[i].x - a.x).toDouble(), (pts[i].y - a.y).toDouble()).toFloat()
            } else {
                val t = (((pts[i].x - a.x) * dx + (pts[i].y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
                hypot((pts[i].x - (a.x + t * dx)).toDouble(), (pts[i].y - (a.y + t * dy)).toDouble()).toFloat()
            }
            if (d > maxDist) {
                maxDist = d
                idx = i
            }
        }
        return if (maxDist > eps) {
            val left = simplifyScreenPts(pts.subList(0, idx + 1), eps)
            val right = simplifyScreenPts(pts.subList(idx, pts.size), eps)
            left.dropLast(1) + right
        } else {
            listOf(a, b)
        }
    }
}
