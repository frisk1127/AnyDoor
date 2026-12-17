package io.github.zhaoyuxiangyyds_lab.anydoor.ui

import io.github.zhaoyuxiangyyds_lab.anydoor.AnyDoorController

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zhaoyuxiangyyds_lab.anydoor.Keys
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RouteScreen(controller: AnyDoorController) {
    var showPointsDetail by remember { mutableStateOf(false) }
    var showBurstSection by remember { mutableStateOf(false) }
    var saveDialogOpen by remember { mutableStateOf(false) }
    var saveNameInput by remember { mutableStateOf("") }
    var stepsDialogOpen by remember { mutableStateOf(false) }
    var stepsInput by remember { mutableStateOf("") }
    var burstCount by remember { mutableStateOf("3000") }
    var burstRate by remember { mutableStateOf("110") }
    var speedText by remember { mutableStateOf(controller.routeSpeed.toString()) }
    var strideText by remember { mutableStateOf(controller.configMap[Keys.STRIDE]?.toString() ?: "0.7") }

    LaunchedEffect(controller.routeSpeed) {
        val formatted = if (controller.routeSpeed % 1.0 == 0.0) controller.routeSpeed.toInt().toString() else controller.routeSpeed.toString()
        if (speedText.toDoubleOrNull() != controller.routeSpeed) speedText = formatted
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("路线模拟", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { controller.page = AppPage.HOME }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    TextButton(onClick = {
                        saveNameInput = controller.routeName.ifBlank { "路线 ${controller.savedRoutes.size + 1}" }
                        saveDialogOpen = true
                    }) {
                        Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("保存")
                    }
                },
            )
        },
        bottomBar = {
            Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
                Button(
                    onClick = { controller.startRouteSim() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(50.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text("开始路线模拟", fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = innerPadding.calculateTopPadding() + 6.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // Saved routes quick strip (right at the top!)
            if (controller.savedRoutes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "已保存路线",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(controller.savedRoutes) { r ->
                                val selected = controller.routeName == r.name
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier.clickable { controller.loadSavedRoute(r) },
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                    ) {
                                        Column {
                                            Text(r.name, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                                            Text(
                                                "${r.mode.label} · ${r.points.size}点 · ${r.speed} km/h",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { controller.deleteSavedRoute(r) },
                                            modifier = Modifier.size(28.dp),
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "删除", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Route source segmented tab
            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = controller.routeTab == RouteTab.MANUAL,
                        onClick = { controller.updateRouteTab(RouteTab.MANUAL) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                    ) { Text("手动路径点") }
                    SegmentedButton(
                        selected = controller.routeTab == RouteTab.PLAN,
                        onClick = { controller.updateRouteTab(RouteTab.PLAN) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                    ) { Text("起点 → 终点") }
                }
            }

            // Manual or Road Plan Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
                ) {
                    AnimatedContent(
                        targetState = controller.routeTab,
                        transitionSpec = {
                            val dir = if (targetState == RouteTab.PLAN) 1 else -1
                            (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { dir * it / 6 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -dir * it / 6 } + fadeOut(tween(140)))
                        },
                        label = "route-tab-content",
                    ) { rTab ->
                    if (rTab == RouteTab.MANUAL) {
                        val pts = controller.manualPts
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("路径点 (${pts.size} 个)", fontWeight = FontWeight.Bold)
                                    Text(
                                        if (pts.size >= 2) "全程 ${GeoConvert.formatDistance(GeoConvert.totalDistance(pts))}" else "请点击下方按钮在地图上画路线",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (pts.isNotEmpty()) {
                                    TextButton(onClick = { showPointsDetail = !showPointsDetail }) {
                                        Text(if (showPointsDetail) "收起" else "明细")
                                        Icon(if (showPointsDetail) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                FilledTonalButton(
                                    onClick = { controller.enterMapEditor(MapEditorMode.TAP) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.EditLocationAlt, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("点选", fontSize = 13.sp)
                                }
                                FilledTonalButton(
                                    onClick = { controller.enterMapEditor(MapEditorMode.DRAW) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Rounded.Draw, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("手绘", fontSize = 13.sp)
                                }
                                OutlinedButton(
                                    onClick = { controller.clearManualPoints() },
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                ) { Text("清空", fontSize = 13.sp) }
                            }
                            AnimatedVisibility(visible = showPointsDetail && pts.isNotEmpty()) {
                                Column {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                                    pts.forEachIndexed { idx, p ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        ) {
                                            Text("#${idx + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.width(34.dp))
                                            Text(
                                                String.format("%.5f, %.5f", p.lat, p.lng),
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(onClick = { controller.removeManualPoint(idx) }, modifier = Modifier.size(28.dp)) {
                                                Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("沿真实道路规划（需高德 Key）", fontWeight = FontWeight.Bold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "起点：${controller.planStart?.name ?: "当前模拟位置"}",
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(onClick = {
                                    controller.startMapPick("起点") { lat, lng ->
                                        controller.planStart = NamedPoint(lat, lng, "起点 · 地图选点")
                                        controller.page = AppPage.ROUTE
                                    }
                                }) { Text("地图选") }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "终点：${controller.planEnd?.name ?: "未设置"}",
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                TextButton(onClick = {
                                    controller.startMapPick("终点") { lat, lng ->
                                        controller.planEnd = NamedPoint(lat, lng, "终点 · 地图选点")
                                        controller.page = AppPage.ROUTE
                                    }
                                }) { Text("地图选") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        controller.startMapPick("途经点") { lat, lng ->
                                            controller.planVias = controller.planVias + NamedPoint(lat, lng, "途经 ${controller.planVias.size + 1}")
                                            controller.page = AppPage.ROUTE
                                        }
                                    },
                                ) {
                                    Icon(Icons.Rounded.AddLocationAlt, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("途经(${controller.planVias.size})")
                                }
                                Button(
                                    onClick = { controller.planRoadRoute() },
                                    enabled = !controller.planning,
                                    modifier = Modifier.weight(1f),
                                ) { Text(if (controller.planning) "规划中…" else "开始规划") }
                            }
                            Text(controller.planSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (controller.planAlts.size > 1) {
                                controller.planAlts.forEachIndexed { idx, alt ->
                                    FilterChip(
                                        selected = controller.planSel == idx,
                                        onClick = { controller.selectPlannedAlt(idx) },
                                        label = { Text("${alt.label} · ${GeoConvert.formatDistance(alt.distance)}") },
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }

            // Mode & Speed Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            RouteMode.entries.forEachIndexed { i, m ->
                                SegmentedButton(
                                    selected = controller.routeMode == m,
                                    onClick = { controller.selectRouteMode(m, keepSpeed = false) },
                                    shape = SegmentedButtonDefaults.itemShape(i, RouteMode.entries.size),
                                    icon = {},
                                ) { Text(m.label, fontSize = 13.sp) }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("速度", fontWeight = FontWeight.Medium)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = speedText,
                                    onValueChange = { raw ->
                                        speedText = raw
                                        raw.toDoubleOrNull()?.takeIf { it >= 0.5 }?.let { controller.updateRouteSpeed(it) }
                                    },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.width(86.dp),
                                )
                                Text("km/h", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                            }
                        }

                        val minSl = min(controller.routeMode.minSpeed, floor(controller.routeSpeed)).toFloat()
                        val maxSl = max(controller.routeMode.maxSpeed, ceil(controller.routeSpeed)).toFloat()
                        Slider(
                            value = controller.routeSpeed.toFloat().coerceIn(minSl, maxSl),
                            onValueChange = {
                                val v = (it * 2f).roundToInt() / 2.0
                                controller.updateRouteSpeed(v)
                            },
                            valueRange = minSl..maxSl,
                        )

                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            controller.routeMode.chips.forEach { chipSpd ->
                                FilterChip(
                                    selected = controller.routeSpeed == chipSpd.toDouble(),
                                    onClick = { controller.updateRouteSpeed(chipSpd.toDouble()) },
                                    label = { Text("$chipSpd km/h") },
                                )
                            }
                        }

                        HorizontalDivider()

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("速度随机波动")
                            Text("±${controller.routeVar}%", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Slider(
                            value = controller.routeVar.toFloat(),
                            onValueChange = { controller.updateRouteVar((it / 5f).roundToInt() * 5) },
                            valueRange = 0f..60f,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("路口随机停顿")
                                Text("步行偶尔驻足，驾车等红灯", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = controller.routePause, onCheckedChange = { controller.updateRoutePause(it) })
                        }

                        Text("到达终点后", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            RouteLoop.entries.forEachIndexed { i, lp ->
                                SegmentedButton(
                                    selected = controller.routeLoop == lp,
                                    onClick = { controller.updateRouteLoop(lp) },
                                    shape = SegmentedButtonDefaults.itemShape(i, RouteLoop.entries.size),
                                    icon = {},
                                ) { Text(lp.label, fontSize = 13.sp) }
                            }
                        }

                        val pts = controller.activeRoutePts
                        val dist = GeoConvert.totalDistance(pts)
                        val dur = dist / (controller.routeSpeed / 3.6)
                        Text(
                            if (pts.size >= 2) "全程 ${GeoConvert.formatDistance(dist)}，约 ${GeoConvert.formatDuration(dur)}（${controller.routeSpeed} km/h，${controller.routeLoop.label}）"
                            else "添加至少 2 个路径点后可开始模拟",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Pedometer sync Card
            item {
                val stepFake = controller.configMap[Keys.STEP_FAKE] == true
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("计步同步", fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("伪造计步传感器")
                                Text("目标 App 需加入模块作用域并重启", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = stepFake, onCheckedChange = { controller.updateConfig(Keys.STEP_FAKE to it) })
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("步幅 (m)")
                            OutlinedTextField(
                                value = strideText,
                                onValueChange = {
                                    strideText = it
                                    it.toDoubleOrNull()?.takeIf { v -> v > 0.1 }?.let { v -> controller.updateConfig(Keys.STRIDE to v.toString()) }
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.width(96.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("当前累计：${controller.service.steps.roundToInt()} 步")
                            TextButton(onClick = {
                                stepsInput = controller.service.steps.roundToInt().toString()
                                stepsDialogOpen = true
                            }) { Text("修改") }
                        }

                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { showBurstSection = !showBurstSection },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("刷步数（不移动位置）", fontWeight = FontWeight.Medium)
                            Icon(if (showBurstSection) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null)
                        }
                        AnimatedVisibility(visible = showBurstSection) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = burstCount,
                                        onValueChange = { burstCount = it },
                                        label = { Text("增加步数") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = burstRate,
                                        onValueChange = { burstRate = it },
                                        label = { Text("步/分") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilledTonalButton(
                                        onClick = { controller.startStepBurst(burstCount.toIntOrNull() ?: 3000, burstRate.toIntOrNull() ?: 110) },
                                        modifier = Modifier.weight(1f),
                                    ) { Text("开始刷步") }
                                    OutlinedButton(onClick = { controller.stopStepBurst() }) { Text("停止") }
                                }
                                if (controller.service.burstLeft > 0) {
                                    Text("刷步中，还剩 ${controller.service.burstLeft.roundToInt()} 步", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (saveDialogOpen) {
        AlertDialog(
            onDismissRequest = { saveDialogOpen = false },
            title = { Text("保存路线") },
            text = {
                OutlinedTextField(
                    value = saveNameInput,
                    onValueChange = { saveNameInput = it },
                    label = { Text("路线名称（同名将覆盖更新）") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    controller.saveCurrentRoute(saveNameInput)
                    saveDialogOpen = false
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { saveDialogOpen = false }) { Text("取消") } },
        )
    }

    if (stepsDialogOpen) {
        AlertDialog(
            onDismissRequest = { stepsDialogOpen = false },
            title = { Text("设置累计步数") },
            text = {
                OutlinedTextField(
                    value = stepsInput,
                    onValueChange = { stepsInput = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    stepsInput.toDoubleOrNull()?.let { controller.setSteps(it) }
                    stepsDialogOpen = false
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { stepsDialogOpen = false }) { Text("取消") } },
        )
    }
}
