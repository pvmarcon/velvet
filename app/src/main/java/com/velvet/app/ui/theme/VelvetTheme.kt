package com.velvet.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class VelvetThemePreset(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val accent: Color,
    val accentSoft: Color,
    val accentGlow: Color,
    val background: Color,
    val surfaceElevated: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val glassBorderFocused: Color,
    val onAccent: Color,
    val badgeSuccess: Color,
    val badgeWarning: Color,
    val badgeError: Color,
) {
    VELVET_OLED(
        id = "velvet_oled",
        displayName = "Velvet OLED",
        subtitle = "Preto puro + Índigo Linear",
        accent = Color(0xFF8B5CF6),
        accentSoft = Color(0xFFC4B5FD),
        accentGlow = Color(0xFF3B1D7A),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF09090B),
        glassFill = Color(0xD90A0A0D),
        glassFillStrong = Color(0xEB111116),
        glassBorder = Color(0x1EFFFFFF),
        glassBorderFocused = Color(0xD9FFFFFF),
        onAccent = Color(0xFFFFFFFF),
        badgeSuccess = Color(0xFF34D399),
        badgeWarning = Color(0xFFFBBF24),
        badgeError = Color(0xFFF87171),
    ),
    OBSIDIAN_MONO(
        id = "obsidian_mono",
        displayName = "Obsidian Mono",
        subtitle = "Preto puro + Monocromático Apple",
        accent = Color(0xFFF4F4F5),
        accentSoft = Color(0xFFD4D4D8),
        accentGlow = Color(0xFF27272A),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF09090B),
        glassFill = Color(0xD90A0A0C),
        glassFillStrong = Color(0xEB121215),
        glassBorder = Color(0x1FFFFFFF),
        glassBorderFocused = Color(0xF2FFFFFF),
        onAccent = Color(0xFF000000),
        badgeSuccess = Color(0xFF4ADE80),
        badgeWarning = Color(0xFFFACC15),
        badgeError = Color(0xFFF87171),
    ),
    CRIMSON_NOIR(
        id = "crimson_noir",
        displayName = "Crimson Noir",
        subtitle = "Preto puro + Vinho Cinema",
        accent = Color(0xFFE11D48),
        accentSoft = Color(0xFFFDA4AF),
        accentGlow = Color(0xFF5C0D24),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF0B0809),
        glassFill = Color(0xD90C090A),
        glassFillStrong = Color(0xEB140E10),
        glassBorder = Color(0x1EFFFFFF),
        glassBorderFocused = Color(0xD9FDA4AF),
        onAccent = Color(0xFFFFFFFF),
        badgeSuccess = Color(0xFF34D399),
        badgeWarning = Color(0xFFFBBF24),
        badgeError = Color(0xFFFB7185),
    ),
    ARCTIC_GLASS(
        id = "arctic_glass",
        displayName = "Arctic Glass",
        subtitle = "Preto puro + Azul Safira",
        accent = Color(0xFF38BDF8),
        accentSoft = Color(0xFFBAE6FD),
        accentGlow = Color(0xFF0C3B59),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF070A0D),
        glassFill = Color(0xD9080B0F),
        glassFillStrong = Color(0xEB0E141B),
        glassBorder = Color(0x20BAE6FD),
        glassBorderFocused = Color(0xD97DD3FC),
        onAccent = Color(0xFF00141F),
        badgeSuccess = Color(0xFF34D399),
        badgeWarning = Color(0xFFFBBF24),
        badgeError = Color(0xFFFB7185),
    ),
    EMERALD_VELVET(
        id = "emerald_velvet",
        displayName = "Emerald Velvet",
        subtitle = "Preto puro + Esmeralda",
        accent = Color(0xFF10B981),
        accentSoft = Color(0xFFA7F3D0),
        accentGlow = Color(0xFF063D2D),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF060B09),
        glassFill = Color(0xD9070C0A),
        glassFillStrong = Color(0xEB0D1613),
        glassBorder = Color(0x20A7F3D0),
        glassBorderFocused = Color(0xD96EE7B7),
        onAccent = Color(0xFF001A10),
        badgeSuccess = Color(0xFF34D399),
        badgeWarning = Color(0xFFFBBF24),
        badgeError = Color(0xFFFB7185),
    );

    companion object {
        fun fromId(id: String?): VelvetThemePreset =
            entries.firstOrNull { it.id == id } ?: VELVET_OLED
    }
}

@Immutable
data class VelvetPalette(
    val preset: VelvetThemePreset,
    val background: Color,
    val surfaceElevated: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentGlow: Color,
    val onAccent: Color,
    val glassFill: Color,
    val glassFillStrong: Color,
    val glassBorder: Color,
    val glassBorderFocused: Color,
    val hairline: Color = Color(0x17FFFFFF),
    val textPrimary: Color = Color(0xFFF5F5F7),
    val textSecondary: Color = Color(0xFF8E8E93),
    val textMuted: Color = Color(0xFF5A5A60),
    val badgeSuccess: Color,
    val badgeWarning: Color,
    val badgeError: Color,
)

val LocalVelvetPalette = staticCompositionLocalOf {
    VelvetThemePreset.VELVET_OLED.toPalette()
}

fun VelvetThemePreset.toPalette(): VelvetPalette = VelvetPalette(
    preset = this,
    background = background,
    surfaceElevated = surfaceElevated,
    accent = accent,
    accentSoft = accentSoft,
    accentGlow = accentGlow,
    onAccent = onAccent,
    glassFill = glassFill,
    glassFillStrong = glassFillStrong,
    glassBorder = glassBorder,
    glassBorderFocused = glassBorderFocused,
    badgeSuccess = badgeSuccess,
    badgeWarning = badgeWarning,
    badgeError = badgeError,
)

@Composable
fun VelvetTheme(
    preset: VelvetThemePreset = VelvetThemePreset.VELVET_OLED,
    content: @Composable () -> Unit,
) {
    val animSpec = tween<Color>(durationMillis = 280)
    val accent = animateColorAsState(preset.accent, animSpec, label = "accent").value
    val accentSoft = animateColorAsState(preset.accentSoft, animSpec, label = "accentSoft").value
    val accentGlow = animateColorAsState(preset.accentGlow, animSpec, label = "accentGlow").value
    val background = animateColorAsState(preset.background, animSpec, label = "background").value
    val surfaceElevated = animateColorAsState(preset.surfaceElevated, animSpec, label = "surfaceElevated").value
    val glassFill = animateColorAsState(preset.glassFill, animSpec, label = "glassFill").value
    val glassFillStrong = animateColorAsState(preset.glassFillStrong, animSpec, label = "glassFillStrong").value
    val glassBorder = animateColorAsState(preset.glassBorder, animSpec, label = "glassBorder").value
    val glassBorderFocused = animateColorAsState(preset.glassBorderFocused, animSpec, label = "glassBorderFocused").value

    val palette = VelvetPalette(
        preset = preset,
        background = background,
        surfaceElevated = surfaceElevated,
        accent = accent,
        accentSoft = accentSoft,
        accentGlow = accentGlow,
        onAccent = preset.onAccent,
        glassFill = glassFill,
        glassFillStrong = glassFillStrong,
        glassBorder = glassBorder,
        glassBorderFocused = glassBorderFocused,
        badgeSuccess = preset.badgeSuccess,
        badgeWarning = preset.badgeWarning,
        badgeError = preset.badgeError,
    )

    val colorScheme = darkColorScheme(
        primary = accent,
        onPrimary = preset.onAccent,
        secondary = accentSoft,
        onSecondary = Color.Black,
        tertiary = accentGlow,
        background = background,
        onBackground = palette.textPrimary,
        surface = surfaceElevated,
        onSurface = palette.textPrimary,
        surfaceVariant = Color(0xFF111114),
        onSurfaceVariant = palette.textSecondary,
        outline = glassBorder,
        error = preset.badgeError,
        onError = Color.Black,
    )

    CompositionLocalProvider(LocalVelvetPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VelvetTypography,
            content = content,
        )
    }
}

object VelvetColors {
    val current: VelvetPalette
        @Composable get() = LocalVelvetPalette.current
}
