package io.github.vossiversuchtsmal.bkmrks.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.data.FolderNode
import io.github.vossiversuchtsmal.bkmrks.data.FolderTree
import io.github.vossiversuchtsmal.bkmrks.data.byIndexLetter
import io.github.vossiversuchtsmal.bkmrks.data.local.FolderEntity
import io.github.vossiversuchtsmal.bkmrks.ui.theme.LocalIsDark
import io.github.vossiversuchtsmal.bkmrks.ui.theme.appCard
import io.github.vossiversuchtsmal.bkmrks.ui.theme.appChip

/** Selectable pill, used for letters, tags and filters. */
@Composable
fun PillChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .appChip(isDark = LocalIsDark.current, selected = selected)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            style    = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color    = if (selected) MaterialTheme.colorScheme.primary
                       else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LetterRow(
    letters: Collection<Char>,
    open: Char?,
    contentPadding: PaddingValues,
    onClick: (Char) -> Unit,
) {
    LazyRow(
        contentPadding        = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier              = Modifier.fillMaxWidth(),
    ) {
        items(letters.toList()) { letter ->
            PillChip(letter.toString(), selected = letter == open) { onClick(letter) }
        }
    }
}

/**
 * Folders by first letter. Tapping a letter opens its folders below; folders with
 * subfolders open further. Subfolders appear under their parent, whatever their own letter.
 */
@Composable
fun FolderLetterIndex(
    folders: List<FolderEntity>,
    selectedId: Long?,
    onSelect: (FolderEntity) -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 0.dp,
) {
    val byLetter = remember(folders) { FolderTree.build(folders).byIndexLetter { it.folder.title } }
    var open     by remember { mutableStateOf<Char?>(null) }
    var expanded by remember { mutableStateOf(emptySet<Long>()) }

    Column(modifier) {
        LetterRow(
            letters        = byLetter.keys,
            open           = open,
            contentPadding = PaddingValues(horizontal = horizontalPadding),
            onClick        = { open = if (open == it) null else it },
        )
        val rows = remember(byLetter, open, expanded) {
            buildList<Pair<FolderNode, Int>> {
                fun visit(node: FolderNode, depth: Int) {
                    add(node to depth)
                    if (node.folder.id in expanded) node.children.forEach { visit(it, depth + 1) }
                }
                open?.let { byLetter[it] }?.forEach { visit(it, 0) }
            }
        }
        AnimatedVisibility(rows.isNotEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .padding(top = 8.dp)
                    .fillMaxWidth()
                    .heightIn(max = 280.dp)
                    .appCard(isDark = LocalIsDark.current),
            ) {
                items(rows, key = { it.first.folder.id }) { (node, depth) ->
                    FolderRow(
                        node       = node,
                        depth      = depth,
                        selected   = node.folder.id == selectedId,
                        isExpanded = node.folder.id in expanded,
                        onSelect   = { onSelect(node.folder) },
                        onToggle   = {
                            val id = node.folder.id
                            expanded = if (id in expanded) expanded - id else expanded + id
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderRow(
    node: FolderNode,
    depth: Int,
    selected: Boolean,
    isExpanded: Boolean,
    onSelect: () -> Unit,
    onToggle: () -> Unit,
) {
    val color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .heightIn(min = 48.dp)
            .padding(start = 14.dp + 18.dp * depth.coerceAtMost(6)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (isExpanded) Icons.Outlined.FolderOpen else Icons.Outlined.Folder, null,
            tint     = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            node.folder.title,
            style    = MaterialTheme.typography.bodyMedium,
            color    = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Icons.Outlined.Check, null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
        }
        if (node.children.isNotEmpty()) {
            IconButton(onClick = onToggle) {
                Icon(
                    if (isExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = stringResource(
                        if (isExpanded) R.string.collapse_subfolders else R.string.expand_subfolders,
                        node.folder.title,
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** All tags by first letter; tapping a letter shows every tag that starts with it. */
@Composable
fun TagLetterIndex(tags: List<String>, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val byLetter = remember(tags) { tags.byIndexLetter { it } }
    var open by remember { mutableStateOf<Char?>(null) }
    Column(modifier) {
        LetterRow(byLetter.keys, open, PaddingValues(0.dp)) { open = if (open == it) null else it }
        val shown = open?.let { byLetter[it] }.orEmpty()
        AnimatedVisibility(shown.isNotEmpty()) {
            TagCloud(shown, onSelect, Modifier.padding(top = 8.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagCloud(tags: List<String>, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement   = Arrangement.spacedBy(8.dp),
    ) {
        tags.forEach { tag -> PillChip(tag, selected = false) { onSelect(tag) } }
    }
}
