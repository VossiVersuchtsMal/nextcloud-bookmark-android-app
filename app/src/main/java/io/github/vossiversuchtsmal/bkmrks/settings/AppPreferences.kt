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
    private val LAST_SYNC       = longPreferencesKey("last_sync")

    val colorProfile: Flow<ColorProfile> = dataStore.data.map { ColorProfile.fromKey(it[COLOR_PROFILE]) }
    val backgroundSync: Flow<Boolean>    = dataStore.data.map { it[BACKGROUND_SYNC] ?: true }
    val openExternally: Flow<Boolean>    = dataStore.data.map { it[OPEN_EXTERNALLY] ?: false }

    /** Read title and description from the web page when adding a bookmark. */
    val fetchPageInfo: Flow<Boolean> = dataStore.data.map { it[FETCH_PAGE_INFO] ?: true }

    /** Time of the last successful sync in milliseconds, or null if there was none. */
    val lastSync: Flow<Long?> = dataStore.data.map { it[LAST_SYNC] }

    suspend fun setColorProfile(profile: ColorProfile) = set(COLOR_PROFILE, profile.key)
    suspend fun setBackgroundSync(enabled: Boolean)    = set(BACKGROUND_SYNC, enabled)
    suspend fun setOpenExternally(enabled: Boolean)    = set(OPEN_EXTERNALLY, enabled)
    suspend fun setFetchPageInfo(enabled: Boolean)     = set(FETCH_PAGE_INFO, enabled)
    suspend fun setLastSync(millis: Long)              = set(LAST_SYNC, millis)
    suspend fun clearLastSync() { dataStore.edit { it.remove(LAST_SYNC) } }

    private suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        dataStore.edit { it[key] = value }
    }
}
