package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.AccentPreset
import com.example.data.model.AppThemeMode

@Immutable
data class GlassConfig(
    val isDark: Boolean = true,
    val transparency: Float = 0.78f,
    val accentColor: Color = Color(0xFF0A84FF),
    val accentHex: String = "#0A84FF",
    val cardFill: Color = GlassDarkFill.copy(alpha = 0.78f),
    val cardRimTop: Color = GlassDarkRimTop,
    val cardRimBottom: Color = GlassDarkRimBottom
)

val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

private val StudioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HTMLStudioTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.OCEAN_BLUE,
    glassTransparency: Float = 0.78f,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }
    val accent = Color(accentPreset.colorLong)

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFE0F2FE),
            secondary = Color(0xFF38BDF8),
            onSecondary = Color(0xFF062033),
            secondaryContainer = Color(0xFF1E293B),
            onSecondaryContainer = InkDarkPrimary,
            tertiary = Color(0xFFA78BFA),
            background = ObsidianCanvas,
            onBackground = InkDarkPrimary,
            surface = ObsidianSurface,
            onSurface = InkDarkPrimary,
            surfaceVariant = ObsidianElevated,
            onSurfaceVariant = InkDarkSecondary,
            outline = Color.White.copy(alpha = 0.14f),
            outlineVariant = Color.White.copy(alpha = 0.08f),
            error = StatusError,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.14f),
            onPrimaryContainer = InkLightPrimary,
            secondary = Color(0xFF0284C7),
            onSecondary = Color.White,
            secondaryContainer = Color(0xFFE2E8F0),
            onSecondaryContainer = InkLightPrimary,
            tertiary = Color(0xFF7C3AED),
            background = PearlCanvas,
            onBackground = InkLightPrimary,
            surface = PearlSurface,
            onSurface = InkLightPrimary,
            surfaceVariant = PearlElevated,
            onSurfaceVariant = InkLightSecondary,
            outline = Color(0xFF0F172A).copy(alpha = 0.12f),
            outlineVariant = Color(0xFF0F172A).copy(alpha = 0.06f),
            error = StatusError,
            onError = Color.White
        )
    }

    val safeAlpha = glassTransparency.coerceIn(0.50f, 0.96f)
    val glassConfig = GlassConfig(
        isDark = useDark,
        transparency = safeAlpha,
        accentColor = accent,
        accentHex = accentPreset.hex,
        cardFill = if (useDark) GlassDarkFill.copy(alpha = safeAlpha) else GlassLightFill.copy(alpha = safeAlpha),
        cardRimTop = if (useDark) GlassDarkRimTop else GlassLightRimTop,
        cardRimBottom = if (useDark) GlassDarkRimBottom else GlassLightRimBottom
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    CompositionLocalProvider(LocalGlassConfig provides glassConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = StudioShapes,
            content = content
        )
    }
}

/**
 * Forces a crisp, high-contrast Pure Light Material 3 theme (retaining the user's accent color)
 * for the IDE workspace, File Explorer bottom sheet, overflow menus, and all IDE dialogs.
 */
@Composable
fun PureLightIdeTheme(content: @Composable () -> Unit) {
    val currentGlass = LocalGlassConfig.current
    val accent = currentGlass.accentColor
    val lightScheme = lightColorScheme(
        primary = accent,
        onPrimary = Color.White,
        primaryContainer = accent.copy(alpha = 0.14f),
        onPrimaryContainer = Color(0xFF0F172A),
        secondary = Color(0xFF0284C7),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE2E8F0),
        onSecondaryContainer = Color(0xFF0F172A),
        tertiary = Color(0xFF7C3AED),
        background = Color.White,
        onBackground = Color(0xFF0F172A),
        surface = Color.White,
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFF1F5F9),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFFCBD5E1),
        outlineVariant = Color(0xFFE2E8F0),
        error = StatusError,
        onError = Color.White
    )
    val lightGlass = currentGlass.copy(
        isDark = false,
        cardFill = Color(0xFFF8FAFC),
        cardRimTop = Color(0xFFE2E8F0),
        cardRimBottom = Color(0xFFCBD5E1)
    )
    val view = LocalView.current
    if (!view.isInEditMode) {
        androidx.compose.runtime.DisposableEffect(view, currentGlass.isDark) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = true
            controller?.isAppearanceLightNavigationBars = true
            onDispose {
                controller?.isAppearanceLightStatusBars = !currentGlass.isDark
                controller?.isAppearanceLightNavigationBars = !currentGlass.isDark
            }
        }
    }
    CompositionLocalProvider(LocalGlassConfig provides lightGlass) {
        MaterialTheme(
            colorScheme = lightScheme,
            typography = Typography,
            shapes = StudioShapes,
            content = content
        )
    }
}
