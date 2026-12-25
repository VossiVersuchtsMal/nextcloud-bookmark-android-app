package io.github.vossiversuchtsmal.bkmrks

import android.app.Application
import io.github.vossiversuchtsmal.bkmrks.settings.AppPreferences
import io.github.vossiversuchtsmal.bkmrks.sync.SyncWorker
import coil.ImageLoader
import coil.ImageLoaderFactory
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject

@HiltAndroidApp
class BookmarksApp : Application(), ImageLoaderFactory {

    @Inject lateinit var preferences: AppPreferences
    @Inject lateinit var okHttpClient: Lazy<OkHttpClient>

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** Icons and previews come from the server too, so they need the same certificate check. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this).okHttpClient { okHttpClient.get() }.build()

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            preferences.backgroundSync.distinctUntilChanged().collect { enabled ->
                SyncWorker.apply(this@BookmarksApp, enabled)
            }
        }
    }
}
