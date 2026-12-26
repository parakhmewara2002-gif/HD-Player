package com.hdplayer.core.ui.theme

import com.hdplayer.core.ui.components.IosIndication
import androidx.compose.foundation.LocalIndication
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The one design language, shown light or dark. */
enum class AppearanceMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
    ;

    companion object {
        /** Also maps values stored by the removed multi-theme system. */
        fun from(stored: String): AppearanceMode = when (stored) {
            "SYSTEM" -> SYSTEM
            "LIGHT", "WHITE" -> LIGHT
            else -> DARK
        }
    }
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
    subtleDivider = Color(0x4A3C3C43),
    overlayPillBg = Color(0xC21C1C1E),
    accent = Color(0xFF007AFF),
    badgeBetaBg = Color(0xFFFFF1DC),
    badgeBetaFg = Color(0xFF8A4B00),
    badgeSuccessBg = Color(0xFFDDF6E3),
    badgeSuccessFg = Color(0xFF136B2C),
    vaultAccent = Color(0xFF00857D),
    scrimEdge = Color(0xC2000000),
)

private val DarkExtended = HdExtendedColors(
    isDark = true,
    subtleDivider = Color(0x99545458),
    overlayPillBg = Color(0xCC1C1C1E),
    accent = Color(0xFF0A84FF),
    badgeBetaBg = Color(0xFF3A2A0C),
    badgeBetaFg = Color(0xFFFFD60A),
    badgeSuccessBg = Color(0xFF0F2E18),
    badgeSuccessFg = Color(0xFF30D158),
    vaultAccent = Color(0xFF64D2FF),
    scrimEdge = Color(0xCC000000),
)

val LocalHdColors = staticCompositionLocalOf { DarkExtended }

private val LightColors = lightColorScheme(
    primary = Color(0xFF007AFF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF00356E),
    inversePrimary = Color(0xFF0A84FF),
    secondary = Color(0xFF5856D6),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5E5EA),
    onSecondaryContainer = Color(0xFF1C1C1E),
    tertiary = Color(0xFF00857D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD5F4F1),
    onTertiaryContainer = Color(0xFF003D39),
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF000000),
    surface = Color(0xFFF2F2F7),
    onSurface = Color(0xFF000000),
    surfaceVariant = Color(0xFFE5E5EA),
    onSurfaceVariant = Color(0xFF636366),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9F9F9),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFEDEDF2),
    surfaceContainerHighest = Color(0xFFE5E5EA),
    outline = Color(0xFFC6C6C8),
    outlineVariant = Color(0xFFD9D9DE),
    error = Color(0xFFD70015),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE2E0),
    onErrorContainer = Color(0xFF7A000C),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF0A2A4D),
    onPrimaryContainer = Color(0xFFD6E9FF),
    inversePrimary = Color(0xFF007AFF),
    secondary = Color(0xFF5E5CE6),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2C2C2E),
    onSecondaryContainer = Color(0xFFF2F2F7),
    tertiary = Color(0xFF64D2FF),
    onTertiary = Color(0xFF00293A),
    tertiaryContainer = Color(0xFF0C3345),
    onTertiaryContainer = Color(0xFFCDEFFF),
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989F),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF161618),
    surfaceContainer = Color(0xFF1C1C1E),
    surfaceContainerHigh = Color(0xFF2C2C2E),
    surfaceContainerHighest = Color(0xFF3A3A3C),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF38383A),
    error = Color(0xFFFF453A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFF3F1513),
    onErrorContainer = Color(0xFFFFD4D1),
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
    appearance: AppearanceMode = AppearanceMode.DARK,
    graphics: GraphicsSetting = GraphicsSetting.AUTO,
    content: @Composable () -> Unit,
) {
    val dark = when (appearance) {
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }
    val extended = if (dark) DarkExtended else LightExtended
    val profile = GraphicsProfile.of(AdaptiveGraphicsEngine.resolve(graphics))
    val reduceMotion = rememberReduceMotion()
    val colorScheme = animatedScheme(
        target = if (dark) DarkColors else LightColors,
        animate = !reduceMotion && profile.decorativeMotion,
    )

    val ripple = RippleConfiguration(
        color = extended.accent,
        rippleAlpha = RippleAlpha(
            draggedAlpha = 0.12f,
            focusedAlpha = 0.10f,
            hoveredAlpha = 0.06f,
            pressedAlpha = if (dark) 0.16f else 0.10f,
        ),
    )

    CompositionLocalProvider(
        LocalHdColors provides extended,
        LocalRippleConfiguration provides ripple,
        LocalReduceMotion provides reduceMotion,
        LocalGraphicsProfile provides profile,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = HdTypography,
            shapes = HdShapes,
        ) {
            // Inside MaterialTheme, which would otherwise install its own ripple indication.
            CompositionLocalProvider(LocalIndication provides IosIndication, content = content)
        }
    }
}
