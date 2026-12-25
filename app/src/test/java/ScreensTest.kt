package tests
import android.app.Application
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.*
import io.github.vossiversuchtsmal.bkmrks.ui.screens.list.*
import io.github.vossiversuchtsmal.bkmrks.ui.screens.settings.*
import io.github.vossiversuchtsmal.bkmrks.ui.theme.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "en-w360dp-h740dp-xhdpi")
class ScreensTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    private lateinit var e: Env; private lateinit var vm: BookmarkListViewModel
    private var release: String? = null
    private fun list(profile: ColorProfile = ColorProfile.EMBER, dark: Boolean = true, scale: Float = 1f) {
        e = Env(); val s = e.server; release?.let { s.release = it; s.releaseCode = 200 }
        s.folders.put(folder(1,"Cooking", folder(2,"Baking"), folder(3,"Soups"))).put(folder(4,"Camping")).put(folder(5,"Garden")).put(folder(6,"Music")).put(folder(7,"Travel", folder(8,"Trains")))
        s.add(1,"Sourdough for beginners",listOf("baking","recipes"),2,url="https://bread.example/sourdough"); s.add(2,"Pumpkin soup",listOf("recipes"),3,url="https://soup.example/pumpkin")
        s.add(3,"Night trains in Europe",listOf("travel","trains"),8,url="https://rail.example/night"); s.add(4,"Raised beds: a guide",listOf("garden"),5,url="https://garden.example/beds")
        s.add(5,"Guitar tuner",listOf("music","tools"),6,url="https://tuner.example"); s.add(6,"Camping checklist",listOf("travel"),4,url="https://camp.example/list"); s.add(7,"Rye bread",listOf("baking"),2,url="https://bread.example/rye")
        runBlocking { e.repo.sync().getOrThrow() }
        val theme = ThemeRepository(e.settings); runBlocking { theme.setDark(dark) }
        vm = BookmarkListViewModel(e.repo, theme, e.auth, ViewModePreference(e.settings), e.prefs, e.updates, e.trust)
        rule.setContent { BookmarksTheme(isDark = dark, profile = profile, textScale = scale) { BookmarkListScreen({}, {}, {}, {}, vm) } }
        await("list", rule = rule) { vm.uiState.value.bookmarks.size == 7 && vm.tags.value.isNotEmpty() && !vm.uiState.value.isSyncing && vm.uiState.value.isDark == dark }
    }
    private fun openC() { rule.onAllNodesWithText("C")[0].performClick(); rule.waitForIdle(); rule.onNodeWithContentDescription("Show subfolders of Cooking").performClick(); rule.waitForIdle() }
    @Test fun listEmberDark() { list(); openC(); rule.onNodeWithText("Baking").assertExists(); shot(rule,"list-ember-dark")
        rule.onAllNodesWithText("Cooking")[0].performClick(); await("folder", rule = rule) { vm.uiState.value.bookmarks.size == 3 }
        vm.onSearchChanged("bread"); await("search", rule = rule) { vm.uiState.value.searchQuery == "bread" }; assertEquals(setOf(1L,7L), vm.uiState.value.bookmarks.map { it.id }.toSet())
        vm.onSearchChanged("tuner"); await("none", rule = rule) { vm.uiState.value.bookmarks.isEmpty() } }
    @Test fun listEmberLight() { list(dark = false); shot(rule,"list-ember-light") }
    @Test fun listLagoonDark() { list(ColorProfile.LAGOON); openC(); shot(rule,"list-lagoon-dark") }
    @Test fun listLagoonLight() { list(ColorProfile.LAGOON, false); shot(rule,"list-lagoon-light") }
    @Test fun listVioletDark() { list(ColorProfile.VIOLET); shot(rule,"list-violet-dark") }
    @Test fun listVioletLight() { list(ColorProfile.VIOLET, false); openC(); shot(rule,"list-violet-light") }
    @Test fun updateBanner() { release = "v1.1.0"; list()
        await("banner", rule = rule) { vm.newVersion.value == "1.1.0" }; rule.onNodeWithText("Version 1.1.0 is available").assertExists(); shot(rule,"update-banner")
        rule.onNodeWithText("Version 1.1.0 is available").performClick(); val i = org.robolectric.Shadows.shadowOf(rule.activity).nextStartedActivity
        assertEquals("https://github.com/VossiVersuchtsMal/nextcloud-bookmark-android-app/releases/latest", i.dataString)
        rule.onNodeWithContentDescription("Hide this version").performClick(); await("hidden", rule = rule) { vm.newVersion.value == null }; rule.onAllNodesWithText("Version 1.1.0 is available").assertCountEquals(0) }
    @Test fun noBannerForSameVersion() { release = "v1.0.0"; list(); await("asked", rule = rule) { e.server.releaseCalls == 1 }; repeat(50) { idle(); Thread.sleep(5) }; assertNull(vm.newVersion.value) }
    @Test @Config(qualifiers = "de-w360dp-h740dp-xhdpi") fun updateInSettings() { val v = settings(ColorProfile.LAGOON, true, "tmp")
        rule.onNodeWithText("Antippen, um nach Updates zu suchen").performScrollTo().performClick(); await("none", rule = rule) { v.update.value.checkedBefore }
        rule.onNodeWithText("Keine neuere Version gefunden", substring = true).assertExists(); e.server.releaseCode = 500; v.checkForUpdate(); await("failed", rule = rule) { v.update.value.failed }
        e.server.release = "1.2"; e.server.releaseCode = 200; v.checkForUpdate(); await("found", rule = rule) { v.update.value.available == "1.2" && !v.update.value.isChecking }; rule.onNodeWithText("basiert auf Merk", substring = true).performScrollTo(); shot(rule,"update-settings")
        rule.onNodeWithText("Nach Updates suchen").performScrollTo(); v.setUpdateCheck(false); await("off", rule = rule) { v.update.value.available == null }; rule.onAllNodesWithText("Version 1.0.0").assertCountEquals(0) }
    private fun deleteRye() { rule.onAllNodesWithContentDescription("More", substring = true, ignoreCase = true)[0].performClick(); rule.waitForIdle(); rule.onNodeWithText("Delete").performClick(); repeat(20) { idle(); Thread.sleep(5) }; rule.waitForIdle() }
    private fun checkShared() { val c = org.robolectric.Shadows.shadowOf(rule.activity).nextStartedActivity; assertEquals(android.content.Intent.ACTION_CHOOSER, c.action)
        @Suppress("DEPRECATION") val i = c.getParcelableExtra<android.content.Intent>(android.content.Intent.EXTRA_INTENT)!!; assertEquals(android.content.Intent.ACTION_SEND, i.action); assertEquals("text/plain", i.type)
        assertEquals("https://bread.example/rye", i.getStringExtra(android.content.Intent.EXTRA_TEXT)); assertEquals("Rye bread", i.getStringExtra(android.content.Intent.EXTRA_SUBJECT)) }
    private fun shareFromMenu(shotName: String) { rule.onAllNodesWithContentDescription("More", substring = true, ignoreCase = true)[0].performClick(); rule.waitForIdle(); rule.onNodeWithText("Share").performClick(); rule.waitForIdle(); checkShared(); rule.onAllNodesWithText("Share").assertCountEquals(0) }
    @Test fun sharesFromList() { list(); shareFromMenu("list"); runBlocking { ViewModePreference(e.settings).let { p -> p.javaClass.methods.first { it.name.startsWith("set") }.let { m -> kotlin.coroutines.intrinsics.suspendCoroutineUninterceptedOrReturn<Any?> { c -> m.invoke(p, true, c) } } } }
        await("cards", rule = rule) { vm.uiState.value.useCardView }; rule.waitForIdle(); shareFromMenu("cards") }
    @Test fun whatsNewInSettings() { settings(ColorProfile.EMBER, true, "tmp"); rule.onNodeWithText("What’s new").performScrollTo().performClick(); rule.waitForIdle(); rule.onNodeWithText("First version of Bkmrks").assertExists(); rule.onNodeWithText("Close").performClick(); rule.waitForIdle(); rule.onAllNodesWithText("First version of Bkmrks").assertCountEquals(0) }
    @Test fun sharesFromPage() { rule.setContent { BookmarksTheme { io.github.vossiversuchtsmal.bkmrks.ui.screens.detail.BookmarkDetailScreen("https://bread.example/rye", "Rye bread", {}, {}) } }; rule.waitForIdle(); rule.onNodeWithContentDescription("Share").performClick(); checkShared(); shot(rule, "page") }
    @Test fun deletesRightAwayByDefault() { list(); deleteRye(); assertNull(vm.pendingDelete); await("gone", rule = rule) { vm.uiState.value.bookmarks.size == 6 }; await("server") { 7L !in e.server.bookmarks } }
    @Test fun asksBeforeDeletingIfWanted() { list(); runBlocking { e.prefs.setConfirmDelete(true) }
        deleteRye(); await("asks", rule = rule) { vm.pendingDelete?.id == 7L }; rule.onNodeWithText("Delete this bookmark?").assertExists(); rule.onNodeWithText("Cancel").performClick(); rule.waitForIdle()
        assertNull(vm.pendingDelete); assertEquals(7, vm.uiState.value.bookmarks.size); assertTrue(7L in e.server.bookmarks)
        deleteRye(); await("asks", rule = rule) { vm.pendingDelete != null }; rule.onNodeWithText("Delete").performClick(); await("gone", rule = rule) { vm.uiState.value.bookmarks.size == 6 }; await("server") { 7L !in e.server.bookmarks } }
    @Test @Config(qualifiers = "de-w360dp-h740dp-xhdpi") fun deleteSetting() { val v = settings(ColorProfile.EMBER, false, "ember-light"); assertFalse(v.uiState.value.confirmDelete)
        rule.onNodeWithText("Vor dem Löschen fragen").performScrollTo(); v.setConfirmDelete(true); await("on", rule = rule) { v.uiState.value.confirmDelete }; shot(rule,"settings-delete") }
    private fun type(pause: Int) { list(); val f = rule.onNode(hasSetTextAction()); "camping".forEach { f.performTextInput(it.toString()); repeat(pause) { idle(); Thread.sleep(10) } }
        await("q", rule = rule) { vm.uiState.value.searchQuery == "camping" }; assertEquals("camping", f.fetchSemanticsNode().config[SemanticsProperties.EditableText].text) }
    @Test fun typingFast() = type(0)
    @Test fun typingSlow() = type(15)
    private fun bar(scale: Float) { list(scale = scale); assertTrue(rule.onNodeWithContentDescription("Settings").getBoundsInRoot().width >= 40.dp); shot(rule,"bar-$scale-${rule.onRoot().getBoundsInRoot().right.value.toInt()}") }
    @Test fun barDefault() = bar(1f)
    @Test fun barExtraLarge() = bar(1.3f)
    @Test @Config(qualifiers = "en-w320dp-h640dp-xhdpi") fun barSmall() = bar(1f)
    private fun settings(profile: ColorProfile, dark: Boolean, name: String): SettingsViewModel { e = Env(true, "https://cloud.example.org")
        val theme = ThemeRepository(e.settings); runBlocking { theme.setDark(dark); e.prefs.setColorProfile(profile) }
        val v = SettingsViewModel(e.ctx, e.auth, e.repo, TextScalePreference(e.settings), theme, e.prefs, e.updates, e.trust)
        rule.setContent { BookmarksTheme(isDark = dark, profile = profile) { SettingsScreen({}, {}, v) } }
        await("settings", rule = rule) { v.uiState.value.colorProfile == profile && v.uiState.value.isDark == dark }
        rule.onNodeWithText("Deutsch").performScrollTo(); shot(rule,"settings-$name"); return v }
    @Test fun settingsEn() { val v = settings(ColorProfile.EMBER, true, "en"); rule.onNodeWithText("Lagoon").performScrollTo().performClick(); await("profile", rule = rule) { v.uiState.value.colorProfile == ColorProfile.LAGOON }
        rule.onNodeWithText("Light").performClick(); await("light", rule = rule) { !v.uiState.value.isDark } }
    @Test @Config(qualifiers = "de-w360dp-h740dp-xhdpi") fun settingsDe() { settings(ColorProfile.VIOLET, true, "de"); rule.onNodeWithText("Farbprofil").assertExists(); rule.onNodeWithText("Abgleich im Hintergrund").performScrollTo(); shot(rule,"settings-de2")
        rule.onAllNodesWithText("Ursprüngliche App: Merk").assertCountEquals(0); rule.onNodeWithText("basiert auf Merk", substring = true).performScrollTo(); rule.onAllNodesWithText("unterstützen", substring = true).assertCountEquals(0); shot(rule,"settings-end") }
}
