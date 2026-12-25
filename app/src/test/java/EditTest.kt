package tests
import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.SavedStateHandle
import io.github.vossiversuchtsmal.bkmrks.ui.screens.edit.*
import io.github.vossiversuchtsmal.bkmrks.ui.theme.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "en-w360dp-h740dp-xhdpi")
class EditTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private lateinit var e: Env; private lateinit var vm: EditBookmarkViewModel
    private fun page(t: String, d: String) = "<html><head><title>$t</title><meta name=description content=\"$d\"></head><body></body></html>"
    private fun open(id: Long = NEW, sharedTitle: String? = null, share: String? = null, ui: Boolean = true) {
        e = Env()
        e.server.folders.put(folder(5,"Backen", folder(6,"Brot", folder(8,"Sauerteig")))).put(folder(7,"Zelten"))
        for (i in 1L..14) e.server.add(i,"b$i",listOf("Alpha$i","Zebra"),-1); e.server.add(20,"Alt",listOf("Musik"),5)
        e.server.pages["/a"] = page("Seite A","Text A &amp; mehr"); e.server.pages["/b"] = page("Seite B","Text B")
        e.server.pages["/p"] = "<title>P</title><body><nav><p>kurz</p></nav><article><p>${"Wort ".repeat(30)}</p></article>"
        runBlocking { e.repo.sync().getOrThrow() }
        vm = EditBookmarkViewModel(e.repo, e.fetcher, e.prefs, SavedStateHandle(mapOf("bookmarkId" to id)))
        if (ui) rule.setContent { BookmarksTheme { EditBookmarkScreen(onSaved = {}, onDismiss = {}, prefillUrl = share?.let { e.base + it }, prefillTitle = sharedTitle, vm = vm) } }
        await("loaded", rule = rule) { vm.uiState.value.allTags.size == 16 && vm.uiState.value.folders.size == 4 }
    }
    private val s get() = vm.uiState.value
    @Test fun tagsBeyondA() { open()
        rule.onNodeWithText("Z").performScrollTo().performClick(); await("Zebra", rule = rule) { rule.onAllNodesWithText("Zebra").fetchSemanticsNodes().isNotEmpty() }
        shot(rule,"edit-tags"); rule.onNodeWithText("Zebra").performClick(); assertEquals(listOf("Zebra"), s.tags)
        rule.onNodeWithText("A").performClick(); await("Alpha14", rule = rule) { rule.onAllNodesWithText("Alpha14").fetchSemanticsNodes().isNotEmpty() }
        rule.onNode(hasSetTextAction() and hasText("Search or add a tag…")).performTextInput("mus")
        rule.onNodeWithText("Musik").performClick(); assertEquals(listOf("Zebra","Musik"), s.tags); assertEquals("", s.tagInput)
    }
    @Test @Config(qualifiers = "en-w360dp-h1400dp-xhdpi") fun nestedFolder() { open()
        rule.onNodeWithText("No folder").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithText("B").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("Show subfolders of Backen").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithContentDescription("Show subfolders of Brot").performScrollTo().performClick(); rule.waitForIdle()
        shot(rule,"edit-folder"); rule.onNodeWithText("Sauerteig").performScrollTo().performClick(); rule.waitForIdle()
        assertEquals(8L, s.folderId); rule.onNodeWithText("Backen › Brot › Sauerteig").assertExists()
        rule.onNodeWithText("Backen › Brot › Sauerteig").performClick(); rule.waitForIdle()
        rule.onNode(hasSetTextAction() and hasText("Search folders…")).performTextInput("zel"); rule.onNodeWithText("Zelten").performClick(); assertEquals(7L, s.folderId)
    }
    @Test fun sharedPageFillsAndSaves() { open(share = "/a")
        await("filled", rule = rule) { s.description == "Text A & mehr" }; assertEquals("Seite A", s.title); shot(rule,"edit-filled")
        vm.onTagInputChanged("frisch"); vm.onFolderSelected(8); vm.save(); await("upload") { e.server.log.isNotEmpty() }
        val b = e.server.bookmarks.lastEntry()!!.value; assertEquals("Text A & mehr", b.getString("description")); assertEquals("[\"frisch\"]", b.getJSONArray("tags").toString()); assertEquals("[8]", b.getJSONArray("folders").toString())
    }
    @Test fun sharedTitleStays() { open(share = "/a", sharedTitle = "Mein"); await("filled", rule = rule) { s.description.isNotEmpty() }; assertEquals("Mein", s.title) }
    @Test fun urlChange() { open(ui = false)
        vm.onUrlChanged(e.base + "/a"); await("a") { s.title == "Seite A" }; vm.onTitleChanged("Eigen")
        vm.onUrlChanged(e.base + "/b"); assertEquals("", s.description); await("b") { s.description == "Text B" }; assertEquals("Eigen", s.title)
        vm.onUrlChanged(e.base + "/p"); await("p") { s.description.startsWith("Wort Wort") }
        vm.onUrlChanged(e.base + "/nix"); await("404") { s.fetchFailed }; assertEquals("", s.description)
    }
    @Test fun switchedOff() { open(ui = false); runBlocking { e.prefs.setFetchPageInfo(false) }; vm.onUrlChanged(e.base + "/a"); repeat(100) { idle(); Thread.sleep(5) }; assertEquals("", s.title); assertFalse(s.isFetching) }
    @Test fun saveDoesNotWait() { open(ui = false); e.server.pageDelayMs = 3000; vm.prefill(e.base + "/a", null); await("fetching") { s.isFetching }
        vm.save(); await("saved", 2000) { s.isSaved }; assertEquals("", s.description) }
    @Test fun reloadAsksFirst() { open(20)
        await("bm", rule = rule) { s.title == "Alt" }; vm.onUrlChanged(e.base + "/a"); repeat(100) { idle(); Thread.sleep(3) }; assertEquals("Alt", s.title)
        vm.onDescriptionChanged("Notiz"); rule.onNodeWithText("Reload page info").performScrollTo().performClick(); await("ask", rule = rule) { s.pendingInfo != null }
        assertEquals("Notiz", s.description); shot(rule,"edit-replace"); rule.onNodeWithText("Replace").performClick(); assertEquals("Text A & mehr", s.description); assertEquals("Seite A", s.title)
        vm.save(); await("saved") { s.isSaved }; assertEquals(1020L, runBlocking { e.repo.getById(20) }!!.addedAt)
    }
    @Test fun forReadme() { e = Env(); e.server.folders.put(folder(1,"Cooking", folder(2,"Baking"))).put(folder(3,"Travel")); e.server.add(1,"x",listOf("baking","garden","recipes","travel"),2)
        runBlocking { e.repo.sync(); e.prefs.setFetchPageInfo(false) }; vm = EditBookmarkViewModel(e.repo, e.fetcher, e.prefs, SavedStateHandle())
        rule.setContent { BookmarksTheme { EditBookmarkScreen(onSaved = {}, onDismiss = {}, vm = vm) } }
        await("tags", rule = rule) { s.allTags.size == 4 }
        vm.onUrlChanged("https://bread.example/sourdough"); vm.onTitleChanged("Sourdough for beginners"); vm.onDescriptionChanged("Flour, water, salt and patience: how to start your own sourdough and bake the first loaf."); vm.addTag("baking"); vm.addTag("recipes"); vm.onFolderSelected(2)
        rule.waitForIdle(); rule.onNodeWithText("T").performClick(); shot(rule,"add") }
    @Test fun newSubfolder() { open(ui = false); vm.onFolderSelected(5); vm.showNewFolderDialog(); vm.onNewFolderNameChanged("Neu"); vm.onNewFolderInsideChanged(true); vm.createFolder(); await("created", rule = rule) { s.folderId == 900L }
        assertTrue(e.server.log.single().contains("\"parent_folder\":5")); assertEquals(5L, s.folders.single { it.id == 900L }.parentFolderId) }
}
