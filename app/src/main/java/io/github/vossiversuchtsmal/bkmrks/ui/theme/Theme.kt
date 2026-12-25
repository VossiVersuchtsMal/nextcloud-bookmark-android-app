package io.github.vossiversuchtsmal.bkmrks.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// ── Colors that are the same in every profile ─────────────────────────────────
val GlassBorder = Color(0x1AFFFFFF)
val ErrorRed    = Color(0xFFFF6B6B)
private val ErrorRedLight = Color(0xFFB3261E)

// ── CompositionLocal ──────────────────────────────────────────────────────────
val LocalIsDark = compositionLocalOf { true }

// ── Color scheme ──────────────────────────────────────────────────────────────
private fun colorScheme(p: Palette, isDark: Boolean) =
    if (isDark) darkColorScheme(
        primary          = p.accent,
        onPrimary        = p.onAccent,
        primaryContainer = p.accent.copy(alpha = 0.10f),
        secondary        = p.textDim,
        onSecondary      = p.text,
        background       = p.background,
        onBackground     = p.text,
        surface          = p.surface,
        onSurface        = p.text,
        surfaceVariant   = p.surfaceHigh,
        onSurfaceVariant = p.textDim,
        outline          = GlassBorder,
        error            = ErrorRed,
    ) else lightColorScheme(
        primary          = p.accent,
        onPrimary        = p.onAccent,
        primaryContainer = p.accent.copy(alpha = 0.18f),
        secondary        = p.textDim,
        onSecondary      = Color.White,
        background       = p.background,
        onBackground     = p.text,
        surface          = p.surface,
        onSurface        = p.text,
        surfaceVariant   = p.surfaceHigh,
        onSurfaceVariant = p.textDim,
        outline          = p.accent.copy(alpha = 0.13f),
        error            = ErrorRedLight,
    )

// ── Typography (expanded scale) ───────────────────────────────────────────────
fun appTypography(multiplier: Float = 1.0f) = Typography(
    displayLarge   = TextStyle(fontFamily = FontFamily.Serif, fontSize = 40.sp * multiplier, fontWeight = FontWeight.Normal, lineHeight = 48.sp * multiplier, letterSpacing = (-0.5).sp),
    headlineLarge  = TextStyle(fontFamily = FontFamily.Serif, fontSize = 32.sp * multiplier, fontWeight = FontWeight.Normal, lineHeight = 40.sp * multiplier, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 24.sp * multiplier, fontWeight = FontWeight.Normal),
    titleLarge     = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp * multiplier, fontWeight = FontWeight.SemiBold),
    titleMedium    = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp * multiplier, fontWeight = FontWeight.Medium),
    titleSmall     = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp * multiplier, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
    bodyLarge      = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 15.sp * multiplier, fontWeight = FontWeight.Normal, lineHeight = 24.sp * multiplier),
    bodyMedium     = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 13.sp * multiplier, fontWeight = FontWeight.Normal, lineHeight = 20.sp * multiplier),
    labelLarge     = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 12.sp * multiplier, fontWeight = FontWeight.SemiBold, letterSpacing = 0.08.sp),
    labelMedium    = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 11.sp * multiplier, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
    labelSmall     = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 10.sp * multiplier, fontWeight = FontWeight.SemiBold, letterSpacing = 0.12.sp),
)

@Composable
fun BookmarksTheme(
    isDark: Boolean = true,
    textScale: Float = 1.0f,
    useCustomFont: Boolean = false,
    profile: ColorProfile = ColorProfile.EMBER,
    content: @Composable () -> Unit,
) {
    val typography = when {
        useCustomFont -> appTypographyPaired(textScale)
        else          -> appTypography(textScale)
    }
    CompositionLocalProvider(LocalIsDark provides isDark, LocalColorProfile provides profile) {
        MaterialTheme(
            colorScheme = colorScheme(if (isDark) profile.dark else profile.light, isDark),
            typography  = typography,
            content     = content,
        )
    }
}
