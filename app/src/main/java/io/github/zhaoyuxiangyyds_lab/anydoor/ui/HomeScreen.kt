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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Gamepad
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.zhaoyuxiangyyds_lab.anydoor.BuildInfo
import io.github.zhaoyuxiangyyds_lab.anydoor.Keys
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(controller: AnyDoorController) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var layerMenuOpen by remember { mutableStateOf(false) }
    var pendingInterruptTarget by remember { mutableStateOf<LatLngPoint?>(null) }
    var pendingDeleteIdx by remember { mutableStateOf<Int?>(null) }
    var pendingRealUse by remember { mutableStateOf<Pair<LatLngPoint, String>?>(null) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = controller.mapEditorMode == MapEditorMode.NONE,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(280.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("任意门", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Compose 原生版 · v${BuildInfo.VERSION}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider()
                Spacer(Modifier.height(8.dp))
                val items = listOf(
                    Triple(AppPage.ROUTE, "路线模拟", Icons.Rounded.Route),
                    Triple(AppPage.FAVORITES, "收藏夹", Icons.Rounded.Bookmark),
                    Triple(AppPage.HISTORY, "历史记录", Icons.Rounded.History),
                    Triple(AppPage.PRIVACY, "隐私加固", Icons.Rounded.Security),
                    Triple(AppPage.SETTINGS, "设置", Icons.Rounded.Settings),
                    Triple(AppPage.ENV, "环境检查", Icons.Rounded.VerifiedUser),
                    Triple(AppPage.ABOUT, "关于与用法", Icons.Rounded.Info),
                )
                items.forEach { (pg, title, icon) ->
                    NavigationDrawerItem(
                        label = { Text(title) },
                        selected = false,
                        icon = { Icon(icon, null) },
                        onClick = {
                            scope.launch { drawerState.close() }
                            if (pg == AppPage.PRIVACY) controller.loadIdentity(false)
                            if (pg == AppPage.ENV) controller.runEnvCheck()
                            controller.page = pg
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                }
            }
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            NativeMapView(
                controller = controller,
                onMapTap = { lat, lng ->
                    if (controller.consumeMapPick(lat, lng)) return@NativeMapView
                    if (controller.mapEditorMode == MapEditorMode.TAP) {
                        controller.addManualPoint(lat, lng)
                        return@NativeMapView
                    }
                    if (controller.mapEditorMode == MapEditorMode.DRAW) return@NativeMapView
                    if (controller.isRouteRunning) {
                        pendingInterruptTarget = LatLngPoint(lat, lng)
                        return@NativeMapView
                    }
                    controller.updateHomeTab(HomeTab.POINT)
                    controller.pickTarget(lat, lng, reverse = true, fly = false)
                    controller.vibrate(8)
                },
                onDeleteWaypoint = { idx -> pendingDeleteIdx = idx },
            )

            // Top Search Bar + Status Pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                    ) {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Rounded.Menu, contentDescription = "菜单")
                        }
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (controller.searchQuery.isEmpty()) {
                                Text(
                                    text = controller.mapPickLabel?.let { "点击地图选择$it…" } ?: "搜索地点，或粘贴坐标",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 14.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = controller.searchQuery,
                                onValueChange = { controller.onSearchQueryChange(it) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (controller.searchLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        } else if (controller.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { controller.onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "清空", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                // Search results dropdown
                AnimatedVisibility(visible = controller.searchOpen) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 8.dp,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .heightIn(max = 280.dp),
                    ) {
                        if (controller.searchResults.isEmpty()) {
                            Text(
                                text = controller.searchError ?: "搜索中…",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp),
                            )
                        } else {
                            LazyColumn {
                                items(controller.searchResults) { item ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                controller.searchOpen = false
                                                controller.pickTarget(item.lat, item.lng, name = item.name, addr = item.addr, reverse = false, fly = true)
                                                controller.addHistory(item)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                    ) {
                                        Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (item.addr.isNotBlank()) {
                                            Text(
                                                item.addr,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                }
                            }
                        }
                    }
                }

                // Status pill
                if (controller.mapEditorMode == MapEditorMode.NONE) {
                    Spacer(Modifier.height(8.dp))
                    val activeColor = if (controller.service.mockError.isNotEmpty()) Color(0xFFD97706)
                    else if (controller.isRunning) Color(0xFF16A34A)
                    else Color(0xFF9CA3AF)
                    Surface(
                        shape = CircleShape,
                        shadowElevation = 3.dp,
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(activeColor))
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = when {
                                    controller.isRouteRunning -> if (controller.service.paused) "路口停顿" else "路线模拟中"
                                    controller.isRunning -> "位置模拟中"
                                    else -> "未开始"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // Right-side map FABs
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 74.dp, end = 12.dp),
            ) {
                Box {
                    SmallFloatingActionButton(
                        onClick = { layerMenuOpen = true },
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ) {
                        Icon(Icons.Rounded.Layers, contentDescription = "切换底图")
                    }
                    DropdownMenu(expanded = layerMenuOpen, onDismissRequest = { layerMenuOpen = false }) {
                        MapLayerType.entries.forEach { l ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        l.label,
                                        fontWeight = if (controller.mapLayer == l) FontWeight.Bold else FontWeight.Normal,
                                        color = if (controller.mapLayer == l) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    )
                                },
                                onClick = {
                                    layerMenuOpen = false
                                    controller.setAppString(Keys.MAP_LAYER, l.id)
                                },
                            )
                        }
                    }
                }
                SmallFloatingActionButton(
                    onClick = {
                        controller.locateReal { pt, info -> pendingRealUse = pt to info }
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = if (controller.locatingReal) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = "真实位置")
                }
                if (controller.mapEditorMode == MapEditorMode.NONE) {
                    SmallFloatingActionButton(
                        onClick = { controller.dpadVisible = !controller.dpadVisible },
                        containerColor = if (controller.dpadVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (controller.dpadVisible) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Icon(Icons.Rounded.OpenWith, contentDescription = "方向微调")
                    }
                    SmallFloatingActionButton(
                        onClick = { controller.toggleJoystick() },
                        containerColor = if (controller.service.joystick) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (controller.service.joystick) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Icon(Icons.Rounded.Gamepad, contentDescription = "悬浮摇杆")
                    }
                }
            }

            // Optional floating D-Pad
            AnimatedVisibility(
                visible = controller.dpadVisible && controller.mapEditorMode == MapEditorMode.NONE,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 12.dp, bottom = 212.dp),
            ) {
                DpadCard(controller)
            }

            // Bottom area: either Map Route Editor Bar or clean Home Bottom Card
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                AnimatedContent(
                    targetState = controller.mapEditorMode != MapEditorMode.NONE,
                    transitionSpec = {
                        (slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(150)))
                    },
                    label = "bottom-bar-switch",
                ) { editing ->
                    if (editing) MapRouteEditorBar(controller) else HomeBottomCard(controller)
                }
            }
        }
    }

    // Confirm interrupt route on accidental map tap
    pendingInterruptTarget?.let { pt ->
        AlertDialog(
            onDismissRequest = { pendingInterruptTarget = null },
            title = { Text("正在路线模拟") },
            text = { Text("在地图上切换目标位置会中断当前路线模拟，确定切换？") },
            confirmButton = {
                TextButton(onClick = {
                    pendingInterruptTarget = null
                    controller.stopRouteOnly()
                    controller.updateHomeTab(HomeTab.POINT)
                    controller.pickTarget(pt.lat, pt.lng, reverse = true, fly = false)
                }) { Text("切换位置", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingInterruptTarget = null }) { Text("取消") } },
        )
    }

    // Confirm delete single waypoint on tap
    pendingDeleteIdx?.let { idx ->
        AlertDialog(
            onDismissRequest = { pendingDeleteIdx = null },
            title = { Text("删除路径点") },
            text = { Text("确定删除第 ${idx + 1} 个路径点？") },
            confirmButton = {
                TextButton(onClick = {
                    controller.removeManualPoint(idx)
                    pendingDeleteIdx = null
                }) { Text("删除", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteIdx = null }) { Text("取消") } },
        )
    }

    // Confirm apply real GPS location
    pendingRealUse?.let { (pt, info) ->
        AlertDialog(
            onDismissRequest = { pendingRealUse = null },
            title = { Text("使用真实位置？") },
            text = { Text("将当前真实位置（$info）设为模拟目标？") },
            confirmButton = {
                TextButton(onClick = {
                    pendingRealUse = null
                    controller.updateHomeTab(HomeTab.POINT)
                    controller.pickTarget(pt.lat, pt.lng, name = "当前真实位置", reverse = true, fly = false)
                }) { Text("设为目标") }
            },
            dismissButton = { TextButton(onClick = { pendingRealUse = null }) { Text("仅查看") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeBottomCard(controller: AnyDoorController) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 10.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Clean mode switch: Point vs Route
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = controller.homeTab == HomeTab.POINT,
                    onClick = { controller.updateHomeTab(HomeTab.POINT) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("定点模拟") }
                SegmentedButton(
                    selected = controller.homeTab == HomeTab.ROUTE,
                    onClick = { controller.updateHomeTab(HomeTab.ROUTE) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) {
                    val count = controller.activeRoutePts.size
                    Text(if (count >= 2) "路线模拟 ($count)" else "路线模拟")
                }
            }

            AnimatedContent(
                targetState = controller.homeTab,
                transitionSpec = {
                    val dir = if (targetState == HomeTab.ROUTE) 1 else -1
                    (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { dir * it / 6 } + fadeIn(tween(180))) togetherWith
                        (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { -dir * it / 6 } + fadeOut(tween(140)))
                },
                label = "home-tab-content",
            ) { tab ->
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (tab == HomeTab.POINT) {
                // Point mode content
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            controller.targetName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            controller.targetAddr.ifBlank { if (controller.target != null) "点击下方按钮应用此位置" else "点击地图或搜索框选择位置" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { controller.toggleFavorite() }) {
                        Icon(
                            if (controller.isFavorited(controller.target)) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "收藏",
                            tint = if (controller.isFavorited(controller.target)) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f).clickable {
                            controller.setAppString(Keys.INPUT_CRS, controller.crs.next().id)
                        },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                controller.crs.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                controller.target?.let { GeoConvert.formatCoord(it.lat, it.lng, controller.crs) } ?: "--",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    FilledTonalIconButton(
                        onClick = {
                            controller.target?.let { controller.copyText(GeoConvert.formatCoord(it.lat, it.lng, controller.crs)) }
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "复制", modifier = Modifier.size(18.dp))
                    }
                }

                Button(
                    onClick = { controller.togglePointSpoof() },
                    shape = RoundedCornerShape(14.dp),
                    colors = if (controller.isRunning) {
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.surface)
                    } else {
                        ButtonDefaults.buttonColors()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(if (controller.isRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (controller.isRunning) "停止模拟" else "开始模拟", fontWeight = FontWeight.Bold)
                }
            } else {
                // Route mode content
                val pts = controller.activeRoutePts
                if (controller.isRouteRunning) {
                    val svc = controller.service
                    val prog = if (svc.routeTotal > 0) (svc.routeDone / svc.routeTotal).toFloat().coerceIn(0f, 1f) else 0f
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            controller.routeName.ifBlank { "${controller.routeMode.label}路线" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            String.format("%.1f km/h · %d°", svc.speed * 3.6, svc.bearing.roundToInt()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { prog },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "${if (svc.paused) "路口停顿 · " else ""}${svc.routeDone.roundToInt()} / ${svc.routeTotal.roundToInt()} m",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (svc.curLat != null && svc.curLng != null) {
                            Text(
                                GeoConvert.formatCoord(svc.curLat, svc.curLng, controller.crs),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Button(
                        onClick = { controller.setServiceStarted(false) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Stop, null)
                        Spacer(Modifier.width(6.dp))
                        Text("停止路线模拟", fontWeight = FontWeight.Bold)
                    }
                } else {
                    val dist = GeoConvert.totalDistance(pts)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (pts.size >= 2) (controller.routeName.ifBlank { "${controller.routeMode.label}路线" }) else "尚未绘制路线",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (pts.size >= 2) {
                                    "${pts.size} 个点 · ${GeoConvert.formatDistance(dist)} · ${controller.routeSpeed} km/h · ${controller.routeLoop.label}"
                                } else {
                                    "点击下方「点选」或「手绘」在地图上创建路线"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { controller.enterMapEditor(MapEditorMode.TAP) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(38.dp),
                        ) {
                            Icon(Icons.Rounded.EditLocationAlt, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("点选", fontSize = 13.sp)
                        }
                        FilledTonalButton(
                            onClick = { controller.enterMapEditor(MapEditorMode.DRAW) },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(38.dp),
                        ) {
                            Icon(Icons.Rounded.Draw, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("手绘", fontSize = 13.sp)
                        }
                        FilledTonalButton(
                            onClick = { controller.page = AppPage.ROUTE },
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(38.dp),
                        ) {
                            Icon(Icons.Rounded.Tune, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("设置", fontSize = 13.sp)
                        }
                    }
                    Button(
                        onClick = {
                            if (pts.size >= 2) controller.startRouteSim()
                            else controller.enterMapEditor(MapEditorMode.DRAW)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (pts.size >= 2) "开始路线模拟" else "开始绘制路线", fontWeight = FontWeight.Bold)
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
private fun MapRouteEditorBar(controller: AnyDoorController) {
    val pts = controller.manualPts
    val isDraw = controller.mapEditorMode == MapEditorMode.DRAW
    Surface(
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 10.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    if (isDraw) "单指画线自动解析 · 双指缩放/拖动" else "轻触加点 · 拖动微调 · 轻点圆点删除",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "${pts.size} 点 · ${GeoConvert.formatDistance(GeoConvert.totalDistance(pts))}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.width(126.dp)) {
                    SegmentedButton(
                        selected = !isDraw,
                        onClick = { controller.mapEditorMode = MapEditorMode.TAP },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = {},
                    ) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = "点选", modifier = Modifier.size(16.dp))
                    }
                    SegmentedButton(
                        selected = isDraw,
                        onClick = { controller.mapEditorMode = MapEditorMode.DRAW },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = {},
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = "手绘", modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                FilledTonalIconButton(onClick = { controller.undoManualPoints() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Undo, contentDescription = "撤销", modifier = Modifier.size(18.dp))
                }
                FilledTonalIconButton(onClick = { controller.closeManualLoop() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Loop, contentDescription = "闭合", modifier = Modifier.size(18.dp))
                }
                FilledTonalIconButton(onClick = { controller.clearManualPoints() }, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "清空", modifier = Modifier.size(18.dp))
                }
                Button(
                    onClick = { controller.exitMapEditor(backToRoutePage = false) },
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("完成", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun DpadCard(controller: AnyDoorController) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        shadowElevation = 8.dp,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.width(196.dp),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("方向微调 (${controller.dpadStep}m)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                IconButton(onClick = { controller.dpadVisible = false }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                }
            }
            val dirs = listOf(
                listOf("↖" to 315.0, "↑" to 0.0, "↗" to 45.0),
                listOf("←" to 270.0, null, "→" to 90.0),
                listOf("↙" to 225.0, "↓" to 180.0, "↘" to 135.0),
            )
            dirs.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { cell ->
                        if (cell == null) {
                            Box(modifier = Modifier.weight(1f).height(42.dp), contentAlignment = Alignment.Center) {
                                Text("${controller.dpadStep}m", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp)
                            }
                        } else {
                            FilledTonalButton(
                                onClick = { controller.nudge(cell.second) },
                                contentPadding = PaddingValues(0.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(42.dp),
                            ) { Text(cell.first, fontSize = 18.sp) }
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(1, 5, 20, 100).forEach { step ->
                    val on = controller.dpadStep == step
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f).height(28.dp).clickable { controller.dpadStep = step },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                "${step}m",
                                fontSize = 11.sp,
                                color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
