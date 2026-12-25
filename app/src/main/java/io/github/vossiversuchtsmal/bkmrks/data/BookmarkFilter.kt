package io.github.vossiversuchtsmal.bkmrks.data

import io.github.vossiversuchtsmal.bkmrks.data.local.BookmarkEntity
import io.github.vossiversuchtsmal.bkmrks.data.local.FolderEntity
import java.text.Normalizer

private val COMBINING_MARKS = Regex("\\p{Mn}+")

/** Lower case without accents, so "uber" finds "Über" and vice versa. */
fun String.searchKey(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(COMBINING_MARKS, "").lowercase()

fun BookmarkEntity.tagList(): List<String> =
    tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }

object BookmarkFilter {

    /**
     * Applies the tag or folder filter first and searches within the result.
     * Every word of [query] has to occur somewhere in the bookmark. Title matches come
     * first; within the same rank the order of [bookmarks] is kept.
     */
    fun apply(
        bookmarks: List<BookmarkEntity>,
        folders: List<FolderEntity>,
        query: String,
        tag: String?,
        folderId: Long?,
    ): List<BookmarkEntity> {
        val folderIds = folderId?.let { FolderTree.withDescendants(folders, it) }
        val scoped = bookmarks.filter { bm ->
            (tag == null || tag in bm.tagList()) && (folderIds == null || bm.folderId in folderIds)
        }

        val words = query.searchKey().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return scoped

        return scoped.mapNotNull { bm ->
            val title = bm.title.searchKey()
            val rest  = "${bm.url}\n${bm.tags}\n${bm.folderName}\n${bm.description}".searchKey()
            if (!words.all { it in title || it in rest }) return@mapNotNull null
            val rank = when {
                title.startsWith(words.first()) && words.all { it in title } -> 0
                words.all { it in title }                                    -> 1
                words.any { it in title }                                    -> 2
                else                                                         -> 3
            }
            rank to bm
        }.sortedBy { it.first }.map { it.second }
    }
}
