package io.github.vossiversuchtsmal.bkmrks.ui.screens.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vossiversuchtsmal.bkmrks.auth.AuthCredentials
import io.github.vossiversuchtsmal.bkmrks.auth.AuthManager
import io.github.vossiversuchtsmal.bkmrks.data.BookmarkFilter
import io.github.vossiversuchtsmal.bkmrks.data.local.BookmarkEntity
import io.github.vossiversuchtsmal.bkmrks.data.local.FolderEntity
import io.github.vossiversuchtsmal.bkmrks.data.repository.BookmarkRepository
import io.github.vossiversuchtsmal.bkmrks.network.CertificateTrust
import io.github.vossiversuchtsmal.bkmrks.network.ServerCertificate
import io.github.vossiversuchtsmal.bkmrks.settings.AppPreferences
import io.github.vossiversuchtsmal.bkmrks.tasks.TasksPreference
import io.github.vossiversuchtsmal.bkmrks.ui.theme.ThemeRepository
import io.github.vossiversuchtsmal.bkmrks.ui.theme.ViewModePreference
import io.github.vossiversuchtsmal.bkmrks.update.UpdateChecker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import okhttp3.Credentials
import javax.inject.Inject

data class ListUiState(
    val bookmarks: List<BookmarkEntity>  = emptyList(),
    val folders: List<FolderEntity>      = emptyList(),
    val selectedTag: String?             = null,
    val selectedFolderId: Long?          = null,
    val searchQuery: String              = "",
    val isSyncing: Boolean               = false,
    val syncError: String?               = null,
    val tasksEnabled: Boolean            = false,
    val isDark: Boolean                  = true,
    val serverUrl: String                = "",
    val authHeader: String               = "",
    val useCardView: Boolean             = false,
    val openExternally: Boolean          = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BookmarkListViewModel @Inject constructor(
    private val repo: BookmarkRepository,
    tasksPref: TasksPreference,
    private val themeRepo: ThemeRepository,
    private val authManager: AuthManager,
    private val viewModePref: ViewModePreference,
    private val preferences: AppPreferences,
    private val updates: UpdateChecker,
    private val certificateTrust: CertificateTrust,
) : ViewModel() {

    /**
     * Text shown in the search field. Must be updated synchronously: uiState only
     * emits after the DB query, and feeding that delayed value back into the text
     * field resets the cursor while typing.
     */
    var searchText by mutableStateOf("")
        private set

    /** Bookmark whose deletion the user still has to confirm. */
    var pendingDelete by mutableStateOf<BookmarkEntity?>(null)
        private set

    /** The server presents a certificate nobody has confirmed; the user has to decide. */
    var certificate by mutableStateOf<ServerCertificate?>(null)
        private set

    private data class Filters(
        val query: String   = "",
        val tag: String?    = null,
        val folderId: Long? = null,
    )

    private class Content(
        val bookmarks: List<BookmarkEntity>,
        val folders: List<FolderEntity>,
        val filters: Filters,
    )

    private class Settings(
        val tasks: Boolean,
        val dark: Boolean,
        val cardView: Boolean,
        val openExternally: Boolean,
        val credentials: AuthCredentials?,
    )

    private val _filters   = MutableStateFlow(Filters())
    private val _isSyncing = MutableStateFlow(false)
    private val _syncError = MutableStateFlow<String?>(null)

    private val content = combine(
        repo.observeAll(), repo.observeFolders(), _filters,
    ) { bookmarks, folders, filters -> Content(bookmarks, folders, filters) }
        .mapLatest { c ->
            val visible = BookmarkFilter.apply(
                c.bookmarks, c.folders, c.filters.query, c.filters.tag, c.filters.folderId,
            )
            Content(visible, c.folders, c.filters)
        }
        .flowOn(Dispatchers.Default)

    private val settings = combine(
        tasksPref.enabled, themeRepo.isDark, viewModePref.useCardView,
        preferences.openExternally, authManager.credentials,
    ) { tasks, dark, cardView, external, creds -> Settings(tasks, dark, cardView, external, creds) }

    val uiState: StateFlow<ListUiState> = combine(
        content, settings, _isSyncing, _syncError,
    ) { content, settings, syncing, error ->
        ListUiState(
            bookmarks        = content.bookmarks,
            folders          = content.folders,
            selectedTag      = content.filters.tag,
            selectedFolderId = content.filters.folderId,
            searchQuery      = content.filters.query,
            isSyncing        = syncing,
            syncError        = error,
            tasksEnabled     = settings.tasks,
            isDark           = settings.dark,
            serverUrl        = settings.credentials?.serverUrl?.trimEnd('/') ?: "",
            authHeader       = settings.credentials?.let {
                Credentials.basic(it.username, it.appPassword)
            } ?: "",
            useCardView      = settings.cardView,
            openExternally   = settings.openExternally,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListUiState())

    val tags: StateFlow<List<String>> =
        repo.observeTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** A newer version of the app that the user has not dismissed yet. */
    val newVersion: StateFlow<String?> =
        updates.announced.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init { sync() }

    fun onSearchChanged(q: String) {
        searchText = q
        _filters.update { it.copy(query = q) }
    }

    // Tag and folder exclude each other; picking the active one again clears it
    fun onTagSelected(tag: String?) =
        _filters.update { it.copy(tag = tag.takeIf { t -> t != it.tag }, folderId = null) }

    fun onFolderSelected(folderId: Long?) =
        _filters.update { it.copy(folderId = folderId.takeIf { f -> f != it.folderId }, tag = null) }

    /** Deletes right away, or asks first if that is turned on in the settings. */
    fun onDeleteBookmark(bookmark: BookmarkEntity) {
        viewModelScope.launch {
            if (preferences.confirmDelete.first()) pendingDelete = bookmark else delete(bookmark)
        }
    }

    fun confirmDelete() {
        val bookmark = pendingDelete ?: return
        pendingDelete = null
        viewModelScope.launch { delete(bookmark) }
    }

    fun cancelDelete() { pendingDelete = null }

    private suspend fun delete(bookmark: BookmarkEntity) {
        repo.markForDelete(bookmark.id)
        repo.syncInBackground()
    }

    fun toggleTheme() {
        viewModelScope.launch { themeRepo.setDark(!uiState.value.isDark) }
    }

    fun toggleViewMode() {
        viewModelScope.launch { viewModePref.setUseCardView(!uiState.value.useCardView) }
    }

    fun sync() {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            _syncError.value = null
            repo.sync().onFailure { error ->
                _syncError.value = error.message ?: error.javaClass.simpleName
                val server = authManager.credentials.first()?.serverUrl
                certificate = server?.let { certificateTrust.inspect(error, it) }
            }
            _isSyncing.value = false
        }
    }

    fun checkForUpdate() {
        viewModelScope.launch { updates.checkIfDue() }
    }

    fun dismissUpdate(version: String) {
        viewModelScope.launch { preferences.setDismissedVersion(version) }
    }

    fun trustCertificate() {
        certificate?.let { certificateTrust.trust(it) }
        certificate = null
        sync()
    }

    /** Nothing is synced until the certificate is trusted; the sync error stays visible. */
    fun declineCertificate() { certificate = null }

    fun dismissSyncError() { _syncError.value = null }
}
