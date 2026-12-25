package tests
import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import io.github.vossiversuchtsmal.bkmrks.BuildConfig
import io.github.vossiversuchtsmal.bkmrks.ui.components.WhatsNewDialog
import io.github.vossiversuchtsmal.bkmrks.ui.theme.*
import io.github.vossiversuchtsmal.bkmrks.update.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.*
import java.io.File
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], application = Application::class, qualifiers = "de-w360dp-h740dp-xhdpi")
class WhatsNewTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val now = BuildConfig.VERSION_NAME
    private fun installed(e: Env, updated: Boolean) { @Suppress("DEPRECATION") shadowOf(e.ctx.packageManager).getInternalMutablePackageInfo(e.ctx.packageName).apply { firstInstallTime = 1000; lastUpdateTime = if (updated) 2000 else 1000 } }
    private fun seen(e: Env) = runBlocking { e.prefs.seenVersion.first() }
    private fun settle() = repeat(60) { idle(); Thread.sleep(5) }
    @Test fun newestEntryIsThisVersion() { assertEquals(now, RELEASES.first().version); RELEASES.forEach { assertTrue(rule.activity.resources.getStringArray(it.changes).isNotEmpty()) } }
    @Test fun quietAfterNewInstallation() { val e = Env(); installed(e, false); val vm = WhatsNewViewModel(e.ctx, e.prefs); await("stored") { seen(e) == now }; assertFalse(vm.visible) }
    @Test fun onceAfterUpdateFrom100() { val e = Env(); installed(e, true); val vm = WhatsNewViewModel(e.ctx, e.prefs); await("shown") { vm.visible }; vm.dismiss(); assertFalse(vm.visible); await("stored") { seen(e) == now }
        val again = WhatsNewViewModel(e.ctx, e.prefs); settle(); assertFalse(again.visible) }
    @Test fun onceAfterLaterUpdate() { val e = Env(); installed(e, false); runBlocking { e.prefs.setSeenVersion("0.9") }; val vm = WhatsNewViewModel(e.ctx, e.prefs); await("shown") { vm.visible } }
    @Test fun dialog() { var closed = false; rule.setContent { BookmarksTheme { WhatsNewDialog { closed = true } } }; rule.waitForIdle()
        rule.onNodeWithText("Version 1.0.1").assertExists(); rule.onNodeWithText("Deutsch und Englisch").performScrollTo().assertIsDisplayed(); rule.onNodeWithText("Version 1.0.1").performScrollTo()
        val w = org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView; rule.waitForIdle(); rule.runOnIdle { val b = android.graphics.Bitmap.createBitmap(w.width, w.height, android.graphics.Bitmap.Config.ARGB_8888); w.draw(android.graphics.Canvas(b)); File(System.getProperty("shots") + "/whatsnew.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        rule.onNodeWithText("Schließen").performClick(); assertTrue(closed) }
}
