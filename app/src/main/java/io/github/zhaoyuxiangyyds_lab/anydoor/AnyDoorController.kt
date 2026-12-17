package io.github.zhaoyuxiangyyds_lab.anydoor

import io.github.zhaoyuxiangyyds_lab.anydoor.ui.*

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.zhaoyuxiangyyds_lab.anydoor.BuildInfo
import io.github.zhaoyuxiangyyds_lab.anydoor.Config
import io.github.zhaoyuxiangyyds_lab.anydoor.ConfigSnapshot
import io.github.zhaoyuxiangyyds_lab.anydoor.Geocoder
import io.github.zhaoyuxiangyyds_lab.anydoor.Keys
import io.github.zhaoyuxiangyyds_lab.anydoor.ModuleStatus
import io.github.zhaoyuxiangyyds_lab.anydoor.RealLocationRequest
import io.github.zhaoyuxiangyyds_lab.anydoor.RootShell
import io.github.zhaoyuxiangyyds_lab.anydoor.SpoofService
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

class AnyDoorController(private val ctx: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val pool = Executors.newFixedThreadPool(3)
    private val realLocation = RealLocationRequest(
        ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager,
        mainHandler,
    )
    @Volatile private var destroyed = false
    private var reverseSeq = 0
    private var searchSeq = 0
    private val undoStack = ArrayDeque<Int>()

    // navigation & UI state
    var page by mutableStateOf(AppPage.HOME)
    var homeTab by mutableStateOf(HomeTab.POINT)
    var mapEditorMode by mutableStateOf(MapEditorMode.NONE)
    var mapPickLabel by mutableStateOf<String?>(null)
    private var mapPickCallback: ((Double, Double) -> Unit)? = null

    // map & target
    var mapLayer by mutableStateOf(MapLayerType.AMAP)
    var crs by mutableStateOf(CrsType.WGS84)
    var searchSrc by mutableStateOf("auto")
    var themeMode by mutableStateOf("auto")
    var target by mutableStateOf<LatLngPoint?>(null)
    var targetName by mutableStateOf("未选择位置")
    var targetAddr by mutableStateOf("")
    var realPos by mutableStateOf<LatLngPoint?>(null)
    var locatingReal by mutableStateOf(false)
    var dpadVisible by mutableStateOf(false)
    var dpadStep by mutableIntStateOf(5)

    // map camera command (increment token to move camera)
    var cameraTarget by mutableStateOf<Pair<LatLngPoint, Double>?>(null)
    var cameraBounds by mutableStateOf<List<LatLngPoint>?>(null)
    var cameraSeq by mutableIntStateOf(0)

    // search
    var searchQuery by mutableStateOf("")
    var searchLoading by mutableStateOf(false)
    var searchResults by mutableStateOf<List<NamedPoint>>(emptyList())
    var searchError by mutableStateOf<String?>(null)
    var searchOpen by mutableStateOf(false)

    // route state (persisted)
    var routeTab by mutableStateOf(RouteTab.MANUAL)
    var routeMode by mutableStateOf(RouteMode.WALKING)
    var routeSpeed by mutableDoubleStateOf(5.0)
    var routeVar by mutableIntStateOf(20)
    var routePause by mutableStateOf(false)
    var routeLoop by mutableStateOf(RouteLoop.NONE)
    var routeName by mutableStateOf("")
    var manualPts by mutableStateOf<List<LatLngPoint>>(emptyList())

    // road planning state
    var planStart by mutableStateOf<NamedPoint?>(null)
    var planEnd by mutableStateOf<NamedPoint?>(null)
    var planVias by mutableStateOf<List<NamedPoint>>(emptyList())
    var planAlts by mutableStateOf<List<PlannedAlternative>>(emptyList())
    var planSel by mutableIntStateOf(0)
    var planPts by mutableStateOf<List<LatLngPoint>>(emptyList())
    var planMode by mutableStateOf<RouteMode?>(null)
    var planSummary by mutableStateOf("起点默认为当前模拟位置，选一个终点后即可规划。")
    var planning by mutableStateOf(false)

    // saved collections
    var favorites by mutableStateOf<List<NamedPoint>>(emptyList())
    var history by mutableStateOf<List<NamedPoint>>(emptyList())
    var savedRoutes by mutableStateOf<List<SavedRoute>>(emptyList())

    // service & config snapshot
    var service by mutableStateOf(ServiceSnapshot())
    var started by mutableStateOf(false)
    var configMap by mutableStateOf<Map<String, Any?>>(emptyMap())
    var identityMap by mutableStateOf<Map<String, String>>(emptyMap())

    // env diagnostics
    var envJson by mutableStateOf<JSONObject?>(null)
    var envChecking by mutableStateOf(false)
    var frameworkLog by mutableStateOf("")

    val activeRoutePts: List<LatLngPoint>
        get() = if (routeTab == RouteTab.PLAN) planPts else manualPts

    val isRunning: Boolean
        get() = started && service.running

    val isRouteRunning: Boolean
        get() = isRunning && service.routeActive

    private val poller = object : Runnable {
        override fun run() {
            if (destroyed) return
            refreshStatus()
            mainHandler.postDelayed(this, 1000L)
        }
    }

    fun init() {
        val app = Config.app(ctx)
        mapLayer = MapLayerType.fromId(app.getString(Keys.MAP_LAYER, "amap"))
        crs = CrsType.fromId(app.getString(Keys.INPUT_CRS, "wgs84"))
        searchSrc = app.getString(Keys.SEARCH_SRC, "auto") ?: "auto"
        themeMode = app.getString(Keys.THEME, "auto") ?: "auto"
        loadLists()
        loadRoutePrefs()
        reloadConfig()
        val cfg = Config.config(ctx)
        val lat = cfg.getString(Keys.LAT, null)?.toDoubleOrNull()
        val lng = cfg.getString(Keys.LNG, null)?.toDoubleOrNull()
        if (lat != null && lng != null) {
            target = LatLngPoint(lat, lng)
            targetName = history.firstOrNull()?.name?.ifBlank { "上次位置" } ?: "上次位置"
            moveCamera(LatLngPoint(lat, lng), 16.0)
        }
        if (activeRoutePts.size >= 2) {
            fitCamera(activeRoutePts)
        }
        refreshStatus()
        mainHandler.post(poller)
    }

    fun destroy() {
        destroyed = true
        mainHandler.removeCallbacks(poller)
        realLocation.close()
        pool.shutdownNow()
    }

    fun onResume() {
        loadLists()
        reloadConfig()
        refreshStatus()
    }

    // ------------------------------------------------------------------ camera & helpers

    fun moveCamera(pt: LatLngPoint, zoom: Double = 16.5) {
        cameraBounds = null
        cameraTarget = pt to zoom
        cameraSeq++
    }

    fun fitCamera(pts: List<LatLngPoint>) {
        if (pts.size < 2) {
            pts.firstOrNull()?.let { moveCamera(it, 17.0) }
            return
        }
        cameraTarget = null
        cameraBounds = pts
        cameraSeq++
    }

    fun toast(msg: String) {
        mainHandler.post { Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show() }
    }

    fun vibrate(ms: Long = 10L) {
        try {
            val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= 26) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (_: Throwable) {}
    }

    fun copyText(text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("AnyDoor", text))
        toast("已复制")
    }

    fun pasteText(): String {
        return try {
            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty()
        } catch (_: Throwable) {
            ""
        }
    }

    // ------------------------------------------------------------------ config & prefs

    fun reloadConfig() {
        val c = Config.config(ctx)
        val json = Config.toJson(c)
        val map = LinkedHashMap<String, Any?>()
        val it = json.keys()
        while (it.hasNext()) {
            val k = it.next()
            map[k] = json.opt(k)
        }
        configMap = map
        started = c.getBoolean(Keys.STARTED, false)
    }

    fun updateConfig(vararg pairs: Pair<String, Any>) {
        val obj = JSONObject()
        pairs.forEach { (k, v) -> obj.put(k, v) }
        Config.applyJson(ctx, obj)
        reloadConfig()
    }

    fun getAppString(key: String, def: String = ""): String = Config.app(ctx).getString(key, def) ?: def

    fun setAppString(key: String, value: String?) {
        val e = Config.app(ctx).edit()
        if (value == null) e.remove(key) else e.putString(key, value)
        e.apply()
        when (key) {
            Keys.MAP_LAYER -> mapLayer = MapLayerType.fromId(value)
            Keys.INPUT_CRS -> crs = CrsType.fromId(value)
            Keys.SEARCH_SRC -> searchSrc = value ?: "auto"
            Keys.THEME -> themeMode = value ?: "auto"
        }
    }

    fun refreshStatus() {
        val c = Config.config(ctx)
        started = c.getBoolean(Keys.STARTED, false)
        val s = SpoofService.instance
        if (s != null) {
            val st = s.status()
            service = ServiceSnapshot(
                running = st.optBoolean("running", false),
                routeActive = st.optBoolean("routeActive", false),
                paused = st.optBoolean("paused", false),
                joystick = st.optBoolean("joystick", false),
                curLat = if (st.has("curLat")) st.optDouble("curLat") else null,
                curLng = if (st.has("curLng")) st.optDouble("curLng") else null,
                speed = st.optDouble("speed", 0.0),
                bearing = st.optDouble("bearing", 0.0),
                routeDone = st.optDouble("routeDone", 0.0),
                routeTotal = st.optDouble("routeTotal", 0.0),
                steps = st.optDouble("steps", c.getString(Keys.STEPS, "0")?.toDoubleOrNull() ?: 0.0),
                burstLeft = st.optDouble("burstLeft", 0.0),
                mockError = st.optString("mockError", ""),
            )
        } else {
            service = ServiceSnapshot(
                running = false,
                steps = c.getString(Keys.STEPS, "0")?.toDoubleOrNull() ?: 0.0,
                mockError = Config.app(ctx).getString(Keys.MOCK_ERROR, "") ?: "",
            )
        }
    }

    private fun loadLists() {
        val app = Config.app(ctx)
        favorites = parseNamedPoints(app.getString(Keys.FAVORITES, null))
        history = parseNamedPoints(app.getString(Keys.HISTORY, null))
        savedRoutes = parseSavedRoutes(app.getString(Keys.ROUTES, null))
    }

    private fun loadRoutePrefs() {
        val raw = Config.app(ctx).getString("route_prefs", null) ?: return
        try {
            val o = JSONObject(raw)
            routeTab = if (o.optString("tab") == "plan") RouteTab.PLAN else RouteTab.MANUAL
            routeMode = RouteMode.fromId(o.optString("mode"))
            val spd = o.optDouble("speed", routeMode.defSpeed)
            if (spd.isFinite() && spd >= 0.5) routeSpeed = (min(300.0, spd) * 10.0).roundToInt() / 10.0
            routeVar = o.optInt("var", 20).coerceIn(0, 60)
            routePause = o.optBoolean("pause", false)
            routeLoop = RouteLoop.fromId(o.optString("loop"))
            routeName = o.optString("name", "")
            homeTab = if (o.optString("homeTab") == "route") HomeTab.ROUTE
            else if (o.has("homeUsePoint") && !o.optBoolean("homeUsePoint", false)) HomeTab.ROUTE
            else HomeTab.POINT
            val arr = o.optJSONArray("manualPts")
            if (arr != null) {
                val list = ArrayList<LatLngPoint>(arr.length())
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    val lat = p.optDouble("lat", Double.NaN)
                    val lng = p.optDouble("lng", Double.NaN)
                    if (lat.isFinite() && lng.isFinite()) list.add(LatLngPoint(lat, lng))
                }
                manualPts = list
            }
            if (manualPts.size >= 2 && !o.has("homeTab") && !o.optBoolean("homeUsePoint", false)) {
                homeTab = HomeTab.ROUTE
            }
        } catch (_: Exception) {}
    }

    fun saveRoutePrefs() {
        try {
            val ptsArr = JSONArray()
            manualPts.forEach { ptsArr.put(JSONObject().put("lat", it.lat).put("lng", it.lng)) }
            val o = JSONObject()
                .put("tab", routeTab.id)
                .put("mode", routeMode.id)
                .put("speed", routeSpeed)
                .put("var", routeVar)
                .put("pause", routePause)
                .put("loop", routeLoop.id)
                .put("name", routeName)
                .put("homeTab", if (homeTab == HomeTab.ROUTE) "route" else "point")
                .put("homeUsePoint", homeTab == HomeTab.POINT)
                .put("manualPts", ptsArr)
            Config.app(ctx).edit().putString("route_prefs", o.toString()).apply()
        } catch (_: Exception) {}
    }

    // ------------------------------------------------------------------ target & spoof control

    fun pickTarget(lat: Double, lng: Double, name: String? = null, addr: String = "", reverse: Boolean = false, fly: Boolean = true) {
        if (!lat.isFinite() || !lng.isFinite() || abs(lat) > 90.0 || abs(lng) > 180.0) return
        target = LatLngPoint(lat, lng)
        targetName = name ?: "地图选点"
        targetAddr = addr
        if (fly) moveCamera(LatLngPoint(lat, lng), 16.5)
        Config.commit(Config.config(ctx).edit().putString(Keys.LAT, lat.toString()).putString(Keys.LNG, lng.toString()))
        SpoofService.instance?.let { s ->
            if (SpoofService.isRunning()) {
                s.setBase(lat, lng)
                s.refreshNotification()
            }
        }
        if (reverse) {
            val my = ++reverseSeq
            targetAddr = "正在解析地址…"
            pool.submit {
                val app = Config.app(ctx)
                val r = Geocoder.reverse(
                    lat, lng,
                    app.getString(Keys.SEARCH_SRC, "auto") ?: "auto",
                    app.getString(Keys.AMAP_KEY, "") ?: "",
                    app.getString(Keys.NOMINATIM, "") ?: "",
                )
                mainHandler.post {
                    if (my != reverseSeq || destroyed) return@post
                    if (r.optBoolean("ok")) {
                        val address = r.optString("address", "")
                        targetAddr = address
                        if (name == null && address.isNotBlank()) {
                            targetName = address.split(',', '，').firstOrNull()?.trim().orEmpty().ifBlank { "地图选点" }
                        }
                    } else {
                        targetAddr = ""
                    }
                }
            }
        }
    }

    fun nudge(bearingDeg: Double) {
        val cur = target ?: run { toast("请先选择位置"); return }
        val rad = Math.toRadians(bearingDeg)
        val dLat = cos(rad) * dpadStep / 111320.0
        val dLng = sin(rad) * dpadStep / (111320.0 * cos(Math.toRadians(cur.lat)))
        pickTarget(cur.lat + dLat, cur.lng + dLng, name = targetName, addr = targetAddr, reverse = false, fly = false)
        vibrate(8)
    }

    fun togglePointSpoof() {
        if (!isRunning && target == null) {
            toast("请先在地图上选择一个位置")
            return
        }
        val next = !isRunning
        setServiceStarted(next)
        if (next) {
            target?.let { addHistory(NamedPoint(it.lat, it.lng, targetName, targetAddr)) }
            toast("模拟已开始")
        } else {
            toast("模拟已停止")
        }
        vibrate(if (next) 18 else 10)
    }

    fun setServiceStarted(on: Boolean) {
        val intent = Intent(ctx, SpoofService::class.java).setAction(if (on) SpoofService.ACTION_START else SpoofService.ACTION_STOP)
        if (on) {
            realLocation.cancel()
            if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(intent) else ctx.startService(intent)
            started = true
        } else {
            SpoofService.instance?.stopRoute()
            Config.commit(Config.config(ctx).edit().putBoolean(Keys.STARTED, false))
            ctx.startService(intent)
            started = false
        }
        mainHandler.postDelayed({ refreshStatus() }, 350L)
    }

    fun toggleJoystick() {
        val intent = Intent(ctx, SpoofService::class.java).setAction(SpoofService.ACTION_JOY)
        if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(intent) else ctx.startService(intent)
        vibrate(12)
        mainHandler.postDelayed({ refreshStatus() }, 300L)
    }

    // ------------------------------------------------------------------ route operations

    fun selectRouteMode(m: RouteMode, keepSpeed: Boolean = false) {
        routeMode = m
        if (!keepSpeed) {
            routeSpeed = m.defSpeed
            if (m.defaultStride > 0) updateConfig(Keys.STRIDE to m.defaultStride.toString())
        }
        if (planMode != null && planMode != m) {
            planMode = null
            planAlts = emptyList()
            planSummary = "交通方式已变，请重新规划。"
        }
        saveRoutePrefs()
    }

    fun updateRouteSpeed(v: Double) {
        if (!v.isFinite() || v < 0.5) return
        routeSpeed = (min(300.0, v) * 10.0).roundToInt() / 10.0
        saveRoutePrefs()
    }

    fun updateRouteVar(v: Int) {
        routeVar = v.coerceIn(0, 60)
        saveRoutePrefs()
    }

    fun updateRoutePause(on: Boolean) {
        routePause = on
        saveRoutePrefs()
    }

    fun updateRouteLoop(loop: RouteLoop) {
        routeLoop = loop
        saveRoutePrefs()
    }

    fun updateRouteTab(tab: RouteTab) {
        routeTab = tab
        saveRoutePrefs()
    }

    fun updateHomeTab(tab: HomeTab) {
        homeTab = tab
        saveRoutePrefs()
    }

    fun enterMapEditor(mode: MapEditorMode) {
        routeTab = RouteTab.MANUAL
        homeTab = HomeTab.ROUTE
        saveRoutePrefs()
        page = AppPage.HOME
        dpadVisible = false
        mapEditorMode = mode
        if (manualPts.size >= 2) fitCamera(manualPts)
        else manualPts.firstOrNull()?.let { moveCamera(it, 17.0) }
    }

    fun exitMapEditor(backToRoutePage: Boolean = false) {
        mapEditorMode = MapEditorMode.NONE
        if (backToRoutePage) page = AppPage.ROUTE
    }

    fun addManualPoint(lat: Double, lng: Double) {
        manualPts = manualPts + LatLngPoint(lat, lng)
        undoStack.addLast(1)
        saveRoutePrefs()
        vibrate(8)
    }

    fun addManualPointsBatch(pts: List<LatLngPoint>) {
        if (pts.isEmpty()) return
        val out = manualPts.toMutableList()
        var added = 0
        for (pt in pts) {
            val prev = out.lastOrNull()
            if (prev == null || GeoConvert.haversine(prev, pt) >= 1.5) {
                out.add(pt)
                added++
            }
        }
        if (added > 0) {
            manualPts = out
            undoStack.addLast(added)
            saveRoutePrefs()
            toast("已解析 $added 个路径点")
            vibrate(12)
        }
    }

    fun updateManualPoint(index: Int, lat: Double, lng: Double) {
        if (index !in manualPts.indices) return
        manualPts = manualPts.toMutableList().also { it[index] = LatLngPoint(lat, lng) }
        saveRoutePrefs()
    }

    fun removeManualPoint(index: Int) {
        if (index !in manualPts.indices) return
        manualPts = manualPts.toMutableList().also { it.removeAt(index) }
        undoStack.clear()
        saveRoutePrefs()
    }

    fun undoManualPoints() {
        if (manualPts.isEmpty()) return
        val count = if (undoStack.isNotEmpty()) min(undoStack.removeLast(), manualPts.size) else 1
        manualPts = manualPts.dropLast(count)
        saveRoutePrefs()
        vibrate(8)
    }

    fun closeManualLoop() {
        if (manualPts.size < 3) {
            toast("至少需要 3 个点才能闭合")
            return
        }
        if (GeoConvert.haversine(manualPts.first(), manualPts.last()) < 3.0) {
            toast("路线已首尾闭合")
            return
        }
        addManualPoint(manualPts.first().lat, manualPts.first().lng)
        toast("已首尾闭合")
    }

    fun clearManualPoints() {
        manualPts = emptyList()
        undoStack.clear()
        saveRoutePrefs()
    }

    fun startMapPick(label: String, onPick: (Double, Double) -> Unit) {
        mapPickLabel = label
        mapPickCallback = onPick
        page = AppPage.HOME
        toast("请点击地图选择$label")
    }

    fun consumeMapPick(lat: Double, lng: Double): Boolean {
        val cb = mapPickCallback ?: return false
        mapPickCallback = null
        mapPickLabel = null
        vibrate(10)
        cb(lat, lng)
        return true
    }

    fun planRoadRoute() {
        val st = planStart ?: target?.let { NamedPoint(it.lat, it.lng, targetName) }
        if (st == null) { toast("请先设置起点"); return }
        val en = planEnd ?: run { toast("请先选择终点"); return }
        val key = getAppString(Keys.AMAP_KEY).trim()
        if (key.isEmpty()) { toast("路径规划需要先在设置里填写高德 Web 服务 Key"); return }
        planning = true
        planSummary = "正在规划…"
        val allPts = JSONArray().apply {
            put(JSONObject().put("lat", st.lat).put("lng", st.lng))
            planVias.forEach { put(JSONObject().put("lat", it.lat).put("lng", it.lng)) }
            put(JSONObject().put("lat", en.lat).put("lng", en.lng))
        }
        val mode = routeMode
        pool.submit {
            val r = Geocoder.route(mode.id, allPts, key)
            mainHandler.post {
                planning = false
                if (!r.optBoolean("ok")) {
                    planSummary = "规划失败：${r.optString("error", "未知错误")}"
                    toast("规划失败")
                    return@post
                }
                val alts = ArrayList<PlannedAlternative>()
                val arr = r.optJSONArray("routes")
                if (arr != null && arr.length() > 0) {
                    for (i in 0 until arr.length()) {
                        val item = arr.optJSONObject(i) ?: continue
                        alts.add(
                            PlannedAlternative(
                                label = item.optString("label", "路线 ${i + 1}"),
                                points = parseLatLngArray(item.optJSONArray("points")),
                                distance = item.optDouble("distance", 0.0),
                                duration = item.optDouble("duration", 0.0),
                            ),
                        )
                    }
                } else {
                    alts.add(
                        PlannedAlternative(
                            label = "高德推荐",
                            points = parseLatLngArray(r.optJSONArray("points")),
                            distance = r.optDouble("distance", 0.0),
                            duration = r.optDouble("duration", 0.0),
                        ),
                    )
                }
                planAlts = alts
                planMode = mode
                selectPlannedAlt(0)
                vibrate(12)
            }
        }
    }

    fun selectPlannedAlt(index: Int) {
        if (planAlts.isEmpty()) return
        val i = index.coerceIn(0, planAlts.lastIndex)
        planSel = i
        val alt = planAlts[i]
        planPts = alt.points
        val crossings = alt.points.count { it.crossing > 0 }
        planSummary = "${routeMode.label}路线（${alt.label}）· 全程 ${GeoConvert.formatDistance(alt.distance)} · ${alt.points.size} 点 · $crossings 处路口"
        fitCamera(alt.points)
    }

    fun startRouteSim() {
        val pts = activeRoutePts
        if (pts.size < 2) {
            toast(if (routeTab == RouteTab.PLAN) "请先规划路线" else "请至少添加 2 个路径点")
            return
        }
        val sendPts = pts.toMutableList()
        if (routeLoop == RouteLoop.LOOP && sendPts.size >= 3 && GeoConvert.haversine(sendPts.first(), sendPts.last()) > 5.0) {
            sendPts.add(LatLngPoint(sendPts.first().lat, sendPts.first().lng))
        }
        val strideCfg = configMap[Keys.STRIDE]?.toString()?.toDoubleOrNull() ?: 0.7
        val stride = if (routeMode.defaultStride > 0.0) (if (strideCfg > 0) strideCfg else routeMode.defaultStride) else 0.0
        val ptsArr = JSONArray()
        sendPts.forEach {
            val o = JSONObject().put("lat", it.lat).put("lng", it.lng)
            if (it.crossing > 0) o.put("s", it.crossing)
            ptsArr.put(o)
        }
        val payload = JSONObject()
            .put("points", ptsArr)
            .put("speed", routeSpeed / 3.6)
            .put("loop", routeLoop.id)
            .put("mode", routeMode.id)
            .put("var", routeVar / 100.0)
            .put("pause", routePause)
            .put("stride", stride)
            .toString()

        saveRoutePrefs()
        withService { it.startRoute(payload) }
        started = true
        homeTab = HomeTab.ROUTE
        page = AppPage.HOME
        toast("路线模拟开始 · ${routeMode.label} $routeSpeed km/h")
        vibrate(18)
        mainHandler.postDelayed({ refreshStatus() }, 350L)
    }

    fun stopRouteOnly() {
        SpoofService.instance?.stopRoute()
        toast("已停止路线")
        mainHandler.postDelayed({ refreshStatus() }, 300L)
    }

    fun loadSavedRoute(r: SavedRoute) {
        routeName = r.name
        routeLoop = r.loop
        routeMode = r.mode
        routeSpeed = r.speed
        if (r.planned) {
            planPts = r.points
            planStart = r.start
            planEnd = r.end
            planVias = r.vias
            planMode = r.mode
            planAlts = emptyList()
            planSummary = "已载入保存的${r.mode.label}路线 · ${GeoConvert.formatDistance(GeoConvert.totalDistance(r.points))}"
            routeTab = RouteTab.PLAN
        } else {
            manualPts = r.points
            undoStack.clear()
            routeTab = RouteTab.MANUAL
        }
        homeTab = HomeTab.ROUTE
        saveRoutePrefs()
        fitCamera(r.points)
        toast("已载入：${r.name}")
    }

    fun saveCurrentRoute(name: String) {
        val pts = activeRoutePts
        if (pts.size < 2) {
            toast("至少需要 2 个路径点")
            return
        }
        val finalName = name.trim().ifEmpty { "路线 ${savedRoutes.size + 1}" }
        val isPlanned = routeTab == RouteTab.PLAN && planPts.size >= 2
        val item = SavedRoute(
            name = finalName,
            points = pts,
            speed = routeSpeed,
            loop = routeLoop,
            mode = routeMode,
            planned = isPlanned,
            start = if (isPlanned) planStart else null,
            end = if (isPlanned) planEnd else null,
            vias = if (isPlanned) planVias else emptyList(),
        )
        val existed = savedRoutes.any { it.name == finalName }
        savedRoutes = listOf(item) + savedRoutes.filterNot { it.name == finalName }
        routeName = finalName
        persistSavedRoutes()
        saveRoutePrefs()
        toast(if (existed) "已更新路线：$finalName" else "已保存：$finalName")
    }

    fun deleteSavedRoute(r: SavedRoute) {
        if (routeName == r.name) {
            routeName = ""
            saveRoutePrefs()
        }
        savedRoutes = savedRoutes.filterNot { it === r || it.name == r.name }
        persistSavedRoutes()
    }

    // ------------------------------------------------------------------ pedometer

    fun setSteps(n: Double) {
        val v = floor(max(0.0, n))
        val s = SpoofService.instance
        if (s != null) s.setSteps(v)
        else Config.commit(Config.config(ctx).edit().putString(Keys.STEPS, v.toString()))
        refreshStatus()
        toast("已设置步数：${v.toInt()}")
    }

    fun startStepBurst(count: Int, ratePerMin: Int) {
        if (count <= 0) { toast("请输入步数"); return }
        updateConfig(Keys.STEP_FAKE to true)
        withService { it.stepBurst(count.toDouble(), max(10, ratePerMin).toDouble()) }
        started = true
        toast("开始刷步：$count 步 @ $ratePerMin 步/分")
        vibrate(12)
        mainHandler.postDelayed({ refreshStatus() }, 350L)
    }

    fun stopStepBurst() {
        SpoofService.instance?.stopSteps()
        toast("已停止刷步")
        mainHandler.postDelayed({ refreshStatus() }, 300L)
    }

    // ------------------------------------------------------------------ search & real location

    fun onSearchQueryChange(q: String) {
        searchQuery = q
        searchError = null
        val trimmed = q.trim()
        val parsed = GeoConvert.parseCoord(trimmed, crs)
        if (parsed != null) {
            searchResults = listOf(
                NamedPoint(
                    parsed.first,
                    parsed.second,
                    "坐标定位",
                    "${String.format("%.6f, %.6f", parsed.first, parsed.second)} (${parsed.third})",
                ),
            )
            searchOpen = true
            return
        }
        if (trimmed.length < 2) {
            searchResults = emptyList()
            searchOpen = false
            return
        }
        val my = ++searchSeq
        searchLoading = true
        searchOpen = true
        val near = target ?: LatLngPoint(39.908722, 116.397499)
        pool.submit {
            val app = Config.app(ctx)
            val r = Geocoder.search(
                trimmed,
                app.getString(Keys.SEARCH_SRC, "auto") ?: "auto",
                app.getString(Keys.AMAP_KEY, "") ?: "",
                app.getString(Keys.NOMINATIM, "") ?: "",
                near.lat,
                near.lng,
            )
            mainHandler.post {
                if (my != searchSeq || destroyed) return@post
                searchLoading = false
                if (!r.optBoolean("ok")) {
                    searchResults = emptyList()
                    searchError = r.optString("error", "未找到相关地点")
                    return@post
                }
                val arr = r.optJSONArray("items")
                val list = ArrayList<NamedPoint>()
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        list.add(
                            NamedPoint(
                                lat = o.optDouble("lat"),
                                lng = o.optDouble("lng"),
                                name = o.optString("name", "未命名"),
                                addr = o.optString("address", o.optString("addr", "")),
                            ),
                        )
                    }
                }
                searchResults = list
                if (list.isEmpty()) searchError = "没有找到相关地点"
            }
        }
    }

    fun locateReal(onFound: (LatLngPoint, String) -> Unit = { _, _ -> }) {
        if (locatingReal) return
        if (SpoofService.isRunning()) {
            toast("请先停止模拟，再获取真实位置")
            return
        }
        locatingReal = true
        toast("正在获取真实位置…")
        realLocation.request { loc: Location?, err: String? ->
            mainHandler.post {
                locatingReal = false
                if (loc == null) {
                    toast(err ?: "定位失败")
                    return@post
                }
                val pt = LatLngPoint(loc.latitude, loc.longitude)
                realPos = pt
                moveCamera(pt, 16.5)
                val info = "${loc.provider} · 精度 ${loc.accuracy.roundToInt()}m"
                toast("真实位置 · $info")
                onFound(pt, info)
            }
        }
    }

    // ------------------------------------------------------------------ favorites & history

    fun isFavorited(pt: LatLngPoint?): Boolean {
        if (pt == null) return false
        return favorites.any { abs(it.lat - pt.lat) < 1e-6 && abs(it.lng - pt.lng) < 1e-6 }
    }

    fun toggleFavorite() {
        val pt = target ?: run { toast("请先选择位置"); return }
        if (isFavorited(pt)) {
            favorites = favorites.filterNot { abs(it.lat - pt.lat) < 1e-6 && abs(it.lng - pt.lng) < 1e-6 }
            toast("已取消收藏")
        } else {
            favorites = listOf(NamedPoint(pt.lat, pt.lng, targetName, targetAddr, System.currentTimeMillis())) + favorites
            toast("已收藏")
            vibrate(10)
        }
        persistNamedPoints(Keys.FAVORITES, favorites)
    }

    fun removeFavorite(item: NamedPoint) {
        favorites = favorites.filterNot { it === item }
        persistNamedPoints(Keys.FAVORITES, favorites)
    }

    fun addHistory(item: NamedPoint) {
        history = (listOf(item.copy(time = System.currentTimeMillis())) +
            history.filterNot { abs(it.lat - item.lat) < 1e-6 && abs(it.lng - item.lng) < 1e-6 }).take(50)
        persistNamedPoints(Keys.HISTORY, history)
    }

    fun clearHistory() {
        history = emptyList()
        persistNamedPoints(Keys.HISTORY, history)
        toast("历史已清空")
    }

    // ------------------------------------------------------------------ privacy & env

    fun loadIdentity(regen: Boolean = false) {
        val obj = Config.ensureIdentity(ctx, regen)
        val map = LinkedHashMap<String, String>()
        val it = obj.keys()
        while (it.hasNext()) {
            val k = it.next()
            map[k] = obj.optString(k, "")
        }
        identityMap = map
        if (regen) toast("已重新生成伪造设备标识")
    }

    fun setPrivacyPreset(on: Boolean) {
        val e = Config.config(ctx).edit().putBoolean(Keys.PRIVACY, on)
        if (on) {
            Config.ensureIdentity(ctx, false)
            e.putBoolean(Keys.WIFI_BLOCK, true)
                .putBoolean(Keys.CELL_BLOCK, true)
                .putBoolean(Keys.GNSS_BLOCK, true)
                .putBoolean(Keys.ID_SPOOF, true)
                .putBoolean(Keys.BT_BLOCK, true)
                .putBoolean(Keys.SENSOR_BLOCK, true)
            if (Config.num(Config.config(ctx), Keys.JITTER, 0.0) < 2.0) e.putString(Keys.JITTER, "3")
        }
        Config.commit(e)
        reloadConfig()
        loadIdentity(false)
        toast(if (on) "隐私加固已开启" else "隐私加固已关闭")
    }

    fun runEnvCheck() {
        envChecking = true
        pool.submit {
            val o = JSONObject()
            try {
                o.put("moduleActive", ModuleStatus.isModuleActive())
                Config.config(ctx)
                o.put("version", BuildInfo.VERSION)
                o.put("protocol", ConfigSnapshot.PROTOCOL)
                o.put("configRevision", Config.revision())
                o.put("mirrorRevision", Config.mirrorRevision())
                o.put("mirrorError", Config.mirrorError())
                o.put("root", RootShell.available())
                val ap = RootShell.run("appops get ${Keys.PKG} android:mock_location")
                o.put("mockAllowed", ap.out.contains("allow"))
                o.put("overlay", Settings.canDrawOverlays(ctx))
                val probe = probeSystemHook()
                o.put("systemHook", probe != null)
                if (probe != null) {
                    o.put("sysVersion", probe.getString("version", "unknown"))
                    o.put("sysChannel", probe.getString("channel", ""))
                    o.put("sysRevision", probe.getLong("revision", 0))
                    o.put("liveHook", probe.getBoolean("liveHook", false))
                    o.put("deliveries", probe.getLong("deliveries", 0))
                    o.put("sysHooks", probe.getString("hooks", ""))
                }
                o.put("device", "${Build.MANUFACTURER} ${Build.MODEL} / Android ${Build.VERSION.RELEASE}")
            } catch (e: Exception) {
                o.put("error", e.toString())
            }
            mainHandler.post {
                envJson = o
                envChecking = false
            }
        }
    }

    fun runRootSetup(onDone: (String) -> Unit) {
        pool.submit {
            val sb = StringBuilder()
            var r = RootShell.run("appops set ${Keys.PKG} android:mock_location allow && echo mock_ok")
            sb.append(if (r.out.contains("mock_ok")) "✓ 已授予模拟位置权限\n" else "✗ 模拟位置权限失败: ${r.err}\n")
            r = RootShell.run("appops set ${Keys.PKG} SYSTEM_ALERT_WINDOW allow && echo ov_ok")
            sb.append(if (r.out.contains("ov_ok")) "✓ 已授予悬浮窗权限\n" else "✗ 悬浮窗权限失败: ${r.err}\n")
            val syncErr = Config.syncNow(ctx)
            sb.append(if (syncErr.isEmpty()) "✓ 配置快照已同步" else "✗ $syncErr")
            mainHandler.post {
                onDone(sb.toString().trim())
                runEnvCheck()
            }
        }
    }

    fun loadFrameworkLog() {
        pool.submit {
            val r = RootShell.run("f=\$(ls -t /data/adb/lspd/log/modules_*.log 2>/dev/null | head -1); [ -n \"\$f\" ] && grep -a AnyDoor \"\$f\" | tail -60")
            mainHandler.post { frameworkLog = if (r.out.isNotEmpty()) r.out else (r.err.ifEmpty { "暂无日志" }) }
        }
    }

    fun rebootDevice() {
        pool.submit { RootShell.run("svc power reboot || reboot") }
    }

    private fun probeSystemHook(): Bundle? {
        return try {
            val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val l = lm.getLastKnownLocation(Keys.PROBE_PROVIDER)
            if (l == null || Keys.PROBE_PROVIDER != l.provider) null else (l.extras ?: Bundle())
        } catch (_: Throwable) {
            null
        }
    }

    private fun withService(action: (SpoofService) -> Unit) {
        val s = SpoofService.instance
        if (s != null) {
            action(s)
            return
        }
        val i = Intent(ctx, SpoofService::class.java).setAction(SpoofService.ACTION_START)
        if (Build.VERSION.SDK_INT >= 26) ctx.startForegroundService(i) else ctx.startService(i)
        pool.submit {
            for (n in 0 until 20) {
                val cur = SpoofService.instance
                if (cur != null) {
                    mainHandler.post { action(cur) }
                    return@submit
                }
                try { Thread.sleep(100) } catch (_: InterruptedException) { return@submit }
            }
        }
    }

    // ------------------------------------------------------------------ JSON serialization

    private fun parseLatLngArray(arr: JSONArray?): List<LatLngPoint> {
        if (arr == null) return emptyList()
        val list = ArrayList<LatLngPoint>(arr.length())
        for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            list.add(LatLngPoint(p.optDouble("lat"), p.optDouble("lng"), p.optInt("s", 0)))
        }
        return list
    }

    private fun parseNamedPoints(raw: String?): List<NamedPoint> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<NamedPoint>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                list.add(
                    NamedPoint(
                        lat = o.optDouble("lat"),
                        lng = o.optDouble("lng"),
                        name = o.optString("name", "未命名"),
                        addr = o.optString("addr", ""),
                        time = o.optLong("t", 0L),
                    ),
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistNamedPoints(key: String, list: List<NamedPoint>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("name", it.name).put("addr", it.addr).put("lat", it.lat).put("lng", it.lng).put("t", it.time))
        }
        Config.app(ctx).edit().putString(key, arr.toString()).apply()
    }

    private fun parseSavedRoutes(raw: String?): List<SavedRoute> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<SavedRoute>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val loopVal = o.opt("loop")
                val loop = when (loopVal) {
                    is Boolean -> if (loopVal) RouteLoop.LOOP else RouteLoop.NONE
                    else -> RouteLoop.fromId(loopVal?.toString())
                }
                val startObj = o.optJSONObject("start")
                val endObj = o.optJSONObject("end")
                list.add(
                    SavedRoute(
                        name = o.optString("name", "未命名路线"),
                        points = parseLatLngArray(o.optJSONArray("points")),
                        speed = o.optDouble("speed", 5.0),
                        loop = loop,
                        mode = RouteMode.fromId(o.optString("mode")),
                        planned = o.optBoolean("planned", false),
                        start = startObj?.let { NamedPoint(it.optDouble("lat"), it.optDouble("lng"), it.optString("name")) },
                        end = endObj?.let { NamedPoint(it.optDouble("lat"), it.optDouble("lng"), it.optString("name")) },
                    ),
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistSavedRoutes() {
        val arr = JSONArray()
        savedRoutes.forEach { r ->
            val pts = JSONArray()
            r.points.forEach {
                val p = JSONObject().put("lat", it.lat).put("lng", it.lng)
                if (it.crossing > 0) p.put("s", it.crossing)
                pts.put(p)
            }
            val o = JSONObject()
                .put("name", r.name)
                .put("points", pts)
                .put("speed", r.speed)
                .put("loop", r.loop.id)
                .put("mode", r.mode.id)
                .put("planned", r.planned)
            r.start?.let { o.put("start", JSONObject().put("lat", it.lat).put("lng", it.lng).put("name", it.name)) }
            r.end?.let { o.put("end", JSONObject().put("lat", it.lat).put("lng", it.lng).put("name", it.name)) }
            arr.put(o)
        }
        Config.app(ctx).edit().putString(Keys.ROUTES, arr.toString()).apply()
    }
}
