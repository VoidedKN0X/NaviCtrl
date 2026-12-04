package com.vknxworks.navictrl.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.vknxworks.navictrl.R

/** One Ctrl / Signal palette. The app has two: [CtrlColors.Dark] and [CtrlColors.Light]. */
@Immutable
data class CtrlPalette(
    val isDark: Boolean,
    /** Accent as a fill (hero cards, main buttons, the selected tab, switch tracks, PIN cells). */
    val accent: Color,
    /** Content on an accent fill. */
    val onAccent: Color,
    /** Accent as text or an icon on the background (links, status words, the wordmark slash, focus). */
    val accentText: Color,
    val background: Color,
    val surface: Color,
    val raised: Color,
    val outline: Color,
    val controlOutline: Color,
    val divider: Color,
    val text: Color,
    val muted: Color,
    val inactive: Color,
    val error: Color,
    val onError: Color,
    val switchTrackOff: Color,
    val progressTrack: Color,
    /** Progress fill when it isn't the main metric. */
    val progressFill: Color,
    val emptyCell: Color,
    val waveIdle: Color,
    /** Floating bars: the surface at ~92 % so content scrolling behind shows faintly. */
    val barFill: Color,
)

/** The palette of the current theme (light or dark, following the phone). */
val LocalCtrlColors = staticCompositionLocalOf { CtrlColors.Dark }

/**
 * Ctrl / Signal colours. [Accent] is the one accent of the app; both palettes use it, so changing it
 * here recolours everything. Screens read the current palette through the getters below.
 */
object CtrlColors {
    /** The one accent colour. */
    val AccentFill get() = PulseAccent.fill(Color(0xFFFB923C))
    /** The accent as text on light backgrounds, where the fill colour would be too pale to read. */
    val AccentInk get() = PulseAccent.ink(Color(0xFFC2410C))
    private val Ink = Color(0xFF000000)

    /** The app's own colour: the seed of every tone when wallpaper colours are off or unavailable. */
    private val TonalSeed = Color(0xFFFB923C)

    /** Ctrl Tonal: the palettes below with their tones from the wallpaper (or [TonalSeed]). */
    val Dark: CtrlPalette get() = BaseDark.withTonal(PulseAccent.tonal(TonalSeed, true))

    val Light: CtrlPalette get() = BaseLight.withTonal(PulseAccent.tonal(TonalSeed, false))

    private val BaseDark get() = CtrlPalette(
        isDark = true,
        accent = AccentFill,
        onAccent = Ink,
        accentText = AccentFill,
        background = Color(0xFF000000),
        surface = Color(0xFF111215),
        raised = Color(0xFF1A1B1F),
        outline = Color(0xFF111215),
        controlOutline = Color(0xFF1F2025),
        divider = Color(0xFF1C1D22),
        text = Color(0xFFF4F5F7),
        muted = Color(0xFF8E929B),
        inactive = Color(0xFF7A7E87),
        error = Color(0xFFFB7185),
        onError = Ink,
        switchTrackOff = Color(0xFF26272D),
        progressTrack = Color(0xFF1F2025),
        progressFill = Color(0xFFF4F5F7),
        emptyCell = Color(0xFF2E2F35),
        waveIdle = Color(0xFF34343A),
        barFill = Color(0xFF111215).copy(alpha = 0.92f),
    )

    private val BaseLight get() = CtrlPalette(
        isDark = false,
        accent = AccentFill,
        onAccent = Ink,
        accentText = AccentInk,
        background = Color(0xFFF3F4F7),
        surface = Color(0xFFFFFFFF),
        raised = Color(0xFFE9EBEF),
        outline = Color(0xFFFFFFFF),
        controlOutline = Color(0xFFD9DCE2),
        divider = Color(0xFFECEEF1),
        text = Color(0xFF111216),
        muted = Color(0xFF5E626C),
        inactive = Color(0xFF747882),
        error = Color(0xFFD12B4A),
        onError = Color(0xFFFFFFFF),
        switchTrackOff = Color(0xFFDADDE3),
        progressTrack = Color(0xFFE3E6EA),
        progressFill = Color(0xFF111216),
        emptyCell = Color(0xFFCDD1D8),
        waveIdle = Color(0xFFD9DCE2),
        barFill = Color(0xFFFFFFFF).copy(alpha = 0.92f),
    )

    private val p: CtrlPalette @Composable @ReadOnlyComposable get() = LocalCtrlColors.current

    val Accent: Color @Composable @ReadOnlyComposable get() = p.accent
    val OnAccent: Color @Composable @ReadOnlyComposable get() = p.onAccent
    val AccentText: Color @Composable @ReadOnlyComposable get() = p.accentText
    val Background: Color @Composable @ReadOnlyComposable get() = p.background
    val Surface: Color @Composable @ReadOnlyComposable get() = p.surface
    val Raised: Color @Composable @ReadOnlyComposable get() = p.raised
    val Outline: Color @Composable @ReadOnlyComposable get() = p.outline
    val ControlOutline: Color @Composable @ReadOnlyComposable get() = p.controlOutline
    val Divider: Color @Composable @ReadOnlyComposable get() = p.divider
    val Text: Color @Composable @ReadOnlyComposable get() = p.text
    val Muted: Color @Composable @ReadOnlyComposable get() = p.muted
    val Inactive: Color @Composable @ReadOnlyComposable get() = p.inactive
    val Error: Color @Composable @ReadOnlyComposable get() = p.error
    val OnError: Color @Composable @ReadOnlyComposable get() = p.onError
    val SwitchTrackOff: Color @Composable @ReadOnlyComposable get() = p.switchTrackOff
    val ProgressTrack: Color @Composable @ReadOnlyComposable get() = p.progressTrack
    val ProgressFill: Color @Composable @ReadOnlyComposable get() = p.progressFill
    val EmptyCell: Color @Composable @ReadOnlyComposable get() = p.emptyCell
    val WaveIdle: Color @Composable @ReadOnlyComposable get() = p.waveIdle
    val BarFill: Color @Composable @ReadOnlyComposable get() = p.barFill
}

private fun schemeFor(c: CtrlPalette): ColorScheme {
    val base = if (c.isDark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = c.accent,
        onPrimary = c.onAccent,
        primaryContainer = c.accent,
        onPrimaryContainer = c.onAccent,
        inversePrimary = c.accent,
        secondary = c.text,
        onSecondary = c.background,
        secondaryContainer = c.surface,
        onSecondaryContainer = c.text,
        // Accent as text/icon colour, for Material parts that use tertiary.
        tertiary = c.accentText,
        onTertiary = if (c.isDark) c.onAccent else Color.White,
        tertiaryContainer = c.raised,
        onTertiaryContainer = c.text,
        background = c.background,
        onBackground = c.text,
        surface = c.background,
        onSurface = c.text,
        surfaceVariant = c.raised,
        onSurfaceVariant = c.muted,
        surfaceTint = Color.Transparent,
        inverseSurface = c.text,
        inverseOnSurface = c.background,
        surfaceBright = c.surface,
        surfaceDim = c.background,
        surfaceContainerLowest = c.background,
        surfaceContainerLow = c.surface,
        surfaceContainer = c.surface,
        surfaceContainerHigh = c.raised,
        surfaceContainerHighest = c.raised,
        outline = c.controlOutline,
        outlineVariant = c.outline,
        error = c.error,
        onError = c.onError,
        errorContainer = c.raised,
        onErrorContainer = c.error,
        scrim = Color.Black,
    )
}

private val DarkScheme get() = schemeFor(CtrlColors.Dark)
private val LightScheme get() = schemeFor(CtrlColors.Light)

/** The phone's own system font (Roboto, or the manufacturer's): all UI text and headings. */
val SystemSans: FontFamily = FontFamily.Default

/** JetBrains Mono: numbers, data readouts, section labels and the wordmark. */
val JetBrainsMono = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_medium, FontWeight.Medium),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
)

private fun sg(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = SystemSans,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = tracking.em,
)

private val AppTypography = Typography(
    displayLarge = sg(56, 56, FontWeight.Bold, -0.04),
    displayMedium = sg(48, 50, FontWeight.Bold, -0.04),
    displaySmall = sg(40, 42, FontWeight.Bold, -0.035),
    headlineLarge = sg(40, 42, FontWeight.Bold, -0.035),
    headlineMedium = sg(30, 32, FontWeight.Bold, -0.03),
    headlineSmall = sg(24, 28, FontWeight.Bold, -0.02),
    titleLarge = sg(18, 24, FontWeight.SemiBold),
    titleMedium = sg(16, 22, FontWeight.SemiBold),
    titleSmall = sg(14, 20, FontWeight.SemiBold),
    bodyLarge = sg(16, 22, FontWeight.Normal),
    bodyMedium = sg(14, 20, FontWeight.Normal),
    bodySmall = sg(12, 16, FontWeight.Normal),
    labelLarge = sg(14, 20, FontWeight.SemiBold),
    labelMedium = sg(12, 16, FontWeight.Medium),
    labelSmall = sg(11, 14, FontWeight.Medium),
)

/** Extra text styles of the Signal type scale that Material's Typography has no slot for. */
object CtrlType {
    /** Section labels: mono, upper case, wide tracking, muted. */
    val Label = TextStyle(fontFamily = SystemSans, fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.em)
    /** "NAVI/CTRL" in the top bar. */
    val Wordmark = TextStyle(fontFamily = SystemSans, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.em)
    /** Small mono readouts: times, counts, track numbers, server addresses. */
    val Mono = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal)
    val MonoStrong = TextStyle(fontFamily = SystemSans, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
    /** Big numeric readouts. */
    val BigNumber = TextStyle(fontFamily = SystemSans, fontSize = 64.sp, lineHeight = 60.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.05).em)
    /** PIN keypad digits. */
    val Key = TextStyle(fontFamily = SystemSans, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Medium)
}

/** Corner radii of the Signal shapes. */
object CtrlShapes {
    val Card = RoundedCornerShape(22.dp)
    val Hero = RoundedCornerShape(30.dp)
    val Control = RoundedCornerShape(14.dp)
    val Button = RoundedCornerShape(percent = 50)
    val MainButton = RoundedCornerShape(percent = 50)
    val Badge = RoundedCornerShape(10.dp)
    val Chip = RoundedCornerShape(percent = 50)
    val Dot = RoundedCornerShape(percent = 50)
    val Art = RoundedCornerShape(10.dp)
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(9.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

/** Horizontal page margin used everywhere. */
val Gutter = 20.dp

/**
 * The app theme: Ctrl / Signal, light or dark following the phone's dark theme setting. There is no
 * in-app theme choice and no wallpaper (Material You) colours.
 */
@Composable
fun NaviCtrlTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val pulseContext = androidx.compose.ui.platform.LocalContext.current
    androidx.compose.runtime.remember(pulseContext.resources.configuration) { PulseAccent.load(pulseContext); 0 }
    val palette = if (dark) CtrlColors.Dark else CtrlColors.Light
    val selection = TextSelectionColors(handleColor = palette.accentText, backgroundColor = palette.accent.copy(alpha = 0.35f))
    MaterialTheme(colorScheme = if (dark) DarkScheme else LightScheme, typography = AppTypography, shapes = AppShapes) {
        CompositionLocalProvider(LocalCtrlColors provides palette, LocalTextSelectionColors provides selection, content = content)
    }
}

/** Ctrl Tonal: a palette with its backgrounds, text, accent text and controls taken from [t]. */
private fun CtrlPalette.withTonal(t: Tonal) = copy(
    accentText = t.primary,
    background = t.background,
    surface = t.surface,
    raised = t.raised,
    outline = t.raised,
    controlOutline = t.highest,
    divider = t.raised,
    text = t.text,
    muted = t.muted,
    switchTrackOff = t.highest,
    progressTrack = t.raised,
)
