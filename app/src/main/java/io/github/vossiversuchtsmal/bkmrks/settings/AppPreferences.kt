package io.github.vossiversuchtsmal.bkmrks.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.vossiversuchtsmal.bkmrks.di.SettingsDataStore
import io.github.vossiversuchtsmal.bkmrks.ui.theme.ColorProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppPreferences @Inject constructor(
    @SettingsDataStore private val dataStore: DataStore<Preferences>,
) {
    private val COLOR_PROFILE   = stringPreferencesKey("color_profile")
    private val BACKGROUND_SYNC = booleanPreferencesKey("background_sync")
    private val OPEN_EXTERNALLY = booleanPreferencesKey("open_externally")
    private val FETCH_PAGE_INFO = booleanPreferencesKey("fetch_page_info")
    private val CONFIRM_DELETE  = booleanPreferencesKey("confirm_delete")
    private val LAST_SYNC       = longPreferencesKey("last_sync")
    private val UPDATE_CHECK      = booleanPreferencesKey("update_check")
    private val LAST_UPDATE_CHECK = longPreferencesKey("last_update_check")
    private val LATEST_VERSION    = stringPreferencesKey("latest_version")
    private val DISMISSED_VERSION = stringPreferencesKey("dismissed_version")
    private val SEEN_VERSION      = stringPreferencesKey("seen_version")

    val colorProfile: Flow<ColorProfile> = dataStore.data.map { ColorProfile.fromKey(it[COLOR_PROFILE]) }
    val backgroundSync: Flow<Boolean>    = dataStore.data.map { it[BACKGROUND_SYNC] ?: true }
    val openExternally: Flow<Boolean>    = dataStore.data.map { it[OPEN_EXTERNALLY] ?: false }

    /** Read title and description from the web page when adding a bookmark. */
    val fetchPageInfo: Flow<Boolean> = dataStore.data.map { it[FETCH_PAGE_INFO] ?: true }

    /** Ask before a bookmark is deleted. */
    val confirmDelete: Flow<Boolean> = dataStore.data.map { it[CONFIRM_DELETE] ?: false }

    /** Time of the last successful sync in milliseconds, or null if there was none. */
    val lastSync: Flow<Long?> = dataStore.data.map { it[LAST_SYNC] }

    val updateCheck: Flow<Boolean>      = dataStore.data.map { it[UPDATE_CHECK] ?: true }
    val lastUpdateCheck: Flow<Long?>    = dataStore.data.map { it[LAST_UPDATE_CHECK] }
    val latestVersion: Flow<String?>    = dataStore.data.map { it[LATEST_VERSION] }
    val dismissedVersion: Flow<String?> = dataStore.data.map { it[DISMISSED_VERSION] }

    /** Version whose changes the user has seen. */
    val seenVersion: Flow<String?> = dataStore.data.map { it[SEEN_VERSION] }

    suspend fun setColorProfile(profile: ColorProfile) = set(COLOR_PROFILE, profile.key)
    suspend fun setBackgroundSync(enabled: Boolean)    = set(BACKGROUND_SYNC, enabled)
    suspend fun setOpenExternally(enabled: Boolean)    = set(OPEN_EXTERNALLY, enabled)
    suspend fun setFetchPageInfo(enabled: Boolean)     = set(FETCH_PAGE_INFO, enabled)
    suspend fun setConfirmDelete(enabled: Boolean)     = set(CONFIRM_DELETE, enabled)
    suspend fun setLastSync(millis: Long)              = set(LAST_SYNC, millis)
    suspend fun setUpdateCheck(enabled: Boolean)       = set(UPDATE_CHECK, enabled)
    suspend fun setDismissedVersion(version: String)   = set(DISMISSED_VERSION, version)
    suspend fun setSeenVersion(version: String)        = set(SEEN_VERSION, version)

    /** [latest] is null if nothing has been released. */
    suspend fun setUpdateResult(latest: String?, checkedAt: Long) {
        dataStore.edit {
            it[LAST_UPDATE_CHECK] = checkedAt
            if (latest == null) it.remove(LATEST_VERSION) else it[LATEST_VERSION] = latest
        }
    }

    suspend fun clearLastSync() { dataStore.edit { it.remove(LAST_SYNC) } }

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }
}
