package io.github.vossiversuchtsmal.bkmrks.ui.screens.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.vossiversuchtsmal.bkmrks.auth.AuthManager
import io.github.vossiversuchtsmal.bkmrks.biometric.BiometricHelper
import io.github.vossiversuchtsmal.bkmrks.data.repository.BookmarkRepository
import io.github.vossiversuchtsmal.bkmrks.network.CertificateTrust
import io.github.vossiversuchtsmal.bkmrks.settings.AppPreferences
import io.github.vossiversuchtsmal.bkmrks.tasks.TasksOrgHelper
import io.github.vossiversuchtsmal.bkmrks.tasks.TasksPreference
import io.github.vossiversuchtsmal.bkmrks.ui.theme.ColorProfile
import io.github.vossiversuchtsmal.bkmrks.ui.theme.FontPreference
import io.github.vossiversuchtsmal.bkmrks.ui.theme.TextScale
import io.github.vossiversuchtsmal.bkmrks.ui.theme.TextScalePreference
import io.github.vossiversuchtsmal.bkmrks.ui.theme.ThemeRepository
import io.github.vossiversuchtsmal.bkmrks.update.UpdateChecker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val serverUrl: String?          = null,
    val username: String?           = null,
    val biometricEnabled: Boolean   = false,
    val biometricAvailable: Boolean = false,
    val tasksEnabled: Boolean       = false,
    val tasksInstalled: Boolean     = false,
    val isSyncing: Boolean          = false,
    val syncFailed: Boolean         = false,
    val lastSync: Long?             = null,
    val backgroundSync: Boolean     = true,
    val openExternally: Boolean     = false,
    val fetchPageInfo: Boolean      = true,
    val confirmDelete: Boolean      = false,
    val colorProfile: ColorProfile  = ColorProfile.EMBER,
    val isDark: Boolean             = true,
    val textScale: TextScale        = TextScale.DEFAULT,
    val useCustomFont: Boolean      = false,
    val loggedOut: Boolean          = false,
)

data class UpdateUiState(
    val installed: String    = "",
    val enabled: Boolean     = true,
    val available: String?   = null,
    val checkedBefore: Boolean = false,
    val isChecking: Boolean  = false,
    val failed: Boolean      = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authManager: AuthManager,
    private val repo: BookmarkRepository,
    private val tasksPref: TasksPreference,
    private val textScalePref: TextScalePreference,
    private val fontPref: FontPreference,
    private val themeRepo: ThemeRepository,
    private val preferences: AppPreferences,
    private val updates: UpdateChecker,
    private val certificateTrust: CertificateTrust,
) : ViewModel() {

    private val _syncing    = MutableStateFlow(false)
    private val _syncFailed = MutableStateFlow(false)
    private val _loggedOut  = MutableStateFlow(false)

    private val account = combine(
        authManager.credentials, authManager.biometricEnabled, _loggedOut,
    ) { creds, biometric, loggedOut ->
        SettingsUiState(
            serverUrl          = creds?.serverUrl,
            username           = creds?.username,
            biometricEnabled   = biometric,
            biometricAvailable = BiometricHelper.isAvailable(context),
            tasksInstalled     = TasksOrgHelper.isInstalled(context),
            loggedOut          = loggedOut,
        )
    }

    private val withDisplay = combine(
        account, textScalePref.textScale, fontPref.useCustomFont, preferences.colorProfile, themeRepo.isDark,
    ) { state, scale, customFont, profile, dark ->
        state.copy(textScale = scale, useCustomFont = customFont, colorProfile = profile, isDark = dark)
    }

    private val withLinks = combine(
        withDisplay, tasksPref.enabled, preferences.openExternally, preferences.fetchPageInfo,
        preferences.confirmDelete,
    ) { state, tasks, external, fetch, confirm ->
        state.copy(tasksEnabled = tasks, openExternally = external, fetchPageInfo = fetch, confirmDelete = confirm)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        withLinks, preferences.backgroundSync, preferences.lastSync, _syncing, _syncFailed,
    ) { state, background, lastSync, syncing, failed ->
        state.copy(
            backgroundSync = background,
            lastSync       = lastSync,
            isSyncing      = syncing,
            syncFailed     = failed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    private val _checking    = MutableStateFlow(false)
    private val _checkFailed = MutableStateFlow(false)

    val update: StateFlow<UpdateUiState> = combine(
        preferences.updateCheck, updates.available, preferences.lastUpdateCheck, _checking, _checkFailed,
    ) { enabled, available, lastCheck, checking, failed ->
        UpdateUiState(updates.installedVersion, enabled, available, lastCheck != null, checking, failed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UpdateUiState(updates.installedVersion))

    fun setUpdateCheck(enabled: Boolean) {
        viewModelScope.launch { preferences.setUpdateCheck(enabled) }
    }

    fun checkForUpdate() {
        if (_checking.value) return
        viewModelScope.launch {
            _checking.value = true
            _checkFailed.value = !updates.checkNow()
            _checking.value = false
        }
    }

    fun toggleBiometric(enabled: Boolean) {
        viewModelScope.launch { authManager.setBiometricEnabled(enabled) }
    }

    fun toggleTasks(enabled: Boolean) {
        viewModelScope.launch { tasksPref.setEnabled(enabled) }
    }

    fun setTextScale(scale: TextScale) {
        viewModelScope.launch { textScalePref.setTextScale(scale) }
    }

    fun setUseCustomFont(enabled: Boolean) {
        viewModelScope.launch { fontPref.setUseCustomFont(enabled) }
    }

    fun setColorProfile(profile: ColorProfile) {
        viewModelScope.launch { preferences.setColorProfile(profile) }
    }

    fun setDark(dark: Boolean) {
        viewModelScope.launch { themeRepo.setDark(dark) }
    }

    fun setBackgroundSync(enabled: Boolean) {
        viewModelScope.launch { preferences.setBackgroundSync(enabled) }
    }

    fun setOpenExternally(enabled: Boolean) {
        viewModelScope.launch { preferences.setOpenExternally(enabled) }
    }

    fun setFetchPageInfo(enabled: Boolean) {
        viewModelScope.launch { preferences.setFetchPageInfo(enabled) }
    }

    fun setConfirmDelete(enabled: Boolean) {
        viewModelScope.launch { preferences.setConfirmDelete(enabled) }
    }

    fun sync() {
        if (_syncing.value) return
        viewModelScope.launch {
            _syncing.value = true
            _syncFailed.value = repo.sync().isFailure
            _syncing.value = false
        }
    }

    fun logout() {
        viewModelScope.launch {
            repo.clearLocalData()
            authManager.clearCredentials()
            certificateTrust.forget()
            _loggedOut.value = true
        }
    }
}
