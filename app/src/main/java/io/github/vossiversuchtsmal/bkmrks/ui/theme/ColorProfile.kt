package io.github.vossiversuchtsmal.bkmrks.ui.theme

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.vossiversuchtsmal.bkmrks.R

/** Colors that differ between the profiles, for one brightness. */
data class Palette(
    val background: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val accent: Color,
    val onAccent: Color,
    val glow: Color,
    val text: Color,
    val textDim: Color,
    // Logo: upper and lower ribbon, each as a gradient from top left to bottom right
    val logoTop: List<Color>,
    val logoBottom: List<Color>,
)

enum class ColorProfile(
    val key: String,
    @StringRes val label: Int,
    val dark: Palette,
    val light: Palette,
) {
    EMBER(
        key = "ember", label = R.string.profile_ember,
        dark = Palette(
            background = Color(0xFF080C18), surface = Color(0xFF0E1525), surfaceHigh = Color(0xFF161D30),
            accent = Color(0xFFFF9320), onAccent = Color(0xFF2A1200), glow = Color(0x2EFF7A00),
            text = Color(0xFFF1F5F9), textDim = Color(0xFF94A3B8),
            logoTop = listOf(Color(0xFFFFB515), Color(0xFFFF8C00)),
            logoBottom = listOf(Color(0xFFFA5305), Color(0xFFDC2608)),
        ),
        light = Palette(
            background = Color(0xFFFDF3EA), surface = Color(0xFFFFFBF7), surfaceHigh = Color(0xFFFAE6D3),
            accent = Color(0xFFB84700), onAccent = Color.White, glow = Color(0x1FFF8C00),
            text = Color(0xFF1F1006), textDim = Color(0xFF75502F),
            logoTop = listOf(Color(0xFFFFBF0A), Color(0xFFFF8A00)),
            logoBottom = listOf(Color(0xFFF54A05), Color(0xFFD02408)),
        ),
    ),
    LAGOON(
        key = "lagoon", label = R.string.profile_lagoon,
        dark = Palette(
            background = Color(0xFF03141A), surface = Color(0xFF06212A), surfaceHigh = Color(0xFF0B303B),
            accent = Color(0xFF2DD4BF), onAccent = Color(0xFF03201F), glow = Color(0x2E14B8A6),
            text = Color(0xFFF0FAFA), textDim = Color(0xFF8FB3B8),
            logoTop = listOf(Color(0xFF05F2E6), Color(0xFF05D6D6)),
            logoBottom = listOf(Color(0xFF05BABD), Color(0xFF0090A6)),
        ),
        light = Palette(
            background = Color(0xFFEFF9F9), surface = Color(0xFFF9FEFE), surfaceHigh = Color(0xFFDBF1F0),
            accent = Color(0xFF00767A), onAccent = Color.White, glow = Color(0x1A14B8A6),
            text = Color(0xFF08201F), textDim = Color(0xFF3A6866),
            logoTop = listOf(Color(0xFF05DED4), Color(0xFF05A3B0)),
            logoBottom = listOf(Color(0xFF057A8F), Color(0xFF035D73)),
        ),
    ),
    VIOLET(
        key = "violet", label = R.string.profile_violet,
        dark = Palette(
            background = Color(0xFF120A20), surface = Color(0xFF1B1030), surfaceHigh = Color(0xFF281845),
            accent = Color(0xFFB57BFF), onAccent = Color(0xFF1B0A33), glow = Color(0x339333EA),
            text = Color(0xFFF7F2FD), textDim = Color(0xFFA99BC0),
            logoTop = listOf(Color(0xFFCB78FF), Color(0xFFAD3DF5)),
            logoBottom = listOf(Color(0xFF9429E6), Color(0xFF6D17C7)),
        ),
        light = Palette(
            background = Color(0xFFF6F0FD), surface = Color(0xFFFDFAFF), surfaceHigh = Color(0xFFEADFFA),
            accent = Color(0xFF6D28D9), onAccent = Color.White, glow = Color(0x1A9333EA),
            text = Color(0xFF1C0B33), textDim = Color(0xFF5F4A7D),
            logoTop = listOf(Color(0xFFA333FF), Color(0xFF7317CC)),
            logoBottom = listOf(Color(0xFF5E0DAB), Color(0xFF3D0580)),
        ),
    );

    companion object {
        fun fromKey(key: String?) = entries.firstOrNull { it.key == key } ?: EMBER
    }
}

val LocalColorProfile = compositionLocalOf { ColorProfile.EMBER }

/** Palette of the active profile in the active brightness. */
val palette: Palette
    @Composable @ReadOnlyComposable
    get() = LocalColorProfile.current.let { if (LocalIsDark.current) it.dark else it.light }
