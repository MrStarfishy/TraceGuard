package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

data class SemanticColors(
    val protected: Color,
    val protectedContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color
)

val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        protected = ShieldEmerald,
        protectedContainer = ShieldEmeraldContainerDark,
        warning = AlertAmber,
        warningContainer = AlertAmberContainerDark,
        danger = AlertCoral,
        dangerContainer = AlertCoralContainerDark,
        info = CobaltPrimary,
        infoContainer = CobaltContainerDark
    )
}

private val TraceGuardDarkScheme = darkColorScheme(
    primary = ShieldEmerald,
    onPrimary = Color(0xFF04261D),
    primaryContainer = ShieldEmeraldContainerDark,
    onPrimaryContainer = Color(0xFF8FF5D8),
    secondary = CobaltPrimary,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = CobaltContainerDark,
    onSecondaryContainer = Color(0xFFBFDBFE),
    tertiary = AlertAmber,
    onTertiary = Color(0xFF2B1C00),
    tertiaryContainer = AlertAmberContainerDark,
    onTertiaryContainer = Color(0xFFFDE68A),
    error = AlertCoral,
    onError = Color(0xFF3F0709),
    errorContainer = AlertCoralContainerDark,
    onErrorContainer = Color(0xFFFECACA),
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = ObsidianTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    surfaceContainerHighest = Color(0xFF2B3D60),
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant
)

private val TraceGuardLightScheme = lightColorScheme(
    primary = ShieldEmeraldDark,
    onPrimary = Color.White,
    primaryContainer = ShieldEmeraldContainerLight,
    onPrimaryContainer = Color(0xFF023E30),
    secondary = CobaltPrimaryLight,
    onSecondary = Color.White,
    secondaryContainer = CobaltContainerLight,
    onSecondaryContainer = Color(0xFF1E3A8A),
    tertiary = AlertAmberLight,
    onTertiary = Color.White,
    tertiaryContainer = AlertAmberContainerLight,
    onTertiaryContainer = Color(0xFF78350F),
    error = AlertCoralLight,
    onError = Color.White,
    errorContainer = AlertCoralContainerLight,
    onErrorContainer = Color(0xFF7F1D1D),
    background = PorcelainBg,
    onBackground = PorcelainTextPrimary,
    surface = PorcelainSurface,
    onSurface = PorcelainTextPrimary,
    surfaceVariant = PorcelainSurfaceHigh,
    onSurfaceVariant = PorcelainTextSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PorcelainSurface,
    surfaceContainer = PorcelainSurfaceHigh,
    surfaceContainerHigh = PorcelainSurfaceHighest,
    surfaceContainerHighest = Color(0xFFD2DCEB),
    outline = PorcelainOutline,
    outlineVariant = PorcelainOutlineVariant
)

private val TraceGuardShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TraceGuardTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) TraceGuardDarkScheme else TraceGuardLightScheme
    val semanticColors = if (darkTheme) {
        SemanticColors(
            protected = ShieldEmerald,
            protectedContainer = ShieldEmeraldContainerDark,
            warning = AlertAmber,
            warningContainer = AlertAmberContainerDark,
            danger = AlertCoral,
            dangerContainer = AlertCoralContainerDark,
            info = CobaltPrimary,
            infoContainer = CobaltContainerDark
        )
    } else {
        SemanticColors(
            protected = ShieldEmeraldDark,
            protectedContainer = ShieldEmeraldContainerLight,
            warning = AlertAmberLight,
            warningContainer = AlertAmberContainerLight,
            danger = AlertCoralLight,
            dangerContainer = AlertCoralContainerLight,
            info = CobaltPrimaryLight,
            infoContainer = CobaltContainerLight
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TraceGuardTypography,
            shapes = TraceGuardShapes,
            content = content
        )
    }
}

val MaterialTheme.semantic: SemanticColors
    @Composable
    get() = LocalSemanticColors.current
