package io.github.vossiversuchtsmal.bkmrks.data.repository

import io.github.vossiversuchtsmal.bkmrks.auth.AuthManager
import io.github.vossiversuchtsmal.bkmrks.data.local.BookmarkDao
import io.github.vossiversuchtsmal.bkmrks.data.local.BookmarkEntity
import io.github.vossiversuchtsmal.bkmrks.data.local.FolderDao
import io.github.vossiversuchtsmal.bkmrks.data.local.FolderEntity
import io.github.vossiversuchtsmal.bkmrks.network.BookmarksApiClient
import io.github.vossiversuchtsmal.bkmrks.data.searchKey
import io.github.vossiversuchtsmal.bkmrks.data.tagList
import io.github.vossiversuchtsmal.bkmrks.settings.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BookmarkRepository @Inject constructor(
    private val bookmarkDao: BookmarkDao,
    private val folderDao: FolderDao,
    private val apiClient: BookmarksApiClient,
    private val authManager: AuthManager,
    private val preferences: AppPreferences,
) {
    // Outlives the screens: closing the editor must not cancel an upload half way
    private val scope     = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // Two syncs at the same time would upload new bookmarks twice
    private val syncMutex = Mutex()

    fun observeAll(): Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    fun observeTags(): Flow<List<String>> = bookmarkDao.observeAll().map { bookmarks ->
        bookmarks.flatMap { it.tagList() }.distinct().sortedBy { it.searchKey() }
    }.distinctUntilChanged().flowOn(Dispatchers.Default)
    fun observeFolders(): Flow<List<FolderEntity>> = folderDao.observeAll()

    suspend fun getById(id: Long): BookmarkEntity? = withContext(Dispatchers.IO) {
        bookmarkDao.getById(id)
    }

    suspend fun saveLocal(entity: BookmarkEntity) = withContext(Dispatchers.IO) {
        bookmarkDao.upsert(entity.copy(isDirty = true))
    }

    suspend fun markForDelete(id: Long) = withContext(Dispatchers.IO) {
        val existing = bookmarkDao.getById(id) ?: return@withContext
        bookmarkDao.upsert(existing.copy(isPendingDelete = true))
    }

    suspend fun createFolder(title: String, parentId: Long = -1): Result<FolderEntity> =
        withContext(Dispatchers.IO) {
            runCatching {
                val creds = authManager.credentials.firstOrNull() ?: error("Not logged in")
                val folder = apiClient.createFolder(creds, title, parentId)
                folderDao.upsert(folder)
                folder
            }
        }

    fun syncInBackground() { scope.launch { sync() } }

    suspend fun sync(): Result<Unit> = scope.async { syncMutex.withLock { runSync() } }.await()

    private suspend fun runSync(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val creds = authManager.credentials.firstOrNull() ?: return@runCatching

            // 1. Push dirty local changes
            for (dirty in bookmarkDao.getDirty()) {
                if (dirty.id < 0) {
                    val created = apiClient.createBookmark(creds, dirty)
                    bookmarkDao.deleteById(dirty.id)
                    bookmarkDao.upsert(created.copy(isDirty = false))
                } else {
                    apiClient.updateBookmark(creds, dirty)
                    bookmarkDao.upsert(dirty.copy(isDirty = false))
                }
            }

            // 2. Push pending deletes
            for (pending in bookmarkDao.getPendingDelete()) {
                if (pending.id > 0) apiClient.deleteBookmark(creds, pending.id)
                bookmarkDao.deleteById(pending.id)
            }

            // 3. Pull folders
            val folders = apiClient.fetchFolders(creds)
            folderDao.replaceAll(folders)
            val folderNames = folders.associate { it.id to it.title }

            // 4. Pull bookmarks — delete anything no longer on the server and keep
            //    whatever was changed on the device in the meantime
            val remote    = apiClient.fetchAllBookmarks(creds)
            val remoteIds = remote.mapTo(HashSet()) { it.id }
            bookmarkDao.getCleanIds().filterNot { it in remoteIds }.chunked(500)
                .forEach { bookmarkDao.deleteClean(it) }
            val changed = bookmarkDao.getLocallyChangedIds().toSet()
            bookmarkDao.upsertAll(
                remote.filterNot { it.id in changed }
                    .map { it.copy(folderName = folderNames[it.folderId].orEmpty()) }
            )

            preferences.setLastSync(System.currentTimeMillis())
        }
    }

    suspend fun clearLocalData() = withContext(Dispatchers.IO) {
        bookmarkDao.deleteAll()
        folderDao.deleteAll()
        preferences.clearLastSync()
    }
}
