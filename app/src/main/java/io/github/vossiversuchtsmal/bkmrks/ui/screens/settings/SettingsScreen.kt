package io.github.vossiversuchtsmal.bkmrks.ui.screens.settings

import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.update.UpdateChecker
import io.github.vossiversuchtsmal.bkmrks.ui.openInBrowser
import io.github.vossiversuchtsmal.bkmrks.sync.SyncWorker
import io.github.vossiversuchtsmal.bkmrks.ui.components.AppLogoMark
import io.github.vossiversuchtsmal.bkmrks.ui.theme.*

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onLoggedOut: () -> Unit,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val state   by vm.uiState.collectAsState()
    val update by vm.update.collectAsState()
    val context = LocalContext.current
    val isDark  = LocalIsDark.current

    val bgBrush = Brush.verticalGradient(listOf(palette.background, if (isDark) palette.surface else palette.surfaceHigh))

    LaunchedEffect(state.loggedOut) {
        if (state.loggedOut) onLoggedOut()
    }

    Box(modifier = Modifier.fillMaxSize().background(bgBrush)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Outlined.ArrowBack, stringResource(R.string.back),
                        tint = MaterialTheme.colorScheme.primary)
                }
                Text(stringResource(R.string.settings), style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground)
            }

            Spacer(Modifier.height(24.dp))

            // ── ACCOUNT ───────────────────────────────────────────────────────
            SectionLabel(stringResource(R.string.section_account))
            Spacer(Modifier.height(8.dp))
            SettingsCard(isDark) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(stringResource(R.string.connected_to),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(state.serverUrl ?: "—",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground)
                            Text(state.username ?: "—",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        Icon(Icons.Outlined.Cloud, null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp))
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    TextButton(
                        onClick  = { vm.logout() },
                        modifier = Modifier.fillMaxWidth().padding(4.dp),
                    ) {
                        Icon(Icons.Outlined.Logout, null,
                            tint = ErrorRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.sign_out), color = ErrorRed)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // ── SECURITY ──────────────────────────────────────────────────────
            SectionLabel(stringResource(R.string.section_security))
            Spacer(Modifier.height(8.dp))
            SettingsCard(isDark) {
                ToggleRow(
                    icon     = Icons.Outlined.Fingerprint,
                    title    = stringResource(R.string.app_lock),
                    subtitle = stringResource(R.string.app_lock_info),
                    checked  = state.biometricEnabled,
                    enabled  = state.biometricAvailable,
                    onCheckedChange = vm::toggleBiometric,
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── DISPLAY ───────────────────────────────────────────────────────
            SectionLabel(stringResource(R.string.section_display))
            Spacer(Modifier.height(8.dp))
            SettingsCard(isDark) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CardTitle(Icons.Outlined.Palette, R.string.color_profile, R.string.color_profile_info)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorProfile.entries.forEach { profile ->
                            ProfileTile(
                                profile  = profile,
                                selected = profile == state.colorProfile,
                                onClick  = { vm.setColorProfile(profile) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    ChoiceRow(
                        options  = listOf(
                            false to stringResource(R.string.light),
                            true to stringResource(R.string.dark),
                        ),
                        selected = state.isDark,
                        onSelect = vm::setDark,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SettingsCard(isDark) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CardTitle(Icons.Outlined.Translate, R.string.language, R.string.language_info)
                    // Empty tag: follow the system
                    ChoiceRow(
                        options  = listOf(
                            "" to stringResource(R.string.language_system),
                            "de" to "Deutsch",
                            "en" to "English",
                        ),
                        selected = AppCompatDelegate.getApplicationLocales()[0]?.language.orEmpty(),
                        onSelect = {
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(it))
                        },
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SettingsCard(isDark) {
                Column(modifier = Modifier.padding(16.dp)) {
                    CardTitle(Icons.Outlined.FormatSize, R.string.text_size, R.string.text_size_info)
                    Spacer(Modifier.height(12.dp))
                    ChoiceRow(
                        options  = TextScale.entries.map { it to stringResource(it.label) },
                        selected = state.textScale,
                        onSelect = vm::setTextScale,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            SettingsCard(isDark) {
                ToggleRow(
                    icon     = Icons.Outlined.FontDownload,
                    title    = "DM Serif + Inter Tight",
                    subtitle = stringResource(R.string.font_info),
                    checked  = state.useCustomFont,
                    onCheckedChange = vm::setUseCustomFont,
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── BOOKMARKS ─────────────────────────────────────────────────────
            SectionLabel(stringResource(R.string.section_bookmarks))
            Spacer(Modifier.height(8.dp))
            SettingsCard(isDark) {
                ToggleRow(
                    icon     = Icons.Outlined.OpenInBrowser,
                    title    = stringResource(R.string.open_externally),
                    subtitle = stringResource(R.string.open_externally_info),
                    checked  = state.openExternally,
                    onCheckedChange = vm::setOpenExternally,
                )
            }

            Spacer(Modifier.height(16.dp))
            SettingsCard(isDark) {
                ToggleRow(
                    icon     = Icons.Outlined.Description,
                    title    = stringResource(R.string.fetch_page_info),
                    subtitle = stringResource(R.string.fetch_page_info_info),
                    checked  = state.fetchPageInfo,
                    onCheckedChange = vm::setFetchPageInfo,
                )
            }

            Spacer(Modifier.height(16.dp))
            SettingsCard(isDark) {
                ToggleRow(
                    icon     = Icons.Outlined.Delete,
                    title    = stringResource(R.string.confirm_delete),
                    subtitle = stringResource(R.string.confirm_delete_info),
                    checked  = state.confirmDelete,
                    onCheckedChange = vm::setConfirmDelete,
                )
            }

            Spacer(Modifier.height(24.dp))
            SectionLabel(stringResource(R.string.section_integrations))
            Spacer(Modifier.height(8.dp))
            SettingsCard(isDark) {
                ToggleRow(
                    icon     = Icons.Outlined.Alarm,
                    title    = "Tasks.org",
                    subtitle = if (state.tasksInstalled)
                        stringResource(R.string.tasks_info)
                    else
                        stringResource(R.string.tasks_missing),
                    checked  = state.tasksEnabled,
                    enabled  = state.tasksInstalled,
                    onCheckedChange = vm::toggleTasks,
                )
            }

            Spacer(Modifier.height(24.dp))

            // ── SYNC ──────────────────────────────────────────────────────────
            SectionLabel(stringResource(R.string.section_sync))
            Spacer(Modifier.height(8.dp))
            SettingsCard(isDark) {
                ToggleRow(
                    icon     = Icons.Outlined.CloudSync,
                    title    = stringResource(R.string.background_sync),
                    subtitle = stringResource(R.string.background_sync_info, SyncWorker.INTERVAL_HOURS.toInt()),
                    checked  = state.backgroundSync,
                    onCheckedChange = vm::setBackgroundSync,
                )
            }

            Spacer(Modifier.height(16.dp))
            SettingsCard(isDark) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.manual_sync),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground)
                        Text(
                            when {
                                state.isSyncing        -> stringResource(R.string.syncing)
                                state.syncFailed       -> stringResource(R.string.sync_failed_short)
                                state.lastSync == null -> stringResource(R.string.never_synced)
                                else                   -> stringResource(
                                    R.string.last_synced,
                                    DateUtils.formatDateTime(context, state.lastSync!!,
                                        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME),
                                )
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.isSyncing) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                    } else {
                        IconButton(onClick = vm::sync) {
                            Icon(Icons.Outlined.Sync, stringResource(R.string.sync_now),
                                tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // ── SUPPORT ───────────────────────────────────────────────────────
            SectionLabel(stringResource(R.string.section_support))
            Spacer(Modifier.height(8.dp))
            SettingsCard(isDark) {
                ToggleRow(
                    icon     = Icons.Outlined.SystemUpdate,
                    title    = stringResource(R.string.update_check),
                    subtitle = stringResource(R.string.update_check_info),
                    checked  = update.enabled,
                    onCheckedChange = vm::setUpdateCheck,
                )
            }

            Spacer(Modifier.height(16.dp))
            SettingsCard(isDark) {
                Column {
                    if (update.enabled) {
                        SupportRow(
                            icon     = Icons.Outlined.Info,
                            title    = stringResource(R.string.version, update.installed),
                            subtitle = update.available?.let { stringResource(R.string.update_available, it) }
                                ?: stringResource(when {
                                    update.isChecking    -> R.string.update_checking
                                    update.failed        -> R.string.update_failed
                                    update.checkedBefore -> R.string.update_none
                                    else                 -> R.string.update_check_now
                                }),
                            onClick  = {
                                if (update.available == null) vm.checkForUpdate()
                                else openInBrowser(context, UpdateChecker.DOWNLOAD_PAGE)
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                    SupportRow(
                        icon     = Icons.Outlined.Code,
                        title    = stringResource(R.string.view_on_github),
                        subtitle = stringResource(R.string.view_on_github_info),
                        onClick  = { openInBrowser(context, UpdateChecker.PROJECT_PAGE) },
                    )
                }
            }

            Spacer(Modifier.height(32.dp))
            Text(
                stringResource(R.string.credits),
                style     = MaterialTheme.typography.labelSmall,
                color     = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier  = Modifier.fillMaxWidth().padding(bottom = 24.dp),
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style    = MaterialTheme.typography.labelSmall,
        color    = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@Composable
private fun CardTitle(icon: ImageVector, @StringRes title: Int, @StringRes subtitle: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null,
            tint     = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(stringResource(title),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground)
            Text(stringResource(subtitle),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Options side by side, exactly one of them selected. */
@Composable
private fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .choice(value == selected) { onSelect(value) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (value == selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun Modifier.choice(selected: Boolean, onClick: () -> Unit): Modifier = this
    .clip(RoundedCornerShape(10.dp))
    .background(
        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    )
    .border(
        width = 1.dp,
        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                else MaterialTheme.colorScheme.outline,
        shape = RoundedCornerShape(10.dp),
    )
    .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)

/** Shows the logo on the background and in the colors of [profile], with its glow. */
@Composable
private fun ProfileTile(
    profile: ColorProfile,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CompositionLocalProvider(LocalColorProfile provides profile) {
        val colors = palette
        val shape  = RoundedCornerShape(14.dp)
        Column(
            modifier = modifier
                .clip(shape)
                .background(colors.background)
                .background(Brush.radialGradient(listOf(colors.accent.copy(alpha = 0.28f), Color.Transparent)))
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) colors.accent else colors.accent.copy(alpha = 0.2f),
                    shape = shape,
                )
                .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppLogoMark(Modifier.height(36.dp))
            Text(
                stringResource(profile.label),
                style     = MaterialTheme.typography.labelSmall,
                color     = if (selected) colors.accent else colors.textDim,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SettingsCard(isDark: Boolean, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().appCard(isDark = isDark, cornerRadius = 16.dp)) {
        content()
    }
}

@Composable
private fun SupportRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    TextButton(
        onClick  = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        Icon(icon, null,
            tint     = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title,
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.bodyMedium)
            Text(subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment     = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, null,
                tint     = if (enabled) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (enabled) MaterialTheme.colorScheme.onBackground
                            else MaterialTheme.colorScheme.onSurfaceVariant)
                Text(subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked         = checked,
            enabled         = enabled,
            onCheckedChange = onCheckedChange,
            colors          = SwitchDefaults.colors(
                checkedThumbColor   = MaterialTheme.colorScheme.primary,
                checkedTrackColor   = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        )
    }
}
