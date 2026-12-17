package io.github.zhaoyuxiangyyds_lab.anydoor

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.AboutScreen
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.AnyDoorTheme
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.AppPage
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.EnvScreen
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.HomeScreen
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.MapEditorMode
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.PlacesListScreen
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.PrivacyScreen
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.RouteScreen
import io.github.zhaoyuxiangyyds_lab.anydoor.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    private var controller by mutableStateOf<AnyDoorController?>(null)
    private var initReady by mutableStateOf(false)
    private var initError by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val ctrl = controller
            AnyDoorTheme(themeMode = ctrl?.themeMode ?: "auto") {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when {
                        initError != null -> InitErrorView(initError!!) { beginInit() }
                        !initReady || ctrl == null -> InitLoadingView()
                        else -> AnyDoorRoot(ctrl)
                    }
                }
            }
        }
        beginInit()
    }

    private fun beginInit() {
        initError = null
        initReady = false
        Thread({
            try {
                LegacyPrefsMigration.migrate(this)
                Config.ensureDefaults(this)
                if (!SpoofService.isRunning()) {
                    Config.commit(Config.config(this).edit().putBoolean(Keys.STARTED, false))
                }
                Config.mirror()
                runOnUiThread {
                    if (isFinishing || isDestroyed) return@runOnUiThread
                    val c = AnyDoorController(this)
                    c.init()
                    controller = c
                    initReady = true
                    requestRuntimePerms()
                }
            } catch (e: Throwable) {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) initError = e.message ?: e.toString()
                }
            }
        }, "anydoor-init").start()
    }

    private fun requestRuntimePerms() {
        val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= 33) perms.add(Manifest.permission.POST_NOTIFICATIONS)
        val missing = perms.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isNotEmpty()) requestPermissions(missing.toTypedArray(), 1)
    }

    override fun onResume() {
        super.onResume()
        controller?.onResume()
    }

    override fun onDestroy() {
        controller?.destroy()
        controller = null
        super.onDestroy()
    }
}

@Composable
private fun InitLoadingView() {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator()
        Spacer(Modifier.height(16.dp))
        Text("正在初始化配置…", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InitErrorView(error: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("初始化未完成", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Text(error, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRetry) { Text("重试") }
    }
}

@Composable
private fun AnyDoorRoot(controller: AnyDoorController) {
    BackHandler(enabled = controller.page != AppPage.HOME || controller.mapEditorMode != MapEditorMode.NONE || controller.searchOpen) {
        when {
            controller.searchOpen -> controller.searchOpen = false
            controller.mapEditorMode != MapEditorMode.NONE -> controller.exitMapEditor(backToRoutePage = false)
            controller.page != AppPage.HOME -> controller.page = AppPage.HOME
        }
    }

    // Keep HomeScreen & NativeMapView permanently mounted so switching pages never reloads the map.
    Box(modifier = Modifier.fillMaxSize()) {
        HomeScreen(controller)

        AnimatedContent(
            targetState = controller.page,
            transitionSpec = {
                val enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } +
                    fadeIn(tween(200))
                val exit = slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 4 } +
                    fadeOut(tween(180))
                if (targetState == AppPage.HOME) {
                    fadeIn(tween(160)) togetherWith exit
                } else {
                    enter togetherWith fadeOut(tween(160))
                }
            },
            label = "page-transition",
        ) { targetPage ->
            when (targetPage) {
                AppPage.HOME -> Unit
                AppPage.ROUTE -> RouteScreen(controller)
                AppPage.FAVORITES -> PlacesListScreen(
                    title = "收藏夹",
                    items = controller.favorites,
                    emptyText = "还没有收藏，在首页点书签图标即可收藏",
                    controller = controller,
                    onAddCurrent = { controller.toggleFavorite() },
                    onRemove = { controller.removeFavorite(it) },
                )
                AppPage.HISTORY -> PlacesListScreen(
                    title = "历史记录",
                    items = controller.history,
                    emptyText = "暂无历史记录",
                    controller = controller,
                    onClearAll = { controller.clearHistory() },
                )
                AppPage.PRIVACY -> PrivacyScreen(controller)
                AppPage.SETTINGS -> SettingsScreen(controller)
                AppPage.ENV -> EnvScreen(controller)
                AppPage.ABOUT -> AboutScreen(controller)
            }
        }
    }
}
