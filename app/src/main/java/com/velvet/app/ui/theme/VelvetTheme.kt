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
        displayName = "Psychick Void",
        subtitle = "OLED #000 + Osso + Oxblood",
        accent = Color(0xFFDC2626),
        accentSoft = Color(0xFFECEAE4),
        accentGlow = Color(0xFF3F0B0B),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF080809),
        glassFill = Color(0xDE080809),
        glassFillStrong = Color(0xF00F0F11),
        glassBorder = Color(0x22ECEAE4),
        glassBorderFocused = Color(0xE6ECEAE4),
        onAccent = Color(0xFFECEAE4),
        badgeSuccess = Color(0xFF86EFAC),
        badgeWarning = Color(0xFFD6B97A),
        badgeError = Color(0xFFEF4444),
    ),
    OBSIDIAN_MONO(
        id = "obsidian_mono",
        displayName = "Filth Monochrome",
        subtitle = "Brutalismo Puro · Preto & Osso",
        accent = Color(0xFFECEAE4),
        accentSoft = Color(0xFFC8C5BC),
        accentGlow = Color(0xFF222224),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF090909),
        glassFill = Color(0xDE090909),
        glassFillStrong = Color(0xF0121212),
        glassBorder = Color(0x24ECEAE4),
        glassBorderFocused = Color(0xF5FFFFFF),
        onAccent = Color(0xFF000000),
        badgeSuccess = Color(0xFFD4D4D8),
        badgeWarning = Color(0xFFA1A1AA),
        badgeError = Color(0xFFF87171),
    ),
    EMERALD_VELVET(
        id = "emerald_velvet",
        displayName = "Apocalyptic Folio",
        subtitle = "Neofolk · Preto & Ouro Antigo",
        accent = Color(0xFFC4A46C),
        accentSoft = Color(0xFFE5D5B5),
        accentGlow = Color(0xFF332814),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF0A0907),
        glassFill = Color(0xDE090806),
        glassFillStrong = Color(0xF012100C),
        glassBorder = Color(0x26E5D5B5),
        glassBorderFocused = Color(0xE6E5D5B5),
        onAccent = Color(0xFF000000),
        badgeSuccess = Color(0xFF86EFAC),
        badgeWarning = Color(0xFFE5D5B5),
        badgeError = Color(0xFFDC2626),
    ),
    CRIMSON_NOIR(
        id = "crimson_noir",
        displayName = "Feedbacker",
        subtitle = "Noise · Preto & Carmesim",
        accent = Color(0xFFE11D48),
        accentSoft = Color(0xFFFDA4AF),
        accentGlow = Color(0xFF4C0519),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF0A0607),
        glassFill = Color(0xDE0A0607),
        glassFillStrong = Color(0xF0140B0E),
        glassBorder = Color(0x22FFFFFF),
        glassBorderFocused = Color(0xE6FDA4AF),
        onAccent = Color(0xFFFFFFFF),
        badgeSuccess = Color(0xFF86EFAC),
        badgeWarning = Color(0xFFFBBF24),
        badgeError = Color(0xFFFB7185),
    ),
    ARCTIC_GLASS(
        id = "arctic_glass",
        displayName = "Industrial Steel",
        subtitle = "Fábrica Fria · Aço & Cinza",
        accent = Color(0xFF94A3B8),
        accentSoft = Color(0xFFCBD5E1),
        accentGlow = Color(0xFF1E293B),
        background = Color(0xFF000000),
        surfaceElevated = Color(0xFF07090B),
        glassFill = Color(0xDE080A0C),
        glassFillStrong = Color(0xF0101418),
        glassBorder = Color(0x24CBD5E1),
        glassBorderFocused = Color(0xE6E2E8F0),
        onAccent = Color(0xFF000000),
        badgeSuccess = Color(0xFF86EFAC),
        badgeWarning = Color(0xFFCBD5E1),
        badgeError = Color(0xFFEF4444),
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
    val hairline: Color = Color(0x1AECEAE4),
    val textPrimary: Color = Color(0xFFECEAE4),
    val textSecondary: Color = Color(0xFF96948E),
    val textMuted: Color = Color(0xFF5D5B56),
    val badgeSuccess: Color,
    val badgeWarning: Color,
    val badgeError: Color,
)

@Immutable
data class VelvetAppearanceConfig(
    val enableScanlines: Boolean = true,
    val showPosterRatings: Boolean = true,
)

val LocalVelvetPalette = staticCompositionLocalOf {
    VelvetThemePreset.VELVET_OLED.toPalette()
}

val LocalVelvetAppearance = staticCompositionLocalOf {
    VelvetAppearanceConfig()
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
    appearance: VelvetAppearanceConfig = VelvetAppearanceConfig(),
    content: @Composable () -> Unit,
) {
    val animSpec = tween<Color>(durationMillis = 260)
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
        surfaceVariant = Color(0xFF101012),
        onSurfaceVariant = palette.textSecondary,
        outline = glassBorder,
        error = preset.badgeError,
        onError = Color.Black,
    )

    CompositionLocalProvider(
        LocalVelvetPalette provides palette,
        LocalVelvetAppearance provides appearance,
    ) {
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
