package io.github.zhaoyuxiangyyds_lab.anydoor.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val BrandPink = Color(0xFFFF4D8D)
val BrandPinkDark = Color(0xFFFF7AA6)

private val LightColors = lightColorScheme(
    primary = BrandPink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E4),
    onPrimaryContainer = Color(0xFF3E001B),
    secondary = Color(0xFF3B82F6),
    onSecondary = Color.White,
    background = Color(0xFFF4F5F8),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1F2F6),
    onSurface = Color(0xFF1B1D23),
    onSurfaceVariant = Color(0xFF6B7280),
    error = Color(0xFFDC2626),
)

private val DarkColors = darkColorScheme(
    primary = BrandPinkDark,
    onPrimary = Color(0xFF4A0020),
    primaryContainer = Color(0xFF6B1037),
    onPrimaryContainer = Color(0xFFFFD9E4),
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0A1F44),
    background = Color(0xFF121318),
    surface = Color(0xFF1C1E26),
    surfaceVariant = Color(0xFF282B36),
    onSurface = Color(0xFFF1F2F6),
    onSurfaceVariant = Color(0xFF9AA0AE),
    error = Color(0xFFF87171),
)

@Composable
fun AnyDoorTheme(
    themeMode: String = "auto",
    useDynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val scheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = scheme,
        content = content,
    )
}
