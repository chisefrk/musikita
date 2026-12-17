package com.metrolist.shared.ui.theme

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.metrolist.shared.ui.haptics.MetrolistHapticsProvider

private val LightColors =
    lightColorScheme(
        primary = Color(0xFF4A7A12),
        onPrimary = Color.White,
        secondary = Color(0xFF5C8A1E),
        onSecondary = Color.White,
        background = Color(0xFFF4F4EE),
        onBackground = Color(0xFF1D2018),
        surface = Color(0xFFF7F7F0),
        onSurface = Color(0xFF1D2018),
        error = Color(0xFFB00020),
        onError = Color.White,
    )

private val DarkColors =
    darkColorScheme(
        primary = MusikitaClay.Accent,
        onPrimary = MusikitaClay.OnLime,
        secondary = MusikitaClay.LimeDark,
        onSecondary = MusikitaClay.OnLime,
        background = Color(0xFF101010),
        onBackground = Color(0xFFF2F2ED),
        surface = MusikitaClay.ClayBottom,
        onSurface = Color(0xFFF2F2ED),
        error = Color(0xFFCF6679),
        onError = Color.Black,
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MetrolistTheme(
    useDarkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = if (useDarkTheme) DarkColors else LightColors

    val motionScheme = remember { MotionScheme.expressive() }
    MaterialExpressiveTheme(
        colorScheme = animateColorScheme(colors, motionScheme),
        motionScheme = motionScheme,
        typography = Typography(),
        content = { MetrolistHapticsProvider(content) },
    )
}
