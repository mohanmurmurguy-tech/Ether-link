package com.example.core.designsystem

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

data class EtherLinkStatusColors(
    val connected: Color,
    val connectedContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val error: Color,
    val errorContainer: Color
)

val LocalEtherLinkStatusColors = staticCompositionLocalOf {
    EtherLinkStatusColors(
        connected = StatusConnected,
        connectedContainer = StatusConnectedContainer,
        warning = StatusWarning,
        warningContainer = StatusWarningContainer,
        error = StatusError,
        errorContainer = StatusErrorContainer
    )
}

private val EtherLinkDarkStatusColors = EtherLinkStatusColors(
    connected = StatusConnected,
    connectedContainer = StatusConnectedContainer,
    warning = StatusWarning,
    warningContainer = StatusWarningContainer,
    error = StatusError,
    errorContainer = StatusErrorContainer
)

private val EtherLinkLightStatusColors = EtherLinkStatusColors(
    connected = LightConnected,
    connectedContainer = LightConnectedContainer,
    warning = LightWarning,
    warningContainer = LightWarningContainer,
    error = LightError,
    errorContainer = LightErrorContainer
)

private val EtherLinkDarkColorScheme = darkColorScheme(
    primary = CyanElectric,
    onPrimary = NavyVoid,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanSoft,
    secondary = BlueCobalt,
    onSecondary = TextPrimary,
    secondaryContainer = BlueContainer,
    onSecondaryContainer = BlueSoft,
    tertiary = StatusConnected,
    onTertiary = NavyVoid,
    tertiaryContainer = StatusConnectedContainer,
    onTertiaryContainer = StatusConnected,
    background = NavyVoid,
    onBackground = TextPrimary,
    surface = NavySurface,
    onSurface = TextPrimary,
    surfaceVariant = NavySurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = NavyVoid,
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavySurfaceVariant,
    surfaceContainerHigh = NavySurfaceHigh,
    surfaceContainerHighest = NavySurfaceHighest,
    outline = NavyBorder,
    outlineVariant = NavyBorderBright,
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError
)

private val EtherLinkLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = Color(0xFF002A34),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = Color(0xFF0B2569),
    tertiary = LightConnected,
    onTertiary = Color.White,
    tertiaryContainer = LightConnectedContainer,
    onTertiaryContainer = Color(0xFF023820),
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = Color(0xFFFAFBFD),
    surfaceContainer = LightSurfaceVariant,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightBorder,
    outlineVariant = LightBorderBright,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = Color(0xFF5E0820)
)

@Composable
fun EtherLinkTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EtherLinkDarkColorScheme else EtherLinkLightColorScheme
    val statusColors = if (darkTheme) EtherLinkDarkStatusColors else EtherLinkLightStatusColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalEtherLinkStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EtherLinkTypography,
            shapes = EtherLinkShapes,
            content = content
        )
    }
}
