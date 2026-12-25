package io.github.vossiversuchtsmal.bkmrks.data

import io.github.vossiversuchtsmal.bkmrks.data.local.FolderEntity

data class FolderNode(val folder: FolderEntity, val children: List<FolderNode>)

object FolderTree {

    /** Folders whose parent is unknown are treated as top-level, so none can get lost. */
    fun build(folders: List<FolderEntity>): List<FolderNode> {
        val ids      = folders.mapTo(HashSet()) { it.id }
        val byParent = folders.groupBy { if (it.parentFolderId in ids) it.parentFolderId else ROOT }
        fun nodes(parent: Long): List<FolderNode> =
            byParent[parent].orEmpty()
                .sortedBy { it.title.searchKey() }
                .map { FolderNode(it, nodes(it.id)) }
        return nodes(ROOT)
    }

    fun withDescendants(folders: List<FolderEntity>, id: Long): Set<Long> {
        val byParent = folders.groupBy { it.parentFolderId }
        val result   = linkedSetOf<Long>()
        val open     = ArrayDeque(listOf(id))
        while (open.isNotEmpty()) {
            val next = open.removeFirst()
            if (result.add(next)) byParent[next].orEmpty().forEach { open += it.id }
        }
        return result
    }

    /** Titles from the top-level folder down to [id]. */
    fun path(folders: List<FolderEntity>, id: Long): List<String> {
        val byId    = folders.associateBy { it.id }
        val visited = HashSet<Long>()
        val titles  = ArrayDeque<String>()
        var current = byId[id]
        while (current != null && visited.add(current.id)) {
            titles.addFirst(current.title)
            current = byId[current.parentFolderId]
        }
        return titles.toList()
    }

    private const val ROOT = -1L
}

/** Index letter of a name: A to Z, accents removed, "#" for everything else. */
fun indexLetter(name: String): Char =
    name.trim().searchKey().firstOrNull()?.uppercaseChar()?.takeIf { it in 'A'..'Z' } ?: '#'

/** Groups by [indexLetter], sorted A to Z with "#" last. */
fun <T> List<T>.byIndexLetter(name: (T) -> String): Map<Char, List<T>> =
    groupBy { indexLetter(name(it)) }
        .toSortedMap(compareBy<Char>({ it == '#' }, { it }))
        .mapValues { (_, items) -> items.sortedBy { name(it).searchKey() } }
