package io.github.vossiversuchtsmal.bkmrks.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.vossiversuchtsmal.bkmrks.ui.theme.InterTightFamily
import io.github.vossiversuchtsmal.bkmrks.ui.theme.palette

// Keep in sync with res/drawable/ic_launcher_foreground.xml
private const val LOGO_WIDTH  = 183f
private const val LOGO_HEIGHT = 216f
private const val LOGO_TOP =
    "M0,8 Q0,0 8,0 L123,0 C157,0 183,26 183,58 C183,73 176,88 166,98 Q162,103 155,100 " +
    "L92,71 Q86,68 80,71 L8,117 Q1,121 1,112 Z"
private const val LOGO_BOTTOM =
    "M1,144 Q1,137 7,133 L74,96 Q80,92 87,95 L155,122 C172,129 182,145 182,163 " +
    "C182,179 175,194 164,204 Q158,210 151,206 L86,177 Q80,174 73,178 L9,213 Q1,217 1,208 Z"

/** The "B" made of two bookmark ribbons, in the colors of the active profile. */
@Composable
fun AppLogoMark(modifier: Modifier = Modifier) {
    val top    = remember { PathParser().parsePathString(LOGO_TOP).toPath() }
    val bottom = remember { PathParser().parsePathString(LOGO_BOTTOM).toPath() }
    val colors = palette
    Canvas(modifier.aspectRatio(LOGO_WIDTH / LOGO_HEIGHT)) {
        scale(size.width / LOGO_WIDTH, size.height / LOGO_HEIGHT, pivot = Offset.Zero) {
            drawPath(top, Brush.linearGradient(colors.logoTop, Offset.Zero, Offset(183f, 118f)))
            drawPath(bottom, Brush.linearGradient(colors.logoBottom, Offset(0f, 95f), Offset(183f, 214f)))
        }
    }
}

/** Mark and name side by side; only the mark if there is no room. The height comes from [modifier]. */
@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    // In dp, not sp: the logo must not grow with the text size
    val fontSize = with(LocalDensity.current) { 21.dp.toSp() }
    BoxWithConstraints(modifier) {
        val showName = maxWidth >= 116.dp
        Row(
            modifier              = Modifier.fillMaxHeight(),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppLogoMark(Modifier.fillMaxHeight(0.7f))
            if (showName) Text(
                text       = "Bkmrks",
                color      = MaterialTheme.colorScheme.onBackground,
                fontFamily = InterTightFamily,
                fontWeight = FontWeight.Bold,
                fontSize   = fontSize,
                maxLines   = 1,
                softWrap   = false,
            )
        }
    }
}
