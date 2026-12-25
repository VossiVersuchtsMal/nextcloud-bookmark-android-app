package io.github.vossiversuchtsmal.bkmrks.update

import android.content.Context
import androidx.annotation.ArrayRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.vossiversuchtsmal.bkmrks.BuildConfig
import io.github.vossiversuchtsmal.bkmrks.R
import io.github.vossiversuchtsmal.bkmrks.settings.AppPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

class Release(val version: String, @ArrayRes val changes: Int)

/** Newest first. Every release gets an entry here and its texts in whats_new.xml. */
val RELEASES = listOf(
    Release("1.0.3", R.array.changes_1_0_3),
    Release("1.0.2", R.array.changes_1_0_2),
    Release("1.0.1", R.array.changes_1_0_1),
    Release("1.0.0", R.array.changes_1_0_0),
)

/** Shows the changes once after an update, but not after a new installation. */
@HiltViewModel
class WhatsNewViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: AppPreferences,
) : ViewModel() {

    var visible by mutableStateOf(false)
        private set

    init {
        viewModelScope.launch {
            val seen = preferences.seenVersion.first()
            when {
                seen == BuildConfig.VERSION_NAME -> Unit
                // 1.0.0 did not store a version yet, so ask Android whether this is an update
                seen != null || wasUpdated()     -> visible = true
                else                             -> preferences.setSeenVersion(BuildConfig.VERSION_NAME)
            }
        }
    }

    fun dismiss() {
        visible = false
        viewModelScope.launch { preferences.setSeenVersion(BuildConfig.VERSION_NAME) }
    }

    private fun wasUpdated(): Boolean =
        context.packageManager.getPackageInfo(context.packageName, 0)
            .let { it.lastUpdateTime > it.firstInstallTime }
}
