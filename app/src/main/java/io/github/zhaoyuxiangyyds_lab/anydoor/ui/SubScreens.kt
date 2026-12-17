package io.github.zhaoyuxiangyyds_lab.anydoor.ui

import io.github.zhaoyuxiangyyds_lab.anydoor.AnyDoorController

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zhaoyuxiangyyds_lab.anydoor.BuildInfo
import io.github.zhaoyuxiangyyds_lab.anydoor.Keys

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlacesListScreen(
    title: String,
    items: List<NamedPoint>,
    emptyText: String,
    controller: AnyDoorController,
    onAddCurrent: (() -> Unit)? = null,
    onClearAll: (() -> Unit)? = null,
    onRemove: ((NamedPoint) -> Unit)? = null,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { controller.page = AppPage.HOME }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (onAddCurrent != null) {
                        TextButton(onClick = onAddCurrent) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                            Text("收藏当前")
                        }
                    }
                    if (onClearAll != null && items.isNotEmpty()) {
                        TextButton(onClick = onClearAll) { Text("清空") }
                    }
                },
            )
        },
    ) { pad ->
        if (items.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(pad).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(emptyText, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 14.dp,
                    end = 14.dp,
                    top = pad.calculateTopPadding() + 8.dp,
                    bottom = pad.calculateBottomPadding() + 20.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(items) { item ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth().clickable {
                            controller.updateHomeTab(HomeTab.POINT)
                            controller.pickTarget(item.lat, item.lng, name = item.name, addr = item.addr, reverse = false, fly = true)
                            controller.page = AppPage.HOME
                        },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    item.addr.ifBlank { GeoConvert.formatCoord(item.lat, item.lng, controller.crs) },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (onRemove != null) {
                                IconButton(onClick = { onRemove(item) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyScreen(controller: AnyDoorController) {
    val cfg = controller.configMap
    val master = cfg[Keys.PRIVACY] == true
    val envOn = cfg[Keys.WIFI_BLOCK] != false && cfg[Keys.CELL_BLOCK] != false && cfg[Keys.GNSS_BLOCK] != false

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("隐私加固", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { controller.page = AppPage.HOME }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = pad.calculateTopPadding() + 8.dp,
                bottom = pad.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    SwitchRow(
                        title = "一键隐私加固",
                        subtitle = "屏蔽 WiFi / 基站 / GNSS / 蓝牙扫描，伪造设备标识并屏蔽气压计",
                        checked = master,
                        onCheckedChange = { controller.setPrivacyPreset(it) },
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SwitchRow("屏蔽定位环境", "WiFi 列表、基站、原始 GNSS 一律返回空", envOn) {
                            controller.updateConfig(Keys.WIFI_BLOCK to it, Keys.CELL_BLOCK to it, Keys.GNSS_BLOCK to it)
                        }
                        HorizontalDivider()
                        SwitchRow("伪造设备标识", "IMEI / IMSI / ICCID / Android ID / 序列号 / 手机号", cfg[Keys.ID_SPOOF] != false) {
                            controller.updateConfig(Keys.ID_SPOOF to it)
                        }
                        HorizontalDivider()
                        SwitchRow("屏蔽蓝牙扫描", "需将「蓝牙」加入模块作用域", cfg[Keys.BT_BLOCK] != false) {
                            controller.updateConfig(Keys.BT_BLOCK to it)
                        }
                        HorizontalDivider()
                        SwitchRow("屏蔽气压计", "防止反推楼层/海拔，仅对作用域内 App 生效", cfg[Keys.SENSOR_BLOCK] != false) {
                            controller.updateConfig(Keys.SENSOR_BLOCK to it)
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("伪造设备标识", fontWeight = FontWeight.Bold)
                            TextButton(onClick = { controller.loadIdentity(regen = true) }) {
                                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("随机重生")
                            }
                        }
                        val labels = listOf(
                            Keys.FAKE_ANDROID_ID to "Android ID",
                            Keys.FAKE_IMEI to "IMEI",
                            Keys.FAKE_MEID to "MEID",
                            Keys.FAKE_IMSI to "IMSI",
                            Keys.FAKE_ICCID to "ICCID",
                            Keys.FAKE_SERIAL to "序列号",
                            Keys.FAKE_PHONE to "手机号",
                        )
                        labels.forEach { (k, label) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    controller.identityMap[k].orEmpty().ifBlank { "--" },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(controller: AnyDoorController) {
    val cfg = controller.configMap
    var jitter by remember { mutableStateOf(cfg[Keys.JITTER]?.toString() ?: "3") }
    var alt by remember { mutableStateOf(cfg[Keys.ALT]?.toString() ?: "50") }
    var acc by remember { mutableStateOf(cfg[Keys.ACC]?.toString() ?: "8") }
    var interval by remember { mutableStateOf(cfg[Keys.INTERVAL]?.toString() ?: "1000") }
    var exempt by remember { mutableStateOf(cfg[Keys.EXEMPT]?.toString() ?: "") }
    var amapKey by remember { mutableStateOf(controller.getAppString(Keys.AMAP_KEY)) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { controller.page = AppPage.HOME }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = pad.calculateTopPadding() + 8.dp,
                bottom = pad.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("界面与地图", fontWeight = FontWeight.Bold)
                        Text("主题", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        val themes = listOf("auto" to "跟随系统", "light" to "浅色", "dark" to "深色")
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            themes.forEachIndexed { idx, (id, label) ->
                                SegmentedButton(
                                    selected = controller.themeMode == id,
                                    onClick = { controller.setAppString(Keys.THEME, id) },
                                    shape = SegmentedButtonDefaults.itemShape(idx, themes.size),
                                    icon = {},
                                ) { Text(label, fontSize = 13.sp) }
                            }
                        }
                        OutlinedTextField(
                            value = amapKey,
                            onValueChange = {
                                amapKey = it
                                controller.setAppString(Keys.AMAP_KEY, it.trim())
                            },
                            label = { Text("高德 Web 服务 Key（搜索与道路规划）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("定位参数", fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = jitter,
                                onValueChange = {
                                    jitter = it
                                    it.toDoubleOrNull()?.let { v -> controller.updateConfig(Keys.JITTER to v.toString()) }
                                },
                                label = { Text("随机漂移 (m)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = acc,
                                onValueChange = {
                                    acc = it
                                    it.toDoubleOrNull()?.let { v -> controller.updateConfig(Keys.ACC to v.toString()) }
                                },
                                label = { Text("精度 (m)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = alt,
                                onValueChange = {
                                    alt = it
                                    it.toDoubleOrNull()?.let { v -> controller.updateConfig(Keys.ALT to v.toString()) }
                                },
                                label = { Text("海拔 (m)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = interval,
                                onValueChange = {
                                    interval = it
                                    it.toIntOrNull()?.takeIf { v -> v >= 200 }?.let { v -> controller.updateConfig(Keys.INTERVAL to v) }
                                },
                                label = { Text("刷新间隔 (ms)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("防检测与定位源", fontWeight = FontWeight.Bold)
                        SwitchRow("屏蔽 WiFi 定位", "隐藏周围 WiFi 避免反推位置", cfg[Keys.WIFI_BLOCK] != false) {
                            controller.updateConfig(Keys.WIFI_BLOCK to it)
                        }
                        HorizontalDivider()
                        SwitchRow("屏蔽基站定位", "隐藏基站信息", cfg[Keys.CELL_BLOCK] != false) {
                            controller.updateConfig(Keys.CELL_BLOCK to it)
                        }
                        HorizontalDivider()
                        SwitchRow("屏蔽原始 GNSS", "屏蔽卫星原始观测量", cfg[Keys.GNSS_BLOCK] != false) {
                            controller.updateConfig(Keys.GNSS_BLOCK to it)
                        }
                        HorizontalDivider()
                        SwitchRow("推送到测试定位源", "室内无 GPS 时也能持续输出定位", cfg[Keys.MOCK_DRIVER] != false) {
                            controller.updateConfig(Keys.MOCK_DRIVER to it)
                        }
                        HorizontalDivider()
                        SwitchRow("同时模拟网络定位", "连同 network provider 一起改写", cfg[Keys.MOCK_NETWORK] != false) {
                            controller.updateConfig(Keys.MOCK_NETWORK to it)
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("豁免应用（保留真实定位）", fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = exempt,
                            onValueChange = {
                                exempt = it
                                controller.updateConfig(Keys.EXEMPT to it.trim())
                            },
                            placeholder = { Text("包名，逗号分隔，如 com.autonavi.minimap") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EnvScreen(controller: AnyDoorController) {
    var rootResult by remember { mutableStateOf<String?>(null) }
    var rebootConfirm by remember { mutableStateOf(false) }
    val env = controller.envJson

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("环境检查", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { controller.page = AppPage.HOME }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = { controller.runEnvCheck() }) { Text("刷新") }
                },
            )
        },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = pad.calculateTopPadding() + 8.dp,
                bottom = pad.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (env == null || controller.envChecking) {
                item { Text("正在检测环境…", modifier = Modifier.padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                val checks = listOf(
                    Triple("Xposed 模块激活", env.optBoolean("moduleActive"), "应用版本 v${env.optString("version")}"),
                    Triple("系统框架 Hook", env.optBoolean("systemHook"), "版本 ${env.optString("sysVersion", "未响应")} · 通道 ${env.optString("sysChannel", "--")}"),
                    Triple("Root 权限", env.optBoolean("root"), env.optString("device")),
                    Triple("模拟位置权限", env.optBoolean("mockAllowed"), "用于测试定位源持续推送"),
                    Triple("悬浮窗权限", env.optBoolean("overlay"), "用于悬浮摇杆控制"),
                    Triple("配置镜像同步", env.optString("mirrorError").isEmpty(), env.optString("mirrorError").ifEmpty { "已同步 rev=${env.optLong("mirrorRevision")}" }),
                )
                items(checks) { (name, ok, desc) ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                        ) {
                            Icon(
                                if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                                contentDescription = null,
                                tint = if (ok) Color(0xFF16A34A) else Color(0xFFDC2626),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, fontWeight = FontWeight.SemiBold)
                                Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { controller.runRootSetup { rootResult = it } },
                        modifier = Modifier.weight(1f),
                    ) { Text("一键 Root 配置") }
                    FilledTonalButton(
                        onClick = { controller.loadFrameworkLog() },
                    ) { Text("框架日志") }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { env?.let { controller.copyText(it.toString(2)) } },
                        modifier = Modifier.weight(1f),
                    ) { Text("复制诊断 JSON") }
                    OutlinedButton(onClick = { rebootConfirm = true }) { Text("重启手机") }
                }
            }
            if (controller.frameworkLog.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF111318),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            controller.frameworkLog,
                            color = Color(0xFF9FE39F),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }
    }

    rootResult?.let { msg ->
        AlertDialog(
            onDismissRequest = { rootResult = null },
            title = { Text("一键配置结果") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { rootResult = null }) { Text("好") } },
        )
    }

    if (rebootConfirm) {
        AlertDialog(
            onDismissRequest = { rebootConfirm = false },
            title = { Text("重启手机") },
            text = { Text("现在重启手机以使框架作用域生效？") },
            confirmButton = {
                TextButton(onClick = {
                    rebootConfirm = false
                    controller.rebootDevice()
                }) { Text("重启", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { rebootConfirm = false }) { Text("取消") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(controller: AnyDoorController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("关于与用法", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { controller.page = AppPage.HOME }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { pad ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = pad.calculateTopPadding() + 8.dp,
                bottom = pad.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("任意门 · Jetpack Compose 原生版", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "基于 Xposed 的全局位置模拟工具。已完全移除 WebView 与 JS 前端，采用 Material 3 原生 Compose 界面与 osmdroid 瓦片地图，完整保留底层定位 Hook、防检测与计步能力。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "核心版本 v${BuildInfo.VERSION} · 内部统一 WGS-84 坐标，高德地图已自动做 GCJ-02 纠偏。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, fontWeight = FontWeight.Medium)
            if (subtitle.isNotBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
