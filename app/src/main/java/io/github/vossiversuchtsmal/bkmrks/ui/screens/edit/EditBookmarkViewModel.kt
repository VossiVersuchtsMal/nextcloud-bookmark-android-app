package io.github.vossiversuchtsmal.bkmrks.ui.screens.edit

import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.data.local.BookmarkEntity
import io.github.vossiversuchtsmal.bkmrks.data.local.FolderEntity
import io.github.vossiversuchtsmal.bkmrks.data.repository.BookmarkRepository
import io.github.vossiversuchtsmal.bkmrks.data.tagList
import io.github.vossiversuchtsmal.bkmrks.network.PageInfo
import io.github.vossiversuchtsmal.bkmrks.network.PageInfoFetcher
import io.github.vossiversuchtsmal.bkmrks.settings.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Id of a bookmark that is being created. */
const val NEW = -1L

/** Message that is translated when it is shown. */
data class EditError(@StringRes val message: Int, val detail: String = "")

data class EditUiState(
    val id: Long            = NEW,
    val url: String         = "",
    val title: String       = "",
    val description: String = "",
    val tags: List<String>  = emptyList(),
    val tagInput: String    = "",
    val folderId: Long      = -1L,
    val folders: List<FolderEntity> = emptyList(),
    val allTags: List<String>       = emptyList(),
    val isLoading: Boolean  = false,
    val isSaved: Boolean    = false,
    val error: EditError?   = null,
    val isFetching: Boolean = false,
    val fetchFailed: Boolean = false,
    /** Loaded on request, but the fields contain other text: ask before replacing it. */
    val pendingInfo: PageInfo? = null,
    // folder creation dialog
    val showNewFolderDialog: Boolean = false,
    val newFolderName: String        = "",
    val isCreatingFolder: Boolean    = false,
    val newFolderInside: Boolean     = false,   // inside the selected folder
    val folderError: EditError?      = null,
)

@HiltViewModel
class EditBookmarkViewModel @Inject constructor(
    private val repo: BookmarkRepository,
    private val pageInfo: PageInfoFetcher,
    private val preferences: AppPreferences,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val bookmarkId: Long = savedStateHandle["bookmarkId"] ?: NEW

    private val _state = MutableStateFlow(EditUiState(id = bookmarkId))
    val uiState: StateFlow<EditUiState> = _state.asStateFlow()

    // Kept so that saving an edit does not change when the bookmark was added
    private var original: BookmarkEntity? = null

    // What the app filled in itself. Only this may be replaced without asking.
    private var filled    = PageInfo("", "")
    private var fetchJob: Job? = null
    private var prefilled = false

    init {
        // Observed, not read once: a sync may still be running when the editor opens
        viewModelScope.launch {
            repo.observeFolders().collect { folders -> _state.update { it.copy(folders = folders) } }
        }
        viewModelScope.launch {
            repo.observeTags().collect { tags -> _state.update { it.copy(allTags = tags) } }
        }
        // Bookmarks that were not uploaded yet have a negative id other than NEW
        if (bookmarkId != NEW) viewModelScope.launch {
            val bm = repo.getById(bookmarkId) ?: return@launch
            original = bm
            _state.update {
                it.copy(
                    url         = bm.url,
                    title       = bm.title,
                    description = bm.description,
                    tags        = bm.tagList(),
                    folderId    = bm.folderId,
                )
            }
        }
    }

    fun prefill(url: String?, title: String?) {
        // Called again after a rotation: keep what was typed since
        if (prefilled) return
        prefilled = true
        _state.update { s ->
            s.copy(
                url   = url?.takeIf { it.isNotBlank() } ?: s.url,
                title = title?.takeIf { it.isNotBlank() } ?: s.title,
            )
        }
        autoFetch(delayMillis = 0)
    }

    // ── Title and description from the web page ───────────────────────────────

    /** Only for new bookmarks: later the text stays as it was when the bookmark was added. */
    private fun autoFetch(delayMillis: Long) {
        fetchJob?.cancel()
        _state.update { it.copy(isFetching = false, fetchFailed = false, pendingInfo = null) }
        if (bookmarkId != NEW) return
        fetchJob = viewModelScope.launch {
            delay(delayMillis)   // wait until typing has stopped
            if (preferences.fetchPageInfo.first()) fetch { info -> _state.update { it.fillIn(info) } }
        }
    }

    fun reloadPageInfo() {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            fetch { info ->
                _state.update { s ->
                    val result = s.fillIn(info)
                    val keepsOther = (info.title.isNotEmpty() && result.title != info.title) ||
                        (info.description.isNotEmpty() && result.description != info.description)
                    result.copy(pendingInfo = info.takeIf { keepsOther })
                }
            }
        }
    }

    fun replaceWithPageInfo() {
        val info = _state.value.pendingInfo ?: return
        filled = info
        _state.update {
            it.copy(
                title       = info.title.ifEmpty { it.title },
                description = info.description.ifEmpty { it.description },
                pendingInfo = null,
            )
        }
    }

    fun keepOwnText() = _state.update { it.copy(pendingInfo = null) }

    private suspend fun fetch(onLoaded: (PageInfo) -> Unit) {
        val url = PageInfoFetcher.parseUrl(_state.value.url) ?: return
        _state.update { it.copy(isFetching = true, fetchFailed = false) }
        val info = pageInfo.fetch(url)
        _state.update { it.copy(isFetching = false, fetchFailed = info == null) }
        if (info != null) {
            onLoaded(info)
            filled = info
        }
    }

    /** Fills fields that are empty or still contain what the app filled in before. */
    private fun EditUiState.fillIn(info: PageInfo) = copy(
        title       = if (title.isBlank() || title == filled.title || title.trim() == url.trim())
                          info.title.ifEmpty { title } else title,
        description = if (description.isBlank() || description == filled.description)
                          info.description else description,
    )

    fun onUrlChanged(v: String) {
        val changed = v.trim() != _state.value.url.trim()
        _state.update { it.copy(url = v) }
        if (!changed) return
        // Text from the previous page does not belong to the new address
        if (bookmarkId == NEW) _state.update {
            it.copy(
                title       = if (it.title == filled.title) "" else it.title,
                description = if (it.description == filled.description) "" else it.description,
            )
        }
        filled = PageInfo("", "")
        autoFetch(delayMillis = 1_200)
    }
    fun onTitleChanged(v: String)       = _state.update { it.copy(title = v) }
    fun onDescriptionChanged(v: String) = _state.update { it.copy(description = v) }
    fun onTagInputChanged(v: String) {
        // The API separates tags by comma, so a typed comma finishes the tag
        if (',' in v) addTag(v) else _state.update { it.copy(tagInput = v) }
    }
    fun onFolderSelected(id: Long)      = _state.update { it.copy(folderId = id) }

    fun addTag(text: String = _state.value.tagInput) =
        _state.update { it.copy(tags = it.tags.plusTags(text), tagInput = "") }

    private fun List<String>.plusTags(text: String): List<String> =
        (this + text.split(",").map { it.trim() }.filter { it.isNotEmpty() }).distinct()

    fun removeTag(tag: String) = _state.update { it.copy(tags = it.tags - tag) }

    // ── New folder dialog ─────────────────────────────────────────────────────
    fun showNewFolderDialog()  = _state.update {
        it.copy(showNewFolderDialog = true, newFolderName = "", newFolderInside = false, folderError = null)
    }
    fun hideNewFolderDialog()  = _state.update { it.copy(showNewFolderDialog = false) }
    fun onNewFolderNameChanged(v: String)    = _state.update { it.copy(newFolderName = v) }
    fun onNewFolderInsideChanged(v: Boolean) = _state.update { it.copy(newFolderInside = v) }

    fun createFolder() {
        val name = _state.value.newFolderName.trim()
        if (name.isBlank()) { _state.update { it.copy(folderError = EditError(R.string.error_name_required)) }; return }
        _state.update { it.copy(isCreatingFolder = true, folderError = null) }
        viewModelScope.launch {
            val parentId = _state.value.run { if (newFolderInside) folderId else -1L }
            repo.createFolder(name, parentId).fold(
                onSuccess = { folder ->
                    _state.update { it.copy(
                        isCreatingFolder    = false,
                        showNewFolderDialog = false,
                        folderId            = folder.id,
                    )}
                },
                onFailure = { e ->
                    _state.update { it.copy(isCreatingFolder = false, folderError = EditError(R.string.error_create_folder, e.message ?: e.javaClass.simpleName)) }
                }
            )
        }
    }

    fun save() {
        val s = _state.value
        if (s.isLoading || s.isSaved) return
        if (s.url.isBlank()) { _state.update { it.copy(error = EditError(R.string.error_url_required)) }; return }
        fetchJob?.cancel()   // saving never waits for the web page
        _state.update { it.copy(isLoading = true, isFetching = false, error = null) }
        viewModelScope.launch {
            val entity = BookmarkEntity(
                id          = if (s.id == NEW) -System.currentTimeMillis() else s.id,
                url         = s.url.trim(),
                title       = s.title.trim().ifBlank { s.url.trim() },
                description = s.description.trim(),
                // Includes a tag that was typed but not confirmed
                tags        = s.tags.plusTags(s.tagInput).joinToString(","),
                folderId    = s.folderId,
                folderName  = s.folders.find { it.id == s.folderId }?.title ?: "",
                faviconUrl  = original?.faviconUrl ?: "",
                addedAt     = original?.addedAt ?: System.currentTimeMillis() / 1000,
                isDirty     = true,
            )
            repo.saveLocal(entity)
            _state.update { it.copy(isLoading = false, isSaved = true) }
            repo.syncInBackground()  // push to server immediately
        }
    }
}
