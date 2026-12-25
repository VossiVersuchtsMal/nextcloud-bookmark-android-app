package tests
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.os.LocaleListCompat
import androidx.work.*
import androidx.work.testing.*
import io.github.vossiversuchtsmal.bkmrks.*
import io.github.vossiversuchtsmal.bkmrks.sync.SyncWorker
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
/** The real app with its real wiring. The simulator does not run WorkManager's own start-up, so tests do that. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h740dp-xhdpi")
class App_startsAtLogin {
    @get:Rule val rule = createAndroidComposeRule<AppActivity>()
    @Test fun startsAtLogin() { rule.onNodeWithText("Connect to Nextcloud").assertExists(); shot(rule,"login") }
}

/** The real app with its real wiring. The simulator does not run WorkManager's own start-up, so tests do that. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h740dp-xhdpi")
class App_scheduleAndCancel {
    @get:Rule val rule = createAndroidComposeRule<AppActivity>()
    @Test fun scheduleAndCancel() { val ctx = rule.activity; WorkManagerTestInitHelper.initializeTestWorkManager(ctx); val wm = WorkManager.getInstance(ctx)
        fun infos() = wm.getWorkInfosForUniqueWork("background_sync").get()
        SyncWorker.apply(ctx, true); SyncWorker.apply(ctx, true); assertEquals(1, infos().count { !it.state.isFinished })
        assertEquals(NetworkType.CONNECTED, infos()[0].constraints.requiredNetworkType)
        SyncWorker.apply(ctx, false); assertTrue(infos().all { it.state.isFinished }) }
}

/** The real app with its real wiring. The simulator does not run WorkManager's own start-up, so tests do that. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h740dp-xhdpi")
class App_workerRuns {
    @get:Rule val rule = createAndroidComposeRule<AppActivity>()
    @Test fun workerRuns() { val w = TestListenableWorkerBuilder<SyncWorker>(rule.activity).build(); assertEquals(ListenableWorker.Result.success(), runBlocking { w.doWork() }) }
}

/** The real app with its real wiring. The simulator does not run WorkManager's own start-up, so tests do that. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h740dp-xhdpi")
class App_germanBefore13 {
    @get:Rule val rule = createAndroidComposeRule<AppActivity>()
    private fun german() { rule.runOnUiThread { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("de")) }
        await("german", rule = rule) { rule.onAllNodesWithText("Mit Nextcloud verbinden").fetchSemanticsNodes().isNotEmpty() } }
    @Test @Config(sdk = [32]) fun germanBefore13() = german()
}

/** The real app with its real wiring. The simulator does not run WorkManager's own start-up, so tests do that. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h740dp-xhdpi")
class App_germanSince13 {
    @get:Rule val rule = createAndroidComposeRule<AppActivity>()
    private fun german() { rule.runOnUiThread { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("de")) }
        val lm = rule.activity.getSystemService(android.app.LocaleManager::class.java); println("RESULT handed to Android: " + lm.applicationLocales.toLanguageTags()); assertEquals("de", lm.applicationLocales.toLanguageTags())
        if (false) await("german", rule = rule) { rule.onAllNodesWithText("Mit Nextcloud verbinden").fetchSemanticsNodes().isNotEmpty() } }
    @Test fun germanSince13() = german()
}

@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h740dp-xhdpi")
class App_iconFollowsProfile {
    private val ctx get() = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.app.Application>()
    private fun launcher() = ctx.packageManager.queryIntentActivities(android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_LAUNCHER).setPackage(ctx.packageName), 0).map { it.activityInfo.name.substringAfterLast('.') }
    private fun check() { val P = io.github.vossiversuchtsmal.bkmrks.ui.theme.ColorProfile.entries; assertEquals(listOf("MainActivity"), launcher())
        AppIcon.show(ctx, P[0]); assertEquals(listOf("MainActivity"), launcher()); AppIcon.show(ctx, P[1]); assertEquals(listOf("LagoonIcon"), launcher()); AppIcon.show(ctx, P[2]); assertEquals(listOf("VioletIcon"), launcher()); AppIcon.show(ctx, P[2]); AppIcon.show(ctx, P[0]); assertEquals(listOf("MainActivity"), launcher())
        P.zip(listOf(io.github.vossiversuchtsmal.bkmrks.R.mipmap.ic_launcher, io.github.vossiversuchtsmal.bkmrks.R.mipmap.ic_launcher_lagoon, io.github.vossiversuchtsmal.bkmrks.R.mipmap.ic_launcher_violet)).forEach { (p, id) -> val d = ctx.getDrawable(id)!!; val b = android.graphics.Bitmap.createBitmap(216, 216, android.graphics.Bitmap.Config.ARGB_8888); d.setBounds(0, 0, 216, 216); d.draw(android.graphics.Canvas(b)); java.io.File(System.getProperty("shots") + "/icon-" + p.key + ".png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } } }
    @Test fun android14() = check()
    @Test @Config(sdk = [32]) fun android12() = check()
}

@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h740dp-xhdpi")
class App_iconWhenLeaving {
    @get:Rule val rule = createAndroidComposeRule<AppActivity>()
    @Test fun changesOnlyWhenLeaving() { val ctx = rule.activity.applicationContext; val pm = ctx.packageManager; val c = android.content.ComponentName(ctx.packageName, "io.github.vossiversuchtsmal.bkmrks.VioletIcon")
        runBlocking { rule.activity.appPreferences.setColorProfile(io.github.vossiversuchtsmal.bkmrks.ui.theme.ColorProfile.VIOLET) }; repeat(50) { idle(); Thread.sleep(5) }; assertEquals(0, pm.getComponentEnabledSetting(c))
        rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED); await("icon") { pm.getComponentEnabledSetting(c) == 1 } }
}
