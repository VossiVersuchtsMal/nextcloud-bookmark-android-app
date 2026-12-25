package io.github.vossiversuchtsmal.bkmrks.ui.screens.edit

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.data.FolderTree
import io.github.vossiversuchtsmal.bkmrks.network.PageInfoFetcher
import io.github.vossiversuchtsmal.bkmrks.ui.components.RemindMeButton
import io.github.vossiversuchtsmal.bkmrks.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditBookmarkScreen(
    prefillUrl:   String? = null,
    prefillTitle: String? = null,
    tasksEnabled: Boolean = false,
    onSaved:   () -> Unit,
    onDismiss: () -> Unit,
    vm: EditBookmarkViewModel = hiltViewModel(),
) {
    val state by vm.uiState.collectAsState()
    val isDark = LocalIsDark.current
    val isEdit = state.id != NEW
    val savedMessage = stringResource(if (isEdit) R.string.bookmark_updated else R.string.bookmark_saved)
    val keyboardController = LocalSoftwareKeyboardController.current
    val snackbarHostState = remember { SnackbarHostState() }

    // Handle back gesture / back button — dismiss like the X button
    BackHandler(enabled = !state.isSaved) { onDismiss() }

    val bgBrush = Brush.verticalGradient(listOf(palette.background, if (isDark) palette.surface else palette.surfaceHigh))

    LaunchedEffect(prefillUrl) {
        if (prefillUrl != null) vm.prefill(prefillUrl, prefillTitle)
    }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) {
            // Dismiss keyboard first so snackbar appears above it
            keyboardController?.hide()
            snackbarHostState.showSnackbar(message = savedMessage, duration = SnackbarDuration.Short)
            onSaved()
        }
    }

    // ── Replace own text with page info? ──────────────────────────────────────
    state.pendingInfo?.let { info ->
        AlertDialog(
            onDismissRequest = vm::keepOwnText,
            title = { Text(stringResource(R.string.replace_text)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (info.title.isNotEmpty()) {
                        Text(info.title, style = MaterialTheme.typography.titleMedium)
                    }
                    if (info.description.isNotEmpty()) {
                        Text(info.description, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::replaceWithPageInfo) { Text(stringResource(R.string.replace)) }
            },
            dismissButton = {
                TextButton(onClick = vm::keepOwnText) { Text(stringResource(R.string.keep)) }
            },
            containerColor = palette.surface,
        )
    }

    // ── New folder dialog ─────────────────────────────────────────────────────
    if (state.showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = vm::hideNewFolderDialog,
            title = { Text(stringResource(R.string.new_folder)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value         = state.newFolderName,
                        onValueChange = vm::onNewFolderNameChanged,
                        label         = { Text(stringResource(R.string.folder_name)) },
                        singleLine    = true,
                        isError       = state.folderError != null,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { vm.createFolder() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor   = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor     = MaterialTheme.colorScheme.onBackground,
                            unfocusedTextColor   = MaterialTheme.colorScheme.onBackground,
                            cursorColor          = MaterialTheme.colorScheme.primary,
                        ),
                    )
                    val parent = FolderTree.path(state.folders, state.folderId)
                    if (parent.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.onNewFolderInsideChanged(!state.newFolderInside) },
                        ) {
                            Checkbox(state.newFolderInside, vm::onNewFolderInsideChanged)
                            Text(
                                stringResource(R.string.create_inside, parent.joinToString(" › ")),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    state.folderError?.let {
                        Text(stringResource(it.message, it.detail), color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = vm::createFolder, enabled = !state.isCreatingFolder) {
                    if (state.isCreatingFolder) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                    } else {
                        Text(stringResource(R.string.create), color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = vm::hideNewFolderDialog) { Text(stringResource(R.string.cancel)) }
            },
            containerColor = palette.surface,
        )
    }

    // ── Main screen ───────────────────────────────────────────────────────────
    Scaffold(
        modifier       = Modifier.background(bgBrush),
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when {
                            prefillUrl != null -> stringResource(R.string.save_to_app)
                            isEdit             -> stringResource(R.string.edit_bookmark)
                            else               -> stringResource(R.string.add_bookmark)
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.cancel),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                actions = {
                    TextButton(
                        onClick  = vm::save,
                        enabled  = !state.isLoading && !state.isSaved,
                    ) {
                        if (state.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp, color = MaterialTheme.colorScheme.primary)
                        } else {
                            Text(stringResource(R.string.save), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                snackbar  = { data ->
                    Snackbar(
                        snackbarData   = data,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor   = MaterialTheme.colorScheme.onPrimary,
                        shape          = RoundedCornerShape(12.dp),
                    )
                }
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.error?.let {
                Text(stringResource(it.message, it.detail), color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall)
            }

            if (prefillUrl != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment     = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.Share, null,
                        tint     = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp))
                    Text(stringResource(R.string.shared_from_browser),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary)
                }
            }

            BookmarkTextField(state.url, vm::onUrlChanged, stringResource(R.string.url_label), "https://",
                keyboardType = KeyboardType.Uri)
            BookmarkTextField(state.title, vm::onTitleChanged, stringResource(R.string.title_label), stringResource(R.string.title_hint))
            BookmarkTextField(state.description, vm::onDescriptionChanged,
                stringResource(R.string.description_label), stringResource(R.string.description_hint), singleLine = false, minLines = 2)

            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = vm::reloadPageInfo,
                    enabled = !state.isFetching && PageInfoFetcher.parseUrl(state.url) != null,
                ) {
                    if (state.isFetching) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (state.isFetching) R.string.page_info_loading else R.string.page_info_reload))
                }
                if (state.fetchFailed) {
                    Text(stringResource(R.string.page_info_none),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            SectionTitle(stringResource(R.string.tags))
            TagEditor(
                tags     = state.tags,
                allTags  = state.allTags,
                input    = state.tagInput,
                onInput  = vm::onTagInputChanged,
                onAdd    = { vm.addTag(it) },
                onRemove = { vm.removeTag(it) },
            )

            SectionTitle(stringResource(R.string.folder))
            FolderPicker(
                folders     = state.folders,
                selectedId  = state.folderId,
                onSelect    = { vm.onFolderSelected(it) },
                onNewFolder = { vm.showNewFolderDialog() },
            )

            RemindMeButton(
                bookmarkTitle = state.title,
                bookmarkUrl   = state.url,
                tasksEnabled  = tasksEnabled,
                iconOnly      = false,
            )

            Spacer(Modifier.height(48.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun BookmarkTextField(
    value:        String,
    onValue:      (String) -> Unit,
    label:        String,
    placeholder:  String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine:   Boolean = true,
    minLines:     Int = 1,
) {
    OutlinedTextField(
        value         = value,
        onValueChange = onValue,
        label         = { Text(label) },
        placeholder   = { Text(placeholder, color = MaterialTheme.colorScheme.onSurfaceVariant) },
        singleLine    = singleLine,
        minLines      = minLines,
        modifier      = Modifier.fillMaxWidth(),
        shape         = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedTextColor     = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor   = MaterialTheme.colorScheme.onBackground,
            cursorColor          = MaterialTheme.colorScheme.primary,
            focusedLabelColor    = MaterialTheme.colorScheme.primary,
            unfocusedLabelColor  = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}
