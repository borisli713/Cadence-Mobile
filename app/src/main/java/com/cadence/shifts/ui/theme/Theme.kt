package com.cadence.shifts.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class CadencePalette(
    val isDark: Boolean,
    val canvas: Color,
    val canvasAlt: Color,
    val surface: Color,
    val surfaceSubtle: Color,
    val surfaceMuted: Color,
    val hairline: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val brandAccent: Color,
    val brandAccentStrong: Color,
    val actionPrimaryBg: Color,
    val actionPrimaryFg: Color,
    val infoBg: Color,
    val infoFg: Color,
    val successBg: Color,
    val successFg: Color,
    val warningBg: Color,
    val warningFg: Color,
    val dangerBg: Color,
    val dangerFg: Color,
    val violetBg: Color,
    val violetFg: Color,
    val indigoBg: Color,
    val indigoFg: Color,
    val cyanBg: Color,
    val cyanFg: Color,
    val navContainer: Color,
    val navSelectedBg: Color,
    val navSelectedFg: Color,
    val navUnselectedFg: Color,
    val ambientGlowTop: Color,
    val ambientGlowBottom: Color
)

private val LightCadencePalette = CadencePalette(
    isDark = false,
    canvas = CadenceCanvas,
    canvasAlt = Slate50,
    surface = PureWhite,
    surfaceSubtle = Slate50,
    surfaceMuted = Slate100,
    hairline = CadenceHairline,
    borderStrong = Slate200,
    textPrimary = Slate900,
    textSecondary = Slate600,
    textMuted = Slate500,
    brandAccent = Blue600,
    brandAccentStrong = Blue700,
    actionPrimaryBg = Slate900,
    actionPrimaryFg = PureWhite,
    infoBg = Blue50,
    infoFg = Blue700,
    successBg = Emerald50,
    successFg = Emerald700,
    warningBg = Amber50,
    warningFg = Amber700,
    dangerBg = Rose50,
    dangerFg = Rose700,
    violetBg = Violet50,
    violetFg = Violet700,
    indigoBg = Indigo50,
    indigoFg = Indigo700,
    cyanBg = Cyan50,
    cyanFg = Cyan500,
    navContainer = PureWhite,
    navSelectedBg = Blue50,
    navSelectedFg = Blue700,
    navUnselectedFg = Slate500,
    ambientGlowTop = Blue100.copy(alpha = 0.42f),
    ambientGlowBottom = Cyan50.copy(alpha = 0.7f)
)

private val DarkCadencePalette = CadencePalette(
    isDark = true,
    canvas = DarkCanvas,
    canvasAlt = DarkCanvasAlt,
    surface = DarkSurface,
    surfaceSubtle = DarkSurfaceSubtle,
    surfaceMuted = DarkSurfaceMuted,
    hairline = DarkHairline,
    borderStrong = DarkBorderStrong,
    textPrimary = Slate50,
    textSecondary = Slate300,
    textMuted = Slate400,
    brandAccent = Blue400,
    brandAccentStrong = Blue300,
    actionPrimaryBg = Blue500,
    actionPrimaryFg = PureWhite,
    infoBg = DarkInfoBg.copy(alpha = 0.65f),
    infoFg = Blue300,
    successBg = DarkSuccessBg.copy(alpha = 0.55f),
    successFg = Emerald300,
    warningBg = DarkWarningBg.copy(alpha = 0.55f),
    warningFg = Amber300,
    dangerBg = DarkDangerBg.copy(alpha = 0.55f),
    dangerFg = Rose300,
    violetBg = DarkVioletBg.copy(alpha = 0.55f),
    violetFg = Violet300,
    indigoBg = DarkIndigoBg.copy(alpha = 0.60f),
    indigoFg = Indigo300,
    cyanBg = DarkCyanBg.copy(alpha = 0.55f),
    cyanFg = Cyan300,
    navContainer = DarkCanvasAlt,
    navSelectedBg = DarkInfoBg.copy(alpha = 0.72f),
    navSelectedFg = Blue300,
    navUnselectedFg = Slate400,
    ambientGlowTop = Blue700.copy(alpha = 0.24f),
    ambientGlowBottom = Cyan500.copy(alpha = 0.14f)
)

val LocalCadenceColors = staticCompositionLocalOf { LightCadencePalette }

val MaterialTheme.cadenceColors: CadencePalette
    @Composable
    @ReadOnlyComposable
    get() = LocalCadenceColors.current

private val LightColorScheme = lightColorScheme(
    primary = Blue600,
    onPrimary = PureWhite,
    primaryContainer = Blue50,
    onPrimaryContainer = Blue700,
    secondary = Slate900,
    onSecondary = PureWhite,
    secondaryContainer = Slate100,
    onSecondaryContainer = Slate800,
    tertiary = Emerald600,
    onTertiary = PureWhite,
    tertiaryContainer = Emerald50,
    onTertiaryContainer = Emerald700,
    background = CadenceCanvas,
    onBackground = Slate900,
    surface = PureWhite,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate600,
    surfaceContainerHigh = PureWhite,
    surfaceContainer = Slate50,
    outline = CadenceHairline,
    outlineVariant = Slate300,
    error = Rose600,
    onError = PureWhite,
    errorContainer = Rose50,
    onErrorContainer = Rose700
)

private val DarkColorScheme = darkColorScheme(
    primary = Blue500,
    onPrimary = PureWhite,
    primaryContainer = DarkInfoBg,
    onPrimaryContainer = Blue100,
    secondary = Slate200,
    onSecondary = Slate900,
    secondaryContainer = DarkSurfaceMuted,
    onSecondaryContainer = Slate200,
    tertiary = Emerald600,
    onTertiary = PureWhite,
    tertiaryContainer = DarkSuccessBg,
    onTertiaryContainer = Emerald100,
    background = DarkCanvas,
    onBackground = Slate50,
    surface = DarkSurface,
    onSurface = Slate50,
    surfaceVariant = DarkSurfaceMuted,
    onSurfaceVariant = Slate300,
    surfaceContainerHigh = DarkSurfaceSubtle,
    surfaceContainer = DarkSurface,
    outline = DarkBorderStrong,
    outlineVariant = DarkHairline,
    error = Rose600,
    onError = PureWhite,
    errorContainer = DarkDangerBg,
    onErrorContainer = Rose100
)

val CadenceShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CadenceTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val cadencePalette = if (darkTheme) DarkCadencePalette else LightCadencePalette
    CompositionLocalProvider(LocalCadenceColors provides cadencePalette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = CadenceTypography,
            shapes = CadenceShapes,
            content = content
        )
    }
}
