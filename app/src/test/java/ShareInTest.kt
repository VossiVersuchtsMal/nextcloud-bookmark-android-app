package tests
import android.app.Application
import android.content.Intent
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import io.github.vossiversuchtsmal.bkmrks.AppActivity
import io.github.vossiversuchtsmal.bkmrks.auth.AuthManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

/** Sharing a page from the browser into the real app. Each class runs one case, because the app keeps state per process. */
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-w360dp-h740dp-xhdpi")
abstract class ShareIn {
    @get:Rule val rule = createEmptyComposeRule()
    protected val app: Application get() = ApplicationProvider.getApplicationContext()
    protected lateinit var scenario: ActivityScenario<AppActivity>

    /** The one instance the app itself uses. */
    private fun auth(): AuthManager {
        val component = (app as dagger.hilt.internal.GeneratedComponentManagerHolder).componentManager().generatedComponent()!!
        val field = component.javaClass.declaredFields.first { it.name.startsWith("authManager") }.apply { isAccessible = true }
        return (field.get(component) as javax.inject.Provider<*>).get() as AuthManager
    }
    protected fun start(intent: Intent, locked: Boolean = false) {
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        runBlocking { auth().saveCredentials("http://localhost:1", "demo", "x"); auth().setBiometricEnabled(locked) }
        scenario = ActivityScenario.launch(intent)
    }
    protected fun share(locked: Boolean = false) {
        start(Intent(app, AppActivity::class.java).setAction(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, "http://localhost:1/page").putExtra(Intent.EXTRA_SUBJECT, "Shared page"), locked)
        if (locked) { settle(); unlock() }
        await("editor") { settle(1); editorOpen() }
    }
    private fun unlock() = scenario.onActivity { a ->
        @Suppress("UNCHECKED_CAST") val type = Class.forName("androidx.biometric.BiometricViewModel") as Class<ViewModel>
        val vm = ViewModelProvider(a)[type]
        val callback = type.getDeclaredMethod("getClientCallback").apply { isAccessible = true }.invoke(vm) as androidx.biometric.BiometricPrompt.AuthenticationCallback
        val result = androidx.biometric.BiometricPrompt.AuthenticationResult::class.java.declaredConstructors.first().apply { isAccessible = true }.newInstance(null, 1)
        callback.onAuthenticationSucceeded(result as androidx.biometric.BiometricPrompt.AuthenticationResult) }
    protected fun settle(times: Int = 80) = repeat(times) { idle(); rule.waitForIdle(); Thread.sleep(5) }
    protected fun editorOpen() = rule.onAllNodesWithText("Shared page").fetchSemanticsNodes().isNotEmpty() && rule.onAllNodesWithText("Save").fetchSemanticsNodes().isNotEmpty()
    protected fun close() { rule.onNodeWithContentDescription("Cancel").performClick(); settle() }
    protected fun save() { rule.onNodeWithText("Save").performClick(); settle()
        assertTrue("message", org.robolectric.shadows.ShadowToast.getTextOfLatestToast() == "Bookmark saved") }
    protected fun assertClosed() {
        val finishing = scenario.state == androidx.lifecycle.Lifecycle.State.DESTROYED || run { var f = false; scenario.onActivity { f = it.isFinishing }; f }
        val texts = if (finishing) "finished" else rule.onAllNodes(isRoot()).fetchSemanticsNodes().size.toString() + " roots, editor buttons " + rule.onAllNodesWithText("Save").fetchSemanticsNodes().size
        println("RESULT after closing: $texts")
        assertTrue("still open: $texts", finishing)
    }
}
class ShareIn_close : ShareIn() { @Test fun close_() { share(); close(); assertClosed() } }
class ShareIn_save : ShareIn() { @Test fun save_() { share(); save(); assertClosed() } }
class ShareIn_closeLocked : ShareIn() { @Test fun close_() { share(locked = true); close(); assertClosed() } }
class ShareIn_saveLocked : ShareIn() { @Test fun save_() { share(locked = true); save(); assertClosed() } }
class ShareIn_closeAfterRotation : ShareIn() { @Test fun close_() { share(); rule.onNodeWithText("Shared page").performTextReplacement("My title"); scenario.recreate(); settle()
    rule.onNodeWithText("My title").assertExists(); close(); assertClosed() } }
class ShareIn_backLocked : ShareIn() { @Test fun back() { share(locked = true); scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }; settle(); assertClosed() } }
/** Adding by hand still returns to the list. */
class ShareIn_addByHand : ShareIn() { @Test fun add() { start(Intent(app, AppActivity::class.java)); fun list() = rule.onAllNodesWithContentDescription("Add bookmark").fetchSemanticsNodes().isNotEmpty()
    await("list") { settle(1); list() }
    rule.onNodeWithContentDescription("Add bookmark").performClick(); settle(); rule.onNodeWithText("Save").assertExists(); assertFalse(list()); close(); assertTrue(list())
    rule.onNodeWithContentDescription("Add bookmark").performClick(); settle(); rule.onNode(hasSetTextAction() and hasText("Title")).performTextInput("By hand"); rule.onAllNodes(hasSetTextAction())[0].performTextInput("http://localhost:1/x"); save(); assertTrue(list()); rule.onNodeWithText("By hand").assertExists() } }
