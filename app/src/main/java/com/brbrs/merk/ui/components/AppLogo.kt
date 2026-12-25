package com.brbrs.merk.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.brbrs.merk.ui.theme.InterTightFamily

/** Text wordmark; placeholder until the final Bkmrks logo is designed. */
@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    Box(modifier = modifier, contentAlignment = Alignment.CenterStart) {
        Text(
            text       = "Bkmrks",
            color      = MaterialTheme.colorScheme.onBackground,
            fontFamily = InterTightFamily,
            fontWeight = FontWeight.Bold,
            fontSize   = 22.sp,
            maxLines   = 1,
            softWrap   = false,
        )
    }
}
