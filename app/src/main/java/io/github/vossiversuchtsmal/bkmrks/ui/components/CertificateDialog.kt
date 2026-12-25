package io.github.vossiversuchtsmal.bkmrks.ui.components

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.network.ServerCertificate
import io.github.vossiversuchtsmal.bkmrks.ui.theme.palette

/** Asks whether to trust a certificate that Android does not accept on its own. */
@Composable
fun CertificateDialog(certificate: ServerCertificate, onTrust: () -> Unit, onDecline: () -> Unit) {
    val expires = DateFormat.getMediumDateFormat(LocalContext.current).format(certificate.validUntil)
    AlertDialog(
        onDismissRequest = onDecline,
        title = {
            Text(stringResource(
                if (certificate.replacesTrusted) R.string.certificate_changed else R.string.certificate_question
            ))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(
                        if (certificate.replacesTrusted) R.string.certificate_changed_info
                        else R.string.certificate_info
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Detail(stringResource(R.string.certificate_server), "${certificate.host}:${certificate.port}")
                Detail(stringResource(R.string.certificate_subject), certificate.subject)
                Detail(stringResource(R.string.certificate_expires), expires)
                Detail(
                    stringResource(R.string.certificate_fingerprint),
                    certificate.fingerprint.chunked(2).chunked(8).joinToString("\n") { it.joinToString(":") },
                    FontFamily.Monospace,
                )
            }
        },
        confirmButton = { TextButton(onClick = onTrust) { Text(stringResource(R.string.certificate_trust)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(R.string.cancel)) } },
        containerColor = palette.surface,
    )
}

@Composable
private fun Detail(label: String, value: String, fontFamily: FontFamily? = null) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontFamily = fontFamily)
    }
}
