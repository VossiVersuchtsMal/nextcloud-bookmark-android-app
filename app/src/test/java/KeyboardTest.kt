package tests
import android.app.Application
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.*
import androidx.lifecycle.SavedStateHandle
import io.github.vossiversuchtsmal.bkmrks.ui.screens.edit.*
import io.github.vossiversuchtsmal.bkmrks.ui.screens.login.*
import io.github.vossiversuchtsmal.bkmrks.ui.theme.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], application = Application::class, qualifiers = "en-w360dp-h740dp-xhdpi")
class KeyboardTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private val keyboard = 600 // px of 1480
    private fun insets(bottom: Int) { rule.runOnUiThread { WindowCompat.setDecorFitsSystemWindows(rule.activity.window, false)
        val v = rule.activity.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
        ViewCompat.dispatchApplyWindowInsets(v, WindowInsetsCompat.Builder().setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 48, 0, 0)).setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 48)).setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, bottom)).setVisible(WindowInsetsCompat.Type.ime(), bottom > 0).build()) }
        repeat(60) { idle(); rule.waitForIdle(); Thread.sleep(5) } }
    private fun visible(what: String, n: SemanticsNodeInteraction) { val node: SemanticsNode = n.fetchSemanticsNode(); val r: Rect = node.boundsInRoot; val full = node.size.height
        println("RESULT $what top=${r.top} bottom=${r.bottom} height=$full"); assertTrue("$what bottom ${r.bottom}", r.bottom <= 1480 - keyboard); assertEquals("$what cut off", full.toFloat(), r.height, 2f) }
    private lateinit var vm: EditBookmarkViewModel
    private fun edit() { val e = Env(); for (i in 1L..12) e.server.folders.put(folder(i, "Ordner $i")); for (i in 1L..14) e.server.add(i, "b$i", listOf("Alpha$i", "Zebra"), 1); runBlocking { e.repo.sync().getOrThrow(); e.prefs.setFetchPageInfo(false) }
        vm = EditBookmarkViewModel(e.repo, e.fetcher, e.prefs, SavedStateHandle(mapOf("bookmarkId" to 3L)))
        rule.setContent { BookmarksTheme { EditBookmarkScreen(onSaved = {}, onDismiss = {}, vm = vm) } }; await("loaded", rule = rule) { vm.uiState.value.allTags.size == 15 && vm.uiState.value.folders.size == 12 }; insets(0) }
    private fun field(hint: String) = rule.onNode(hasSetTextAction() and hasText(hint))
    @Test fun tagFieldAndSuggestions() { edit(); field("Search or add a tag…").performScrollTo().performClick(); insets(keyboard); visible("tag field", field("Search or add a tag…"))
        field("Search or add a tag…").performTextInput("alpha1"); insets(keyboard); visible("typed tag", field("alpha1")); listOf("Alpha1", "Alpha10", "Alpha14").forEach { visible("suggestion " + it, rule.onNodeWithText(it)) }; shot(rule, "keyboard-tags") }
    @Test fun folderSearchAtTheBottom() { edit(); rule.onNodeWithText("Ordner 1").performScrollTo().performClick(); rule.waitForIdle(); field("Search folders…").performScrollTo().performClick(); insets(keyboard); visible("folder field", field("Search folders…"))
        field("Search folders…").performTextInput("ordner 12"); insets(keyboard); visible("typed folder", field("ordner 12")); visible("folder result", rule.onNodeWithText("Ordner 12")); shot(rule, "keyboard-folder"); insets(0) }
    @Test fun lastRowCanBeReached() { edit(); rule.onNodeWithText("Ordner 1").performScrollTo().performClick(); insets(keyboard); rule.onNodeWithText("New folder", substring = true).performScrollTo(); visible("last row", rule.onNodeWithText("New folder", substring = true)) }
    @Test @Config(qualifiers = "en-w360dp-h740dp-xhdpi") fun login() { val e = Env(login = false); val l = LoginViewModel(e.auth, e.trust); rule.setContent { BookmarksTheme { LoginScreen({}, l) } }; insets(0)
        val f = rule.onNode(hasSetTextAction()); f.performClick(); f.performTextInput("cloud.example.org"); insets(keyboard); visible("url", f); rule.onNodeWithText("Connect to Nextcloud").performScrollTo(); visible("button", rule.onNodeWithText("Connect to Nextcloud")); shot(rule, "keyboard-login") }
}
