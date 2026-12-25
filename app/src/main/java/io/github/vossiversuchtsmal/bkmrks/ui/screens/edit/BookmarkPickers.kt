package io.github.vossiversuchtsmal.bkmrks.ui.screens.edit

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.data.FolderTree
import io.github.vossiversuchtsmal.bkmrks.data.local.FolderEntity
import io.github.vossiversuchtsmal.bkmrks.data.searchKey
import io.github.vossiversuchtsmal.bkmrks.ui.components.FolderLetterIndex
import io.github.vossiversuchtsmal.bkmrks.ui.components.TagCloud
import io.github.vossiversuchtsmal.bkmrks.ui.components.TagLetterIndex
import kotlinx.coroutines.delay

private const val PATH_SEPARATOR = " › "

/** Space kept free below a search field, so that the results show above the keyboard. */
private val RESULTS_HEIGHT = 160.dp
private const val SETTLE_MILLIS = 120L

/** Chosen tags, a text field, and all existing tags: by letter, or matching what is typed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagEditor(
    tags: List<String>,
    allTags: List<String>,
    input: String,
    onInput: (String) -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val available = remember(allTags, tags) { allTags - tags.toSet() }
    val query     = input.trim().searchKey()
    val matches   = remember(available, query) {
        if (query.isEmpty()) emptyList()
        else available.filter { query in it.searchKey() }
            .sortedBy { !it.searchKey().startsWith(query) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (tags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement   = Arrangement.spacedBy(6.dp),
            ) {
                tags.forEach { tag ->
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .clickable { onRemove(tag) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment     = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(tag, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary)
                        Icon(Icons.Outlined.Close, stringResource(R.string.remove_tag, tag),
                            tint     = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        PickerTextField(
            value       = input,
            onValue     = onInput,
            placeholder = stringResource(R.string.tag_hint),
            onDone      = { onAdd(input) },
            trailing    = if (input.isBlank()) null else ({
                IconButton(onClick = { onAdd(input) }) {
                    Icon(Icons.Outlined.Add, stringResource(R.string.add_tag),
                        tint = MaterialTheme.colorScheme.primary)
                }
            }),
        )
        if (query.isEmpty()) TagLetterIndex(available, onAdd)
        else if (matches.isNotEmpty()) TagCloud(matches, onAdd)
    }
}

/** Shows the chosen folder and opens below: by letter with subfolders, or by search. */
@Composable
fun FolderPicker(
    folders: List<FolderEntity>,
    selectedId: Long,
    onSelect: (Long) -> Unit,
    onNewFolder: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var search   by remember { mutableStateOf("") }
    val selected = remember(folders, selectedId) { FolderTree.path(folders, selectedId) }
    val select: (Long) -> Unit = { id ->
        onSelect(id)
        expanded = false
        search = ""
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
    ) {
        PickerRow(
            icon     = Icons.Outlined.Folder,
            text     = if (selected.isEmpty()) stringResource(R.string.no_folder)
                       else selected.joinToString(PATH_SEPARATOR),
            onClick  = { expanded = !expanded },
            trailing = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
        )
        if (expanded) Column(
            modifier            = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (folders.isNotEmpty()) {
                PickerTextField(search, { search = it }, stringResource(R.string.search_folder))
            }
            if (search.isBlank()) {
                FolderLetterIndex(folders, selectedId, onSelect = { select(it.id) })
            } else {
                val matches = remember(folders, search) {
                    val query = search.trim().searchKey()
                    folders.filter { query in it.title.searchKey() }
                        .map { it.id to FolderTree.path(folders, it.id).joinToString(PATH_SEPARATOR) }
                        .sortedBy { it.second.searchKey() }
                }
                if (matches.isEmpty()) {
                    Text(stringResource(R.string.no_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LazyColumn(Modifier.heightIn(max = 280.dp)) {
                    items(matches, key = { it.first }) { (id, path) ->
                        PickerRow(Icons.Outlined.Folder, path, onClick = { select(id) })
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            PickerRow(Icons.Outlined.FolderOff, stringResource(R.string.no_folder), onClick = { select(-1L) })
            PickerRow(Icons.Outlined.CreateNewFolder, stringResource(R.string.new_folder), onClick = onNewFolder)
        }
    }
}

@Composable
private fun PickerRow(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    trailing: ImageVector? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Text(
            text,
            style    = MaterialTheme.typography.bodyMedium,
            color    = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        trailing?.let { Icon(it, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PickerTextField(
    value: String,
    onValue: (String) -> Unit,
    placeholder: String,
    onDone: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val intoView = remember { BringIntoViewRequester() }
    var focused by remember { mutableStateOf(false) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val keyboardHeight = WindowInsets.ime.getBottom(density)
    // In landscape there is only room for the field itself
    val hasRoom = LocalConfiguration.current.screenHeightDp >= 480
    LaunchedEffect(focused, keyboardHeight, value, size) {
        if (focused && hasRoom && keyboardHeight > 0) {
            // The keyboard slides in and the results change; scroll once the layout has settled
            delay(SETTLE_MILLIS)
            val results = with(density) { RESULTS_HEIGHT.toPx() }
            intoView.bringIntoView(Rect(0f, 0f, size.width.toFloat(), size.height + results))
        }
    }
    OutlinedTextField(
        value           = value,
        onValueChange   = onValue,
        placeholder     = {
            Text(placeholder, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
        trailingIcon    = trailing,
        singleLine      = true,
        modifier        = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(intoView)
            .onSizeChanged { size = it }
            .onFocusChanged { focused = it.isFocused },
        shape           = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = if (onDone == null) KeyboardActions.Default else KeyboardActions(onDone = { onDone() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor   = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedTextColor     = MaterialTheme.colorScheme.onBackground,
            unfocusedTextColor   = MaterialTheme.colorScheme.onBackground,
            cursorColor          = MaterialTheme.colorScheme.primary,
        ),
    )
}
