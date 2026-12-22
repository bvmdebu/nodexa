package com.bvmdebu.nodexa.app.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.bvmdebu.nodexa.app.generated.resources.Res
import com.bvmdebu.nodexa.app.generated.resources.inter_bold
import com.bvmdebu.nodexa.app.generated.resources.inter_extrabold
import com.bvmdebu.nodexa.app.generated.resources.inter_medium
import com.bvmdebu.nodexa.app.generated.resources.inter_regular
import com.bvmdebu.nodexa.app.generated.resources.inter_semibold
import org.jetbrains.compose.resources.Font

/** Full semantic color table for one appearance (dark or light). */
data class NodexaColors(
    val dark: Boolean,
    val teal: Color,
    val tealDeep: Color,
    val sky: Color,
    val blue: Color,
    val violet: Color,
    val purple: Color,
    val pink: Color,
    val rose: Color,
    val amber: Color,
    val green: Color,
    val red: Color,
    val redDeep: Color,
    val bg: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val text: Color,
    val textSoft: Color,
    val textDim: Color,
    val hairline: Color,
    val cardFill: Color,
    val cardBorder: Color,
    val tint: Color,
    val tintSoft: Color,
    val tintStrong: Color,
    val tintStroke: Color,
    val tintStrokeStrong: Color,
)

/** Deep-space glass palette used by default when the system prefers dark. */
val NodexaDarkColors = NodexaColors(
    dark = true,
    teal = Color(0xFF2DD4BF),
    tealDeep = Color(0xFF04211D),
    sky = Color(0xFF56B8E6),
    blue = Color(0xFF4B8BF5),
    violet = Color(0xFF9B8CFA),
    purple = Color(0xFF7C5CF0),
    pink = Color(0xFFE879A6),
    rose = Color(0xFFEE6A78),
    amber = Color(0xFFE5A84B),
    green = Color(0xFF3FCF9C),
    red = Color(0xFFF06565),
    redDeep = Color(0xFFD94A50),
    bg = Color(0xFF060910),
    surface = Color(0xFF0F141D),
    surfaceHigh = Color(0xFF181F2C),
    text = Color(0xFFEDF2F9),
    textSoft = Color(0xFF9AA7BC),
    textDim = Color(0xFF66758C),
    hairline = Color(0x14FFFFFF),
    cardFill = Color(0xC90E131E),
    cardBorder = Color(0x1FFFFFFF),
    tint = Color(0x12FFFFFF),
    tintSoft = Color(0x0AFFFFFF),
    tintStrong = Color(0x1FFFFFFF),
    tintStroke = Color(0x17FFFFFF),
    tintStrokeStrong = Color(0x29FFFFFF),
)

/** Bright frosted-glass palette for light system themes. */
val NodexaLightColors = NodexaColors(
    dark = false,
    teal = Color(0xFF0F766E),
    tealDeep = Color(0xFFFFFFFF),
    sky = Color(0xFF0369A1),
    blue = Color(0xFF1D4ED8),
    violet = Color(0xFF6D28D9),
    purple = Color(0xFF5B21B6),
    pink = Color(0xFFBE185D),
    rose = Color(0xFFBE123C),
    amber = Color(0xFFB45309),
    green = Color(0xFF047857),
    red = Color(0xFFDC2626),
    redDeep = Color(0xFFB91C1C),
    bg = Color(0xFFF4F6FA),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE9EEF6),
    text = Color(0xFF0B1220),
    textSoft = Color(0xFF475569),
    textDim = Color(0xFF738096),
    hairline = Color(0x140F172A),
    cardFill = Color(0xD9FFFFFF),
    cardBorder = Color(0x1F0F172A),
    tint = Color(0x0F0F172A),
    tintSoft = Color(0x080F172A),
    tintStrong = Color(0x170F172A),
    tintStroke = Color(0x1A0F172A),
    tintStrokeStrong = Color(0x240F172A),
)

val LocalNodexaColors = staticCompositionLocalOf { NodexaDarkColors }

/** Brand tokens shared by every screen; resolved from the active appearance. */
object NodexaPalette {
    val Teal: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.teal
    val TealDeep: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.tealDeep
    val Sky: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.sky
    val Blue: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.blue
    val Violet: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.violet
    val Purple: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.purple
    val Pink: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.pink
    val Rose: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.rose
    val Amber: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.amber
    val Green: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.green
    val Red: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.red
    val RedDeep: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.redDeep

    val Bg: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.bg
    val Surface: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.surface
    val SurfaceHigh: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.surfaceHigh
    val Text: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.text
    val TextSoft: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.textSoft
    val TextDim: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.textDim
    val Hairline: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.hairline
    val CardFill: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.cardFill
    val CardBorder: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.cardBorder

    /** Neutral glass fills/strokes that adapt to the active appearance. */
    val Tint: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.tint
    val TintSoft: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.tintSoft
    val TintStrong: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.tintStrong
    val TintStroke: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.tintStroke
    val TintStrokeStrong: Color @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.tintStrokeStrong

    val isDark: Boolean @Composable @ReadOnlyComposable get() = LocalNodexaColors.current.dark
}

private fun darkScheme(c: NodexaColors) = darkColorScheme(
    primary = c.teal,
    onPrimary = c.tealDeep,
    primaryContainer = Color(0xFF11403A),
    onPrimaryContainer = Color(0xFFB9F7EE),
    secondary = c.violet,
    onSecondary = Color(0xFF1B123D),
    secondaryContainer = Color(0xFF2C2354),
    onSecondaryContainer = Color(0xFFDDD3FF),
    tertiary = c.sky,
    onTertiary = Color(0xFF06263A),
    background = c.bg,
    onBackground = c.text,
    surface = c.surface,
    onSurface = c.text,
    surfaceVariant = c.surfaceHigh,
    onSurfaceVariant = c.textSoft,
    surfaceContainer = Color(0xFF121A2B),
    surfaceContainerHigh = Color(0xFF16203A),
    surfaceContainerHighest = Color(0xFF1C2842),
    outline = Color(0xFF2A3550),
    outlineVariant = Color(0xFF1E2940),
    error = c.red,
    onError = Color(0xFF3B0A0A),
)

private fun lightScheme(c: NodexaColors) = lightColorScheme(
    primary = c.teal,
    onPrimary = c.tealDeep,
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF0F3D38),
    secondary = c.violet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = c.sky,
    onTertiary = Color(0xFFFFFFFF),
    background = c.bg,
    onBackground = c.text,
    surface = c.surface,
    onSurface = c.text,
    surfaceVariant = c.surfaceHigh,
    onSurfaceVariant = c.textSoft,
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF3F7FD),
    surfaceContainerHighest = Color(0xFFE8EFF9),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = c.red,
    onError = Color(0xFFFFFFFF),
)

private val GlassShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
private fun nodexaFontFamily(): FontFamily = FontFamily(
    Font(Res.font.inter_regular, FontWeight.Normal),
    Font(Res.font.inter_medium, FontWeight.Medium),
    Font(Res.font.inter_semibold, FontWeight.SemiBold),
    Font(Res.font.inter_bold, FontWeight.Bold),
    Font(Res.font.inter_extrabold, FontWeight.ExtraBold),
)

private fun nodexaTypography(family: FontFamily) = Typography(
    displaySmall = TextStyle(
        fontFamily = family, fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = (-0.8).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = family, fontWeight = FontWeight.Bold,
        fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = family, fontWeight = FontWeight.Bold,
        fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = family, fontWeight = FontWeight.Bold,
        fontSize = 21.sp, lineHeight = 27.sp, letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = family, fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp, lineHeight = 25.sp, letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = family, fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = (-0.1).sp,
    ),
    titleSmall = TextStyle(
        fontFamily = family, fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp, lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = family, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = family, fontWeight = FontWeight.Normal,
        fontSize = 14.sp, lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = family, fontWeight = FontWeight.Normal,
        fontSize = 12.5.sp, lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = family, fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = family, fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp, lineHeight = 15.sp, letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = family, fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 0.2.sp,
    ),
)

/** Accent colour key -> primary colour for the current appearance. */
fun accentColorFor(key: String, dark: Boolean): Color = when (key.trim().lowercase()) {
    "violet" -> if (dark) Color(0xFFA78BFA) else Color(0xFF6D28D9)
    "sky" -> if (dark) Color(0xFF38BDF8) else Color(0xFF0369A1)
    "pink" -> if (dark) Color(0xFFF472B6) else Color(0xFFBE185D)
    "amber" -> if (dark) Color(0xFFFBBF24) else Color(0xFFB45309)
    "green" -> if (dark) Color(0xFF4ADE80) else Color(0xFF15803D)
    else -> if (dark) Color(0xFF2DD4BF) else Color(0xFF0F766E)
}

private fun TextStyle.scaled(scale: Float): TextStyle = copy(
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight,
)

private fun Typography.scaled(scale: Float): Typography = if (scale == 1f) this else Typography(
    displayLarge = displayLarge.scaled(scale),
    displayMedium = displayMedium.scaled(scale),
    displaySmall = displaySmall.scaled(scale),
    headlineLarge = headlineLarge.scaled(scale),
    headlineMedium = headlineMedium.scaled(scale),
    headlineSmall = headlineSmall.scaled(scale),
    titleLarge = titleLarge.scaled(scale),
    titleMedium = titleMedium.scaled(scale),
    titleSmall = titleSmall.scaled(scale),
    bodyLarge = bodyLarge.scaled(scale),
    bodyMedium = bodyMedium.scaled(scale),
    bodySmall = bodySmall.scaled(scale),
    labelLarge = labelLarge.scaled(scale),
    labelMedium = labelMedium.scaled(scale),
    labelSmall = labelSmall.scaled(scale),
)

/** Nodexa glass theme; follows the system appearance unless overridden. */
@Composable
fun NodexaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentKey: String = "Teal",
    fontScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) NodexaDarkColors else NodexaLightColors
    val accent = accentColorFor(accentKey, darkTheme)
    val colors = base.copy(
        teal = accent,
        tealDeep = if (darkTheme) Color(0xFF0B1220) else Color.White,
    )
    val family = nodexaFontFamily()
    CompositionLocalProvider(LocalNodexaColors provides colors) {
        MaterialTheme(
            colorScheme = if (darkTheme) darkScheme(colors) else lightScheme(colors),
            shapes = GlassShapes,
            typography = nodexaTypography(family).scaled(fontScale),
        ) {
            // Bare Text() widgets would otherwise fall back to an unreadable
            // default content color on the active background.
            CompositionLocalProvider(LocalContentColor provides colors.text) {
                content()
            }
        }
    }
}
