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

data class EtherLinkGlassTokens(
    val isDark: Boolean,
    val ambientTop: Color,
    val cardRimStart: Color,
    val cardRimEnd: Color,
    val heroBaseStart: Color,
    val heroBaseMid: Color,
    val heroBaseEnd: Color,
    val heroBlobBright: Color,
    val heroBlobSoft: Color,
    val heroDeckShadow: Color,
    val squircleBg: Color,
    val squircleRim: Color,
    val dockSurface: Color,
    val dockRimTop: Color,
    val dockRimBottom: Color,
    val dockActiveTop: Color,
    val dockActiveBottom: Color,
    val dockActiveContent: Color,
    val dockInactiveContent: Color,
    val silverArc: Color,
    val gaugeOrbTop: Color,
    val gaugeOrbBottom: Color,
    val coralTop: Color,
    val coralBottom: Color,
    val plusPattern: Color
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

val LocalEtherLinkGlass = staticCompositionLocalOf { DarkGlassTokens }

private val DarkGlassTokens = EtherLinkGlassTokens(
    isDark = true,
    ambientTop = ObsidianAmbientTop,
    cardRimStart = Color.White.copy(alpha = 0.14f),
    cardRimEnd = Color.White.copy(alpha = 0.03f),
    heroBaseStart = Color(0xFF475AC2),
    heroBaseMid = Color(0xFF2B3877),
    heroBaseEnd = Color(0xFF171D38),
    heroBlobBright = Color(0xFF7D92FF).copy(alpha = 0.42f),
    heroBlobSoft = Color(0xFF4F64D4).copy(alpha = 0.30f),
    heroDeckShadow = Color(0xFF1A2246),
    squircleBg = Color(0xFF202744),
    squircleRim = Color.White.copy(alpha = 0.11f),
    dockSurface = Color(0xFF161925).copy(alpha = 0.92f),
    dockRimTop = Color.White.copy(alpha = 0.22f),
    dockRimBottom = Color.White.copy(alpha = 0.06f),
    dockActiveTop = Color.White.copy(alpha = 0.22f),
    dockActiveBottom = Color.White.copy(alpha = 0.07f),
    dockActiveContent = Color(0xFFFFFFFF),
    dockInactiveContent = Color(0xFF8C94AE),
    silverArc = SilverFrost,
    gaugeOrbTop = Color(0xFF5E73E3),
    gaugeOrbBottom = Color(0xFF222C63),
    coralTop = CoralEmberTop,
    coralBottom = CoralEmberBottom,
    plusPattern = Color.White.copy(alpha = 0.20f)
)

private val LightGlassTokens = EtherLinkGlassTokens(
    isDark = false,
    ambientTop = LightAmbientTop,
    cardRimStart = Color(0xFF4559C4).copy(alpha = 0.12f),
    cardRimEnd = Color(0xFF101528).copy(alpha = 0.05f),
    heroBaseStart = Color(0xFF5367D6),
    heroBaseMid = Color(0xFF3648A6),
    heroBaseEnd = Color(0xFF1F2B6B),
    heroBlobBright = Color(0xFF8EA1FF).copy(alpha = 0.45f),
    heroBlobSoft = Color(0xFF5F75E6).copy(alpha = 0.32f),
    heroDeckShadow = Color(0xFF26337A),
    squircleBg = Color(0xFFE7ECFC),
    squircleRim = Color(0xFF4559C4).copy(alpha = 0.14f),
    dockSurface = Color(0xFFFFFFFF).copy(alpha = 0.94f),
    dockRimTop = Color(0xFF4559C4).copy(alpha = 0.16f),
    dockRimBottom = Color(0xFF101528).copy(alpha = 0.08f),
    dockActiveTop = Color(0xFF4559C4).copy(alpha = 0.16f),
    dockActiveBottom = Color(0xFF4559C4).copy(alpha = 0.07f),
    dockActiveContent = Color(0xFF2E3F9C),
    dockInactiveContent = Color(0xFF6B748F),
    silverArc = Color(0xFFFFFFFF),
    gaugeOrbTop = Color(0xFF5D73E6),
    gaugeOrbBottom = Color(0xFF263480),
    coralTop = CoralEmberTop,
    coralBottom = CoralEmberBottom,
    plusPattern = Color.White.copy(alpha = 0.24f)
)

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
    primary = IndigoAurora,
    onPrimary = Color(0xFF0A0F24),
    primaryContainer = IndigoContainer,
    onPrimaryContainer = IndigoSoft,
    secondary = IndigoGlow,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E264A),
    onSecondaryContainer = IndigoSoft,
    tertiary = StatusConnected,
    onTertiary = ObsidianBg,
    tertiaryContainer = StatusConnectedContainer,
    onTertiaryContainer = StatusConnected,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceVariant,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorderBright,
    error = StatusError,
    onError = Color.White,
    errorContainer = StatusErrorContainer,
    onErrorContainer = StatusError
)

private val EtherLinkLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = Color(0xFF132066),
    secondary = LightSecondary,
    onSecondary = Color.White,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = Color(0xFF16236B),
    tertiary = LightConnected,
    onTertiary = Color.White,
    tertiaryContainer = LightConnectedContainer,
    onTertiaryContainer = Color(0xFF033B27),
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
    onErrorContainer = Color(0xFF5E0B1A)
)

@Composable
fun EtherLinkTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EtherLinkDarkColorScheme else EtherLinkLightColorScheme
    val statusColors = if (darkTheme) EtherLinkDarkStatusColors else EtherLinkLightStatusColors
    val glassTokens = if (darkTheme) DarkGlassTokens else LightGlassTokens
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

    CompositionLocalProvider(
        LocalEtherLinkStatusColors provides statusColors,
        LocalEtherLinkGlass provides glassTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EtherLinkTypography,
            shapes = EtherLinkShapes,
            content = content
        )
    }
}
