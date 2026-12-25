package io.github.vossiversuchtsmal.bkmrks.ui.screens.list

import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.data.local.BookmarkEntity
import io.github.vossiversuchtsmal.bkmrks.ui.components.CertificateDialog
import io.github.vossiversuchtsmal.bkmrks.ui.components.FaviconImage
import io.github.vossiversuchtsmal.bkmrks.ui.components.FolderLetterIndex
import io.github.vossiversuchtsmal.bkmrks.ui.components.PillChip
import io.github.vossiversuchtsmal.bkmrks.ui.components.PreviewImage
import io.github.vossiversuchtsmal.bkmrks.ui.openInBrowser
import io.github.vossiversuchtsmal.bkmrks.ui.shareBookmark
import io.github.vossiversuchtsmal.bkmrks.ui.theme.*
import io.github.vossiversuchtsmal.bkmrks.update.UpdateChecker

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun BookmarkListScreen(
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpen: (Long) -> Unit,
    onSettings: () -> Unit,
    vm: BookmarkListViewModel = hiltViewModel(),
) {
    val state by vm.uiState.collectAsState()
    val tags  by vm.tags.collectAsState()
    val newVersion by vm.newVersion.collectAsState()
    val isDark = state.isDark
    val context = LocalContext.current
    val folderTitle = state.selectedFolderId?.let { id -> state.folders.find { it.id == id }?.title }
    val open: (BookmarkEntity) -> Unit = { bookmark ->
        if (!state.openExternally || !openInBrowser(context, bookmark.url)) onOpen(bookmark.id)
    }

    LaunchedEffect(Unit) { vm.checkForUpdate() }

    vm.certificate?.let { CertificateDialog(it, vm::trustCertificate, vm::declineCertificate) }

    vm.pendingDelete?.let { bookmark ->
        AlertDialog(
            onDismissRequest = vm::cancelDelete,
            title = { Text(stringResource(R.string.delete_question)) },
            text  = {
                Text(
                    bookmark.title.ifBlank { bookmark.url },
                    style    = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            confirmButton = {
                TextButton(onClick = vm::confirmDelete) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = vm::cancelDelete) { Text(stringResource(R.string.cancel)) }
            },
            containerColor = palette.surface,
        )
    }

    val bgBrush = Brush.verticalGradient(listOf(palette.background, palette.surface, palette.surfaceHigh))

    val glowColor = palette.glow

    Box(modifier = Modifier.fillMaxSize()) {

        // ── Three-stop background ─────────────────────────────────────────────
        Box(modifier = Modifier.fillMaxSize().background(bgBrush))

        // ── Radial glow at top ────────────────────────────────────────────────
        Box(modifier = Modifier.fillMaxSize().topGlow(glowColor, centerY = 160.dp, radius = 300.dp))

        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top bar ───────────────────────────────────────────────────────
            // The status line sits below the logo/actions row, so its changing
            // length can never push the action icons off screen.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) { AppLogoHeader() }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = vm::sync) {
                            if (state.isSyncing) {
                                CircularProgressIndicator(
                                    color       = MaterialTheme.colorScheme.primary,
                                    modifier    = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(Icons.Outlined.Sync, stringResource(R.string.sync),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = vm::toggleViewMode) {
                            Icon(
                                if (state.useCardView) Icons.Outlined.ViewList else Icons.Outlined.ViewAgenda,
                                contentDescription = stringResource(if (state.useCardView) R.string.switch_to_list else R.string.switch_to_cards),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = vm::toggleTheme) {
                            Icon(
                                if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = stringResource(if (isDark) R.string.switch_to_light else R.string.switch_to_dark),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onSettings) {
                            Icon(Icons.Outlined.Settings, stringResource(R.string.settings),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${state.bookmarks.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        pluralStringResource(R.plurals.bookmarks, state.bookmarks.size) + " · " +
                            stringResource(if (state.isSyncing) R.string.status_syncing else R.string.status_synced),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // ── New version ───────────────────────────────────────────────────
            newVersion?.let { version ->
                UpdateBanner(
                    version   = version,
                    onOpen    = { openInBrowser(context, UpdateChecker.DOWNLOAD_PAGE) },
                    onDismiss = { vm.dismissUpdate(version) },
                )
                Spacer(Modifier.height(12.dp))
            }

            // ── Search pill with BasicTextField ───────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        if (isDark) Color.White.copy(alpha = 0.07f) else palette.surface
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Outlined.Search, null,
                        tint     = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (vm.searchText.isEmpty()) {
                            Text(
                                when {
                                    folderTitle != null       -> stringResource(R.string.search_in, folderTitle)
                                    state.selectedTag != null -> stringResource(R.string.search_in, "#${state.selectedTag}")
                                    else                      -> stringResource(R.string.search_hint)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value         = vm.searchText,
                            onValueChange = vm::onSearchChanged,
                            textStyle     = TextStyle(
                                color      = MaterialTheme.colorScheme.onBackground,
                                fontSize   = 14.sp,
                                fontFamily = FontFamily.SansSerif,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            singleLine  = true,
                            modifier    = Modifier.fillMaxWidth(),
                        )
                    }
                    if (vm.searchText.isNotEmpty()) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.clear_search),
                            tint     = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp).clickable { vm.onSearchChanged("") })
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── Tag chips ─────────────────────────────────────────────────────
            if (tags.isNotEmpty()) {
                LazyRow(
                    contentPadding        = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier              = Modifier.fillMaxWidth(),
                ) {
                    item {
                        PillChip(stringResource(R.string.filter_all), state.selectedTag == null && state.selectedFolderId == null) {
                            vm.onTagSelected(null)
                        }
                    }
                    items(tags) { tag ->
                        PillChip(tag, state.selectedTag == tag) { vm.onTagSelected(tag) }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // ── Folders by first letter ───────────────────────────────────────
            if (state.folders.isNotEmpty()) {
                FolderLetterIndex(
                    folders           = state.folders,
                    selectedId        = state.selectedFolderId,
                    onSelect          = { vm.onFolderSelected(it.id) },
                    horizontalPadding = 20.dp,
                )
                Spacer(Modifier.height(12.dp))
            }

            // ── Sync error ────────────────────────────────────────────────────
            state.syncError?.let { err ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.error.copy(alpha = 0.15f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.sync_failed, err), modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                    IconButton(onClick = vm::dismissSyncError, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Outlined.Close, null, tint = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // ── List ──────────────────────────────────────────────────────────
            if (state.bookmarks.isEmpty() && !state.isSyncing) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(if (state.searchQuery.isNotBlank()) R.string.no_results else R.string.no_bookmarks),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            } else {
                LazyColumn(
                    contentPadding      = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier            = Modifier.fillMaxSize(),
                ) {
                    // Section header with badge count
                    item {
                        val headerLabel = when {
                            state.selectedFolderId != null ->
                                folderTitle ?: stringResource(R.string.folder)
                            state.selectedTag != null -> "#${state.selectedTag}"
                            state.searchQuery.isNotBlank() -> stringResource(R.string.results)
                            else -> stringResource(R.string.all_bookmarks)
                        }
                        SectionHeader(
                            label  = headerLabel,
                            count  = state.bookmarks.size,
                            isDark = isDark,
                        )
                    }
                    items(state.bookmarks, key = { it.id }) { bookmark ->
                        if (state.useCardView) {
                            BookmarkPreviewCard(
                                bookmark         = bookmark,
                                isDark           = isDark,
                                serverUrl        = state.serverUrl,
                                authHeader       = state.authHeader,
                                selectedFolderId = state.selectedFolderId,
                                onClick          = { open(bookmark) },
                                onEdit           = { onEdit(bookmark.id) },
                                onDelete         = { vm.onDeleteBookmark(bookmark) },
                            )
                        } else {
                            BookmarkCard(
                                bookmark         = bookmark,
                                isDark           = isDark,
                                serverUrl        = state.serverUrl,
                                authHeader       = state.authHeader,
                                selectedFolderId = state.selectedFolderId,
                                onClick          = { open(bookmark) },
                                onEdit           = { onEdit(bookmark.id) },
                                onDelete         = { vm.onDeleteBookmark(bookmark) },
                            )
                        }
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }

        // ── FAB ───────────────────────────────────────────────────────────────
        FloatingActionButton(
            onClick        = onAdd,
            modifier       = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 24.dp, bottom = 24.dp),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor   = MaterialTheme.colorScheme.onPrimary,
            shape          = RoundedCornerShape(18.dp),
        ) {
            Icon(Icons.Outlined.Add, stringResource(R.string.add_bookmark), modifier = Modifier.size(28.dp))
        }
    }
}

// ── New version ──────────────────────────────────────────────────────────────

@Composable
private fun UpdateBanner(version: String, onOpen: () -> Unit, onDismiss: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            .clickable(onClick = onOpen)
            .padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.SystemUpdate, null,
            tint     = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(stringResource(R.string.update_available, version),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground)
            Text(stringResource(R.string.update_open),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Outlined.Close, stringResource(R.string.update_dismiss),
                tint     = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp))
        }
    }
}

// ── Logo header (uses AppLogo composable) ────────────────────────────────────

@Composable
private fun AppLogoHeader() {
    io.github.vossiversuchtsmal.bkmrks.ui.components.AppLogo(modifier = Modifier.height(44.dp))
}

// ── Section header with badge count ──────────────────────────────────────────

@Composable
private fun SectionHeader(label: String, count: Int, isDark: Boolean) {
    Row(
        modifier              = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.15f else 0.10f))
                .padding(horizontal = 7.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                count.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun ShareMenuItem(bookmark: BookmarkEntity, onClick: () -> Unit) {
    val context = LocalContext.current
    DropdownMenuItem(
        text        = { Text(stringResource(R.string.share)) },
        onClick     = { onClick(); shareBookmark(context, bookmark.title, bookmark.url) },
        leadingIcon = { Icon(Icons.Outlined.Share, null) },
    )
}

// ── Bookmark card ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookmarkCard(
    bookmark: BookmarkEntity,
    isDark: Boolean,
    serverUrl: String,
    authHeader: String,
    selectedFolderId: Long?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val tagList  = remember(bookmark.tags) {
        bookmark.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
    val showFolderPill = selectedFolderId != null && bookmark.folderName.isNotBlank()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .appCard(isDark = isDark)
            .combinedClickable(onClick = onClick, onLongClick = { showMenu = true })
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier              = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment     = Alignment.Top,
        ) {
            // Favicon with initial fallback
            FaviconImage(
                bookmarkId = bookmark.id,
                serverUrl  = serverUrl,
                authHeader = authHeader,
                title      = bookmark.title.ifBlank { bookmark.url },
                size       = 38.dp,
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text     = bookmark.title.ifBlank { bookmark.url },
                    style    = MaterialTheme.typography.titleLarge,
                    color    = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text     = Uri.parse(bookmark.url).host ?: bookmark.url,
                    style    = MaterialTheme.typography.labelMedium,
                    color    = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (tagList.isNotEmpty() || showFolderPill) {
                    Spacer(Modifier.height(7.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (showFolderPill) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Outlined.Folder,
                                    contentDescription = null,
                                    tint     = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    bookmark.folderName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                )
                            }
                        }
                        tagList.take(4).forEach { tag ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    tag,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.MoreVert, stringResource(R.string.more),
                            tint     = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text        = { Text(stringResource(R.string.edit)) },
                            onClick     = { showMenu = false; onEdit() },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                        )
                        ShareMenuItem(bookmark, onClick = { showMenu = false })
                        DropdownMenuItem(
                            text        = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                            onClick     = { showMenu = false; onDelete() },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        )
                    }
                }
            }
        }
    }
}

// ── Bookmark preview card (card view mode) ────────────────────────────────────

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BookmarkPreviewCard(
    bookmark: BookmarkEntity,
    isDark: Boolean,
    serverUrl: String,
    authHeader: String,
    selectedFolderId: Long?,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    var showMenu by remember { mutableStateOf(false) }
    val tagList  = remember(bookmark.tags) {
        bookmark.tags.split(",").map { it.trim() }.filter { it.isNotBlank() }
    }
    val showFolderPill = selectedFolderId != null && bookmark.folderName.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .appCard(isDark = isDark)
            .combinedClickable(onClick = onClick, onLongClick = { showMenu = true }),
    ) {
        PreviewImage(
            bookmarkId = bookmark.id,
            serverUrl  = serverUrl,
            authHeader = authHeader,
            title      = bookmark.title.ifBlank { bookmark.url },
            height     = 160.dp,
            modifier   = Modifier
                .fillMaxWidth()
                .height(160.dp),
        )

        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text     = bookmark.title.ifBlank { bookmark.url },
                        style    = MaterialTheme.typography.titleLarge,
                        color    = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (bookmark.description.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text     = bookmark.description,
                            style    = MaterialTheme.typography.bodyMedium,
                            color    = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Box {
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.MoreVert, stringResource(R.string.more),
                            tint     = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                        DropdownMenuItem(
                            text        = { Text(stringResource(R.string.edit)) },
                            onClick     = { showMenu = false; onEdit() },
                            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                        )
                        ShareMenuItem(bookmark, onClick = { showMenu = false })
                        DropdownMenuItem(
                            text        = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                            onClick     = { showMenu = false; onDelete() },
                            leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = MaterialTheme.colorScheme.error) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FaviconImage(
                    bookmarkId = bookmark.id,
                    serverUrl  = serverUrl,
                    authHeader = authHeader,
                    title      = bookmark.title.ifBlank { bookmark.url },
                    size       = 16.dp,
                )
                Text(
                    text     = Uri.parse(bookmark.url).host ?: bookmark.url,
                    style    = MaterialTheme.typography.labelMedium,
                    color    = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (tagList.isNotEmpty() || showFolderPill) {
                Spacer(Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    if (showFolderPill) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Folder,
                                contentDescription = null,
                                tint     = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                bookmark.folderName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            )
                        }
                    }
                    tagList.take(4).forEach { tag ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f))
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                        ) {
                            Text(
                                tag,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
    }
}
