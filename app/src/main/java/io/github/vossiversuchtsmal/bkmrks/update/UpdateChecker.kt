package io.github.vossiversuchtsmal.bkmrks.update

import io.github.vossiversuchtsmal.bkmrks.BuildConfig
import io.github.vossiversuchtsmal.bkmrks.settings.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/** Looks for newer versions of Bkmrks among the releases on GitHub. */
@Singleton
class UpdateChecker @Inject constructor(
    okHttpClient: OkHttpClient,
    private val preferences: AppPreferences,
) {
    internal var installedVersion = BuildConfig.VERSION_NAME
    internal var latestReleaseUrl = "https://api.github.com/repos/$REPOSITORY/releases/latest"

    private val client = okHttpClient.newBuilder().callTimeout(15, TimeUnit.SECONDS).build()
    private val mutex = Mutex()

    /** The newer version found by the last check, or null if there is none. */
    val available: Flow<String?> = combine(preferences.updateCheck, preferences.latestVersion) { enabled, latest ->
        latest?.takeIf { enabled && isNewer(it, installedVersion) }
    }

    /** Like [available], but without a version the user has dismissed. */
    val announced: Flow<String?> = combine(available, preferences.dismissedVersion) { version, dismissed ->
        version?.takeIf { it != dismissed }
    }

    /** Checks at most once a day, and only if the user has not turned it off. */
    suspend fun checkIfDue() = mutex.withLock {
        if (!preferences.updateCheck.first()) return@withLock
        val last = preferences.lastUpdateCheck.first()
        val now = System.currentTimeMillis()
        // A time in the future means the clock was changed
        if (last == null || last > now || now - last >= INTERVAL_MILLIS) checkNow()
    }

    /** Returns false if GitHub could not be asked. */
    suspend fun checkNow(): Boolean {
        val result = withContext(Dispatchers.IO) { runCatching { fetchLatestVersion() } }
        result.onSuccess { preferences.setUpdateResult(it, System.currentTimeMillis()) }
        return result.isSuccess
    }

    /** Drafts and pre-releases are left out by GitHub. Null means that nothing is released yet. */
    private fun fetchLatestVersion(): String? {
        val request = Request.Builder().url(latestReleaseUrl)
            .header("Accept", "application/vnd.github+json")
            .build()
        return client.newCall(request).execute().use { response ->
            when {
                response.code == 404   -> null
                !response.isSuccessful -> throw IOException("HTTP ${response.code}")
                else -> JSONObject(response.body!!.string()).getString("tag_name").removePrefix("v")
            }
        }
    }

    companion object {
        private const val REPOSITORY = "VossiVersuchtsMal/nextcloud-bookmark-android-app"
        private val INTERVAL_MILLIS = TimeUnit.DAYS.toMillis(1)

        const val PROJECT_PAGE  = "https://github.com/$REPOSITORY"
        const val DOWNLOAD_PAGE = "$PROJECT_PAGE/releases/latest"

        /** Compares versions such as 1.2.0 number by number. Anything else never counts as newer. */
        internal fun isNewer(candidate: String, installed: String): Boolean {
            val a = numbers(candidate) ?: return false
            val b = numbers(installed) ?: return false
            for (i in 0 until maxOf(a.size, b.size)) {
                val difference = a.getOrElse(i) { 0 }.compareTo(b.getOrElse(i) { 0 })
                if (difference != 0) return difference > 0
            }
            return false
        }

        private fun numbers(version: String): List<Int>? =
            version.removePrefix("v").split('.').map { it.toIntOrNull() ?: return null }
    }
}
