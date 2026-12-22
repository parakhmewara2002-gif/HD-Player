package com.hdplayer.core.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class ThemeMode(
    val label: String,
    val isDark: Boolean,
    val previewPrimary: Long,
    val previewAccent: Long,
    val previewSurface: Long,
) {
    SYSTEM("System", true, 0xFF1F2937L, 0xFF5A96FFL, 0xFFF3F4F6L),
    LIGHT("Light", false, 0xFFF5F6F8L, 0xFF2563EBL, 0xFFFFFFFFL),
    DARK("Dark", true, 0xFF1E2026L, 0xFF5A96FFL, 0xFF2A2A2BL),
    AMOLED("Black", true, 0xFF000000L, 0xFF5A96FFL, 0xFF12141AL),
    PURPLE("Purple", true, 0xFF900681L, 0xFFB703A1L, 0xFF1A0818L),
    GREEN("Green", true, 0xFF047256L, 0xFF0A8060L, 0xFF061A15L),
    RED("Red", true, 0xFF770442L, 0xFFA5075DL, 0xFF1B0711L),
    DARK_PURPLE("Dark Purple", true, 0xFF3A2364L, 0xFF865BC6L, 0xFF120B21L),
    BLUE("Blue", true, 0xFF0A5D82L, 0xFF03A6CBL, 0xFF071620L),
    BRIGHT_BLUE("Bright Blue", true, 0xFF065CB7L, 0xFF046FE1L, 0xFF061326L),
    WHITE("White", false, 0xFFFFFFFFL, 0xFF141518L, 0xFFF1F3F5L),
}

enum class AccentPreset(val label: String, val darkPrimary: Long, val lightPrimary: Long) {
    DEFAULT("Theme", 0x00000000L, 0x00000000L),
    AMBER("Amber", 0xFFFFAB00L, 0xFFD97706L),
    ORANGE("Orange", 0xFFFF4B00L, 0xFFEA580CL),
    PINK("Pink", 0xFFF33675L, 0xFFE11D48L),
    LIME("Lime", 0xFFB9C500L, 0xFF65A30DL),
    CYAN("Cyan", 0xFF07BCD4L, 0xFF0891B2L),
    TEAL("Teal", 0xFF2CA69BL, 0xFF0F766EL),
    SKY("Blue", 0xFF1F97F4L, 0xFF2563EBL),
    INDIGO("Indigo", 0xFF4050B6L, 0xFF4338CAL),
    AQUA("Aqua", 0xFF00FBFDL, 0xFF0E7490L),
    VIOLET("Violet", 0xFF9D27AFL, 0xFF7E22CEL),
    SLATE("Slate", 0xFF90A4AEL, 0xFF313639L),
}


/**
 * Curated Theme Packs layered on top of [ThemeMode]. NONE keeps the classic look.
 * A pack supplies a brand primary plus hue-tinted surfaces (not flat neutral grey).
 */
enum class ThemePack(
    val label: String,
    val darkPrimary: Long,
    val lightPrimary: Long,
    val darkBg: Long,
) {
    NONE("Classic", 0x00000000L, 0x00000000L, 0x00000000L),
    MIDNIGHT("Midnight", 0xFF5A96FFL, 0xFF2563EBL, 0xFF0E1117L),
    AURORA("Aurora", 0xFF2DD4BFL, 0xFF0F766EL, 0xFF0A1514L),
    SUNSET("Sunset", 0xFFFB7A54L, 0xFFEA580CL, 0xFF1A100DL),
    ROYAL("Royal", 0xFFA78BFAL, 0xFF7C3AEDL, 0xFF120E1FL),
    ROSE("Rose", 0xFFF472B6L, 0xFFE11D48L, 0xFF1A0D14L),
    FOREST("Forest", 0xFF4ADE80L, 0xFF15803DL, 0xFF0B1510L),
    OCEAN("Ocean", 0xFF38BDF8L, 0xFF0369A1L, 0xFF08141CL),
    GOLD("Gold", 0xFFFBBF24L, 0xFFB45309L, 0xFF14110AL),
    MONO("Mono", 0xFFE5E7EBL, 0xFF1F2937L, 0xFF0D0D0DL),
}

private fun readableOn(c: Color): Color = if (c.luminance() > 0.45f) Color(0xFF0B0B0B) else Color.White

private fun applyThemePack(
    scheme: ColorScheme,
    extended: HdExtendedColors,
    pack: ThemePack,
    amoled: Boolean,
): Pair<ColorScheme, HdExtendedColors> {
    if (pack == ThemePack.NONE) return scheme to extended
    val dark = extended.isDark
    val primary = Color(if (dark) pack.darkPrimary else pack.lightPrimary)
    val base = if (dark) Color(pack.darkBg) else lerp(Color.White, primary, 0.05f)
    val white = Color.White
    val black = Color.Black
    val bg = if (dark && amoled) black else base
    val tinted = if (dark) {
        scheme.copy(
            background = bg,
            surface = bg,
            surfaceVariant = if (amoled) lerp(black, primary, 0.10f) else lerp(base, white, 0.10f),
            surfaceContainerLowest = lerp(bg, black, 0.30f),
            surfaceContainerLow = if (amoled) lerp(black, primary, 0.04f) else lerp(base, white, 0.03f),
            surfaceContainer = if (amoled) lerp(black, primary, 0.07f) else lerp(base, white, 0.05f),
            surfaceContainerHigh = if (amoled) lerp(black, primary, 0.10f) else lerp(base, white, 0.08f),
            surfaceContainerHighest = if (amoled) lerp(black, primary, 0.13f) else lerp(base, white, 0.11f),
        )
    } else {
        scheme.copy(
            background = bg,
            surface = bg,
            surfaceVariant = lerp(white, primary, 0.10f),
            surfaceContainerLowest = white,
            surfaceContainerLow = lerp(white, primary, 0.02f),
            surfaceContainer = lerp(white, primary, 0.035f),
            surfaceContainerHigh = lerp(white, primary, 0.06f),
            surfaceContainerHighest = lerp(white, primary, 0.09f),
        )
    }
    val packed = tinted.copy(
        primary = primary,
        onPrimary = readableOn(primary),
        primaryContainer = primary.copy(alpha = if (dark) 0.24f else 0.14f),
        onPrimaryContainer = if (dark) Color(0xFFF8FAFC) else primary,
        inversePrimary = primary,
    )
    return packed to extended.copy(accent = primary)
}

@Composable
private fun animatedScheme(target: ColorScheme, animate: Boolean): ColorScheme {
    if (!animate) return target
    val spec = tween<Color>(durationMillis = 320)
    return target.copy(
        primary = animateColorAsState(target.primary, spec, label = "primary").value,
        onPrimary = animateColorAsState(target.onPrimary, spec, label = "onPrimary").value,
        primaryContainer = animateColorAsState(target.primaryContainer, spec, label = "primaryContainer").value,
        onPrimaryContainer = animateColorAsState(target.onPrimaryContainer, spec, label = "onPrimaryContainer").value,
        background = animateColorAsState(target.background, spec, label = "background").value,
        onBackground = animateColorAsState(target.onBackground, spec, label = "onBackground").value,
        surface = animateColorAsState(target.surface, spec, label = "surface").value,
        onSurface = animateColorAsState(target.onSurface, spec, label = "onSurface").value,
        surfaceVariant = animateColorAsState(target.surfaceVariant, spec, label = "surfaceVariant").value,
        onSurfaceVariant = animateColorAsState(target.onSurfaceVariant, spec, label = "onSurfaceVariant").value,
        surfaceContainerLow = animateColorAsState(target.surfaceContainerLow, spec, label = "scLow").value,
        surfaceContainer = animateColorAsState(target.surfaceContainer, spec, label = "sc").value,
        surfaceContainerHigh = animateColorAsState(target.surfaceContainerHigh, spec, label = "scHigh").value,
        surfaceContainerHighest = animateColorAsState(target.surfaceContainerHighest, spec, label = "scHighest").value,
    )
}

/** Semantic spacing tokens (4dp grid) for consistent rhythm across small & large phones. */
object HdSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
    val xxl = 32.dp
}

@Immutable
data class HdExtendedColors(
    val isDark: Boolean,
    val isAmoled: Boolean,
    val subtleDivider: Color,
    val overlayPillBg: Color,
    val accent: Color,
    val badgeBetaBg: Color,
    val badgeBetaFg: Color,
    val badgeSuccessBg: Color,
    val badgeSuccessFg: Color,
    val vaultAccent: Color,
    val scrimEdge: Color,
)

private val LightExtended = HdExtendedColors(
    isDark = false,
    isAmoled = false,
    subtleDivider = Color(0x140F172A),
    overlayPillBg = Color(0xC2090C12),
    accent = Color(0xFF2563EB),
    badgeBetaBg = Color(0xFFFEF3C7),
    badgeBetaFg = Color(0xFF92400E),
    badgeSuccessBg = Color(0xFFDCFCE7),
    badgeSuccessFg = Color(0xFF166534),
    vaultAccent = Color(0xFF0F766E),
    scrimEdge = Color(0xC2000000),
)

private val DarkExtended = HdExtendedColors(
    isDark = true,
    isAmoled = false,
    subtleDivider = Color(0x12FFFFFF),
    overlayPillBg = Color(0xCC06070A),
    accent = Color(0xFF5A96FF),
    badgeBetaBg = Color(0xFF3A2506),
    badgeBetaFg = Color(0xFFFBBF24),
    badgeSuccessBg = Color(0xFF0A2E1E),
    badgeSuccessFg = Color(0xFF4ADE80),
    vaultAccent = Color(0xFF38BDF8),
    scrimEdge = Color(0xCC000000),
)

private val AmoledExtended = DarkExtended.copy(
    isAmoled = true,
    subtleDivider = Color(0x14FFFFFF),
)

val LocalHdColors = staticCompositionLocalOf { DarkExtended }

private val LightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0EBFF),
    onPrimaryContainer = Color(0xFF102A63),
    secondary = Color(0xFF334155),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9EDF4),
    onSecondaryContainer = Color(0xFF1E293B),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCFBF1),
    onTertiaryContainer = Color(0xFF0F3D39),
    background = Color(0xFFEEF2F7),
    onBackground = Color(0xFF0F141E),
    surface = Color(0xFFEEF2F7),
    onSurface = Color(0xFF0F141E),
    surfaceVariant = Color(0xFFE3E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE8EEF5),
    surfaceContainerHighest = Color(0xFFDCE4EE),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5A96FF),
    onPrimary = Color(0xFF041433),
    primaryContainer = Color(0xFF16284A),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1F2533),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF062536),
    tertiaryContainer = Color(0xFF0D2D40),
    onTertiaryContainer = Color(0xFFBAE6FD),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFF2F4F8),
    surface = Color(0xFF0B0D12),
    onSurface = Color(0xFFF2F4F8),
    surfaceVariant = Color(0xFF1A1E28),
    onSurfaceVariant = Color(0xFF8E99AB),
    surfaceContainerLowest = Color(0xFF07080B),
    surfaceContainerLow = Color(0xFF10131A),
    surfaceContainer = Color(0xFF141821),
    surfaceContainerHigh = Color(0xFF1B202C),
    surfaceContainerHighest = Color(0xFF232938),
    outline = Color(0xFF2E3647),
    outlineVariant = Color(0xFF1E2430),
    error = Color(0xFFEF5350),
    onError = Color(0xFF2B0707),
    errorContainer = Color(0xFF3B1316),
    onErrorContainer = Color(0xFFFFCDD2),
)

private val AmoledColors = darkColorScheme(
    primary = Color(0xFF5A96FF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF111F3A),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFF161920),
    onSecondaryContainer = Color(0xFFE4E4E7),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF000000),
    tertiaryContainer = Color(0xFF0A2230),
    onTertiaryContainer = Color(0xFFBAE6FD),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF12141A),
    onSurfaceVariant = Color(0xFF9197A3),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF090A0E),
    surfaceContainer = Color(0xFF0E1016),
    surfaceContainerHigh = Color(0xFF151820),
    surfaceContainerHighest = Color(0xFF1E222D),
    outline = Color(0xFF272C38),
    outlineVariant = Color(0xFF191C24),
    error = Color(0xFFEF5350),
    onError = Color(0xFF000000),
    errorContainer = Color(0xFF2A0E10),
    onErrorContainer = Color(0xFFFFCDD2),
)

private fun brandedDarkScheme(
    primary: Color,
    accent: Color,
    background: Color,
    surfaceLow: Color,
    surface: Color,
    surfaceHigh: Color,
    surfaceHighest: Color,
) = darkColorScheme(
    primary = accent,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = primary.copy(alpha = 0.52f),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = accent.copy(alpha = 0.85f),
    onSecondary = Color(0xFF0A0A0D),
    secondaryContainer = surfaceHigh,
    onSecondaryContainer = Color(0xFFF3F4F6),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF062536),
    tertiaryContainer = surfaceHighest,
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = background,
    onBackground = Color(0xFFF5F6F8),
    surface = background,
    onSurface = Color(0xFFF5F6F8),
    surfaceVariant = surfaceHigh,
    onSurfaceVariant = Color(0xFFB3B8C4),
    surfaceContainerLowest = background,
    surfaceContainerLow = surfaceLow,
    surfaceContainer = surface,
    surfaceContainerHigh = surfaceHigh,
    surfaceContainerHighest = surfaceHighest,
    outline = Color(0x33FFFFFF),
    outlineVariant = Color(0x1EFFFFFF),
    error = Color(0xFFEF5350),
    onError = Color(0xFF2B0707),
    errorContainer = Color(0xFF3B1316),
    onErrorContainer = Color(0xFFFFCDD2),
)

private val PureWhiteColors = LightColors.copy(
    primary = Color(0xFF141518),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEAECEF),
    onPrimaryContainer = Color(0xFF141518),
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFC),
    surfaceContainer = Color(0xFFF4F5F7),
    surfaceContainerHigh = Color(0xFFECEEF2),
    surfaceContainerHighest = Color(0xFFE3E6EC),
)

private val PurpleColors = brandedDarkScheme(
    primary = Color(0xFF900681),
    accent = Color(0xFFD946EF),
    background = Color(0xFF120712),
    surfaceLow = Color(0xFF1A0B19),
    surface = Color(0xFF220E21),
    surfaceHigh = Color(0xFF2E142C),
    surfaceHighest = Color(0xFF3D1B3A),
)

private val GreenColors = brandedDarkScheme(
    primary = Color(0xFF047256),
    accent = Color(0xFF10B981),
    background = Color(0xFF05130F),
    surfaceLow = Color(0xFF091D17),
    surface = Color(0xFF0C261E),
    surfaceHigh = Color(0xFF123429),
    surfaceHighest = Color(0xFF184436),
)

private val RedColors = brandedDarkScheme(
    primary = Color(0xFF770442),
    accent = Color(0xFFEC4899),
    background = Color(0xFF14050E),
    surfaceLow = Color(0xFF1D0914),
    surface = Color(0xFF260D1B),
    surfaceHigh = Color(0xFF331224),
    surfaceHighest = Color(0xFF42182F),
)

private val DarkPurpleColors = brandedDarkScheme(
    primary = Color(0xFF3A2364),
    accent = Color(0xFFA78BFA),
    background = Color(0xFF0E091A),
    surfaceLow = Color(0xFF150E26),
    surface = Color(0xFF1D1333),
    surfaceHigh = Color(0xFF281B45),
    surfaceHighest = Color(0xFF342459),
)

private val BlueColors = brandedDarkScheme(
    primary = Color(0xFF0A5D82),
    accent = Color(0xFF06B6D4),
    background = Color(0xFF051118),
    surfaceLow = Color(0xFF081A24),
    surface = Color(0xFF0C222F),
    surfaceHigh = Color(0xFF122F40),
    surfaceHighest = Color(0xFF183D52),
)

private val BrightBlueColors = brandedDarkScheme(
    primary = Color(0xFF065CB7),
    accent = Color(0xFF3B82F6),
    background = Color(0xFF050F1E),
    surfaceLow = Color(0xFF08162C),
    surface = Color(0xFF0C1E3B),
    surfaceHigh = Color(0xFF122A52),
    surfaceHighest = Color(0xFF193769),
)

private val HdTypography = Typography(
    displaySmall = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontSize = 21.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.35).sp),
    titleMedium = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.1).sp),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold),
    labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.3.sp),
)

private val HdShapes = Shapes(
    extraSmall = RoundedCornerShape(HdRadius.xs),
    small = RoundedCornerShape(HdRadius.sm),
    medium = RoundedCornerShape(HdRadius.md),
    large = RoundedCornerShape(HdRadius.lg),
    extraLarge = RoundedCornerShape(HdRadius.sheet),
)

object HdTheme {
    val colors: HdExtendedColors
        @Composable get() = LocalHdColors.current
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HdPlayerTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    dynamicColor: Boolean = false,
    accentPreset: AccentPreset = AccentPreset.DEFAULT,
    themePack: ThemePack = ThemePack.NONE,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val (baseScheme, baseExtended) = when (themeMode) {
        ThemeMode.LIGHT -> (if (useDynamic) dynamicLightColorScheme(context) else LightColors) to LightExtended
        ThemeMode.WHITE -> PureWhiteColors to LightExtended.copy(accent = PureWhiteColors.primary)
        ThemeMode.DARK -> (if (useDynamic) dynamicDarkColorScheme(context) else DarkColors) to DarkExtended
        ThemeMode.AMOLED -> AmoledColors to AmoledExtended
        ThemeMode.PURPLE -> PurpleColors to DarkExtended.copy(accent = Color(0xFFD946EF))
        ThemeMode.GREEN -> GreenColors to DarkExtended.copy(accent = Color(0xFF10B981))
        ThemeMode.RED -> RedColors to DarkExtended.copy(accent = Color(0xFFEC4899))
        ThemeMode.DARK_PURPLE -> DarkPurpleColors to DarkExtended.copy(accent = Color(0xFFA78BFA))
        ThemeMode.BLUE -> BlueColors to DarkExtended.copy(accent = Color(0xFF06B6D4))
        ThemeMode.BRIGHT_BLUE -> BrightBlueColors to DarkExtended.copy(accent = Color(0xFF3B82F6))
        ThemeMode.SYSTEM -> if (systemDark) {
            (if (useDynamic) dynamicDarkColorScheme(context) else DarkColors) to DarkExtended
        } else {
            (if (useDynamic) dynamicLightColorScheme(context) else LightColors) to LightExtended
        }
    }

    val (packScheme, packExtended) = if (!useDynamic) {
        applyThemePack(baseScheme, baseExtended, themePack, amoled = themeMode == ThemeMode.AMOLED)
    } else {
        baseScheme to baseExtended
    }

    val (targetScheme, extended) = if (!useDynamic && accentPreset != AccentPreset.DEFAULT) {
        val accentColor = Color(if (packExtended.isDark) accentPreset.darkPrimary else accentPreset.lightPrimary)
        packScheme.copy(
            primary = accentColor,
            onPrimary = readableOn(accentColor),
            primaryContainer = accentColor.copy(alpha = if (packExtended.isDark) 0.24f else 0.14f),
            onPrimaryContainer = if (packExtended.isDark) Color(0xFFF8FAFC) else accentColor,
        ) to packExtended.copy(accent = accentColor)
    } else {
        packScheme to packExtended
    }
    val reduceMotion = rememberReduceMotion()
    val colorScheme = animatedScheme(targetScheme, animate = !reduceMotion)

    val iosRipple = RippleConfiguration(
        color = extended.accent,
        rippleAlpha = RippleAlpha(
            draggedAlpha = 0.12f,
            focusedAlpha = 0.10f,
            hoveredAlpha = 0.06f,
            pressedAlpha = if (extended.isDark) 0.16f else 0.10f,
        ),
    )

    CompositionLocalProvider(
        LocalHdColors provides extended,
        LocalRippleConfiguration provides iosRipple,
        LocalReduceMotion provides reduceMotion,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HdTypography,
            shapes = HdShapes,
            content = content,
        )
    }
}
