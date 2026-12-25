package io.github.vossiversuchtsmal.bkmrks.ui.screens.applock

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.biometric.BiometricHelper
import io.github.vossiversuchtsmal.bkmrks.ui.components.AppLogo
import io.github.vossiversuchtsmal.bkmrks.ui.theme.*

@Composable
fun AppLockScreen(onUnlocked: () -> Unit) {
    val context  = LocalContext.current
    val activity = context as FragmentActivity
    val isDark   = LocalIsDark.current
    var error by remember { mutableStateOf<String?>(null) }

    val bgBrush = Brush.radialGradient(listOf(palette.surfaceHigh, palette.background), radius = 1200f)

    fun triggerBiometric() {
        BiometricHelper.prompt(
            activity  = activity,
            title     = context.getString(R.string.app_name),
            subtitle  = context.getString(R.string.unlock_app),
            onSuccess = onUnlocked,
            onFail    = { msg -> error = msg },
        )
    }

    LaunchedEffect(Unit) { triggerBiometric() }

    Box(
        modifier = Modifier.fillMaxSize().background(bgBrush),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .glassCard(
                        cornerRadius = 32.dp, bgAlpha = 0.06f, borderAlpha = 0.12f,
                        tint = if (isDark) androidx.compose.ui.graphics.Color.White
                               else androidx.compose.ui.graphics.Color.Black,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.Lock, null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(48.dp))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLogo(modifier = Modifier.height(48.dp))
                Text(
                    error ?: stringResource(R.string.unlock_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (error != null) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .size(72.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IconButton(onClick = { error = null; triggerBiometric() }) {
                    Icon(Icons.Filled.Fingerprint, stringResource(R.string.unlock),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp))
                }
            }

            Text(stringResource(R.string.unlock_touch), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        }
    }
}
