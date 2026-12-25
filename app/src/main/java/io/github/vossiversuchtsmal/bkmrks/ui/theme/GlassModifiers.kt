package io.github.vossiversuchtsmal.bkmrks.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// ── Original glass modifiers (kept for AppLock, Login etc.) ──────────────────

fun Modifier.glassCard(
    cornerRadius: Dp = 20.dp,
    bgAlpha: Float = 0.07f,
    borderAlpha: Float = 0.10f,
    tint: Color = Color.White,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .clip(shape)
        .background(tint.copy(alpha = bgAlpha))
        .border(1.dp, tint.copy(alpha = borderAlpha), shape)
}

/** Soft light at the top. Drawn on the whole area, so it fades out without an edge. */
fun Modifier.topGlow(color: Color, centerY: Dp, radius: Dp): Modifier = drawBehind {
    drawRect(
        Brush.radialGradient(
            colors = listOf(color, Color.Transparent),
            center = Offset(size.width / 2, centerY.toPx()),
            radius = radius.toPx(),
        )
    )
}

// ── Modifiers in the colors of the active profile ────────────────────────────────────

/**
 * Regular card:
 *  Dark  — very subtle glass, faint white tint, hairline border
 *  Light — white surface, soft accent-tinted shadow, soft accent border
 */
@Composable
fun Modifier.appCard(
    isDark: Boolean,
    cornerRadius: Dp = 18.dp,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val accent = palette.accent
    return if (isDark) {
        this
            .clip(shape)
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.07f), shape)
    } else {
        this
            .shadow(
                elevation    = 2.dp,
                shape        = shape,
                ambientColor = accent.copy(alpha = 0.10f),
                spotColor    = accent.copy(alpha = 0.05f),
            )
            .clip(shape)
            .background(palette.surface)
            .border(1.dp, accent.copy(alpha = 0.13f), shape)
    }
}

/**
 * Tag / category chip:
 *  Dark selected   — accent tinted bg + accent border
 *  Dark unselected — very subtle glass, no border
 *  Light selected  — accent tinted bg + accent border + shadow
 *  Light unselected — white bg + soft accent border
 */
@Composable
fun Modifier.appChip(
    isDark: Boolean,
    selected: Boolean,
    cornerRadius: Dp = 12.dp,
): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    val accent = palette.accent
    return if (isDark) {
        if (selected) {
            this
                .clip(shape)
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.40f), shape)
        } else {
            this
                .clip(shape)
                .background(Color.White.copy(alpha = 0.06f))
        }
    } else {
        if (selected) {
            this
                .shadow(
                    elevation    = 3.dp,
                    shape        = shape,
                    ambientColor = accent.copy(alpha = 0.16f),
                    spotColor    = accent.copy(alpha = 0.08f),
                )
                .clip(shape)
                .background(accent.copy(alpha = 0.10f))
                .border(1.dp, accent.copy(alpha = 0.20f), shape)
        } else {
            this
                .clip(shape)
                .background(palette.surface)
                .border(1.dp, accent.copy(alpha = 0.13f), shape)
        }
    }
}
