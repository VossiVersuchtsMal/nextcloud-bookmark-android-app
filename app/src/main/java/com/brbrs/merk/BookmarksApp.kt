package com.brbrs.merk

import android.app.Application
import com.brbrs.merk.settings.AppPreferences
import com.brbrs.merk.sync.SyncWorker
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class BookmarksApp : Application() {

    @Inject lateinit var preferences: AppPreferences

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            preferences.backgroundSync.distinctUntilChanged().collect { enabled ->
                SyncWorker.apply(this@BookmarksApp, enabled)
            }
        }
    }
}
