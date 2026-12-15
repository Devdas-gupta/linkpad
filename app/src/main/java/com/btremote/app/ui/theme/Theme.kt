package com.btremote.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Immutable
data class SynthPalette(
    val isDark: Boolean,
    val glassFill: Color,
    val glassBorder: Color,
    val glassTopSheen: Color,
    val glassBottomSheen: Color,
    val touchpadStart: Color,
    val touchpadEnd: Color,
    val violet: Color,
    val cyan: Color,
    val pink: Color,
    val green: Color,
    val amber: Color,
    val error: Color,
    val onboardingTop: Color,
    val onboardingBottom: Color
)

private val DarkSynthPalette = SynthPalette(
    isDark = true,
    glassFill = GlassDark,
    glassBorder = GlassBorderDark,
    glassTopSheen = GlassGradientTop,
    glassBottomSheen = GlassGradientBottom,
    touchpadStart = TouchpadGradientStart,
    touchpadEnd = TouchpadGradientEnd,
    violet = GlowPrimary,
    cyan = GlowCyan,
    pink = GlowPink,
    green = NeonGreen,
    amber = SynthAmber,
    error = ErrorRed,
    onboardingTop = Color(0xFF0A0418),
    onboardingBottom = BackgroundDark
)

private val LightSynthPalette = SynthPalette(
    isDark = false,
    glassFill = GlassLight,
    glassBorder = GlassBorderLight,
    glassTopSheen = GlassGradientTopLight,
    glassBottomSheen = GlassGradientBottomLight,
    touchpadStart = TouchpadGradientStartLight,
    touchpadEnd = TouchpadGradientEndLight,
    violet = PrimaryBlueLight,
    cyan = CyanLight,
    pink = PinkLight,
    green = GreenLight,
    amber = AmberLight,
    error = ErrorRedLight,
    onboardingTop = Color(0xFFF4F7FC),
    onboardingBottom = Color(0xFFE6EEF9)
)

val LocalSynthPalette = staticCompositionLocalOf { DarkSynthPalette }
val LocalHapticsEnabled = staticCompositionLocalOf { true }

val MaterialTheme.synth: SynthPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalSynthPalette.current

val DarkScheme = darkColorScheme(
    primary            = GlowPrimary,
    onPrimary          = Color.White,
    primaryContainer   = SurfaceVariantDark,
    onPrimaryContainer = TextPrimary,
    secondary          = GlowCyan,
    onSecondary        = BackgroundDark,
    tertiary           = GlowPink,
    onTertiary         = Color.White,
    background         = BackgroundDark,
    onBackground       = TextPrimary,
    surface            = SurfaceDark,
    onSurface          = TextPrimary,
    surfaceVariant     = SurfaceVariantDark,
    onSurfaceVariant   = TextSecondary,
    outline            = DividerDark,
    error              = ErrorRed,
    onError            = Color.White
)

private val LightScheme = lightColorScheme(
    primary            = PrimaryBlueLight,
    onPrimary          = Color.White,
    primaryContainer   = SurfaceVariantLight,
    onPrimaryContainer = TextPrimaryLight,
    secondary          = CyanLight,
    onSecondary        = Color.White,
    tertiary           = PinkLight,
    onTertiary         = Color.White,
    background         = BackgroundLight,
    onBackground       = TextPrimaryLight,
    surface            = SurfaceLight,
    onSurface          = TextPrimaryLight,
    surfaceVariant     = SurfaceVariantLight,
    onSurfaceVariant   = TextSecondaryLight,
    outline            = DividerColorLight,
    error              = ErrorRedLight,
    onError            = Color.White
)

@Composable
fun BTRemoteTheme(
    themeMode: String = "system",
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        "light" -> false
        "dark"  -> true
        else    -> systemDark
    }
    val colorScheme = if (useDark) DarkScheme else LightScheme
    val synthPalette = if (useDark) DarkSynthPalette else LightSynthPalette

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars     = !useDark
                isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    CompositionLocalProvider(
        LocalSynthPalette provides synthPalette,
        LocalHapticsEnabled provides hapticsEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography  = AppTypography,
            content     = content
        )
    }
}
