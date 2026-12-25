package tests
import android.app.Application
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34], application = Application::class)
class SyncTest {
    private fun env() = Env().apply {
        server.folders.put(folder(5,"Bücher", folder(6,"Krimis"))).put(folder(7,"Reise"))
        server.add(1,"Eins",listOf("Zug","apfel"),5,7); server.add(2,"Zwei",listOf("Berg"),6); server.add(3,"Drei",emptyList(),-1)
    }
    @Test fun pullsEverything() { val e = env(); runBlocking {
        e.repo.sync().getOrThrow()
        assertEquals("Bücher", e.repo.getById(1)!!.folderName); assertEquals(-1L, e.repo.getById(3)!!.folderId)
        assertEquals(listOf("apfel","Berg","Zug"), e.repo.observeTags().first())
        assertEquals(5L, e.repo.observeFolders().first().single { it.id == 6L }.parentFolderId)
        assertNotNull(e.prefs.lastSync.first())
        e.server.bookmarks.remove(2); e.server.folders.remove(1); e.repo.sync().getOrThrow()
        assertNull(e.repo.getById(2)); assertEquals(listOf(5L,6L), e.repo.observeFolders().first().map { it.id }.sorted())
    } }
    private fun move(id: Long, to: Long): List<Long> { val e = env(); return runBlocking {
        e.repo.sync().getOrThrow(); e.repo.saveLocal(e.repo.getById(id)!!.copy(folderId = to)); e.repo.sync().getOrThrow()
        val a = e.server.bookmarks[id]!!.getJSONArray("folders"); (0 until a.length()).map { a.getLong(it) }
    } }
    @Test fun moveKeepsOtherFolders() { assertEquals(listOf(6L,7L), move(1,6)); assertEquals(listOf(5L,7L), move(1,5)) }
    @Test fun moveToRootAndBack() { assertEquals(listOf(-1L), move(2,-1)); assertEquals(listOf(7L), move(3,7)) }
    @Test fun titleEditLeavesFoldersAlone() { val e = env(); runBlocking {
        e.repo.sync(); e.repo.saveLocal(e.repo.getById(1)!!.copy(title = "Neu")); e.repo.sync().getOrThrow()
        assertFalse(e.server.log.single().contains("folders")); assertEquals("Neu", e.server.bookmarks[1]!!.getString("title"))
    } }
    @Test fun parallelSyncsUploadOnce() { val e = env(); runBlocking {
        e.repo.sync(); e.repo.saveLocal(e.repo.getById(1)!!.copy(id = -9, title = "Lokal"))
        repeat(4) { e.repo.syncInBackground() }; e.repo.sync().getOrThrow()
        assertEquals(1, e.server.log.count { it.startsWith("POST") }); assertNull(e.repo.getById(-9))
    } }
    @Test fun manyDeletions() { val e = env(); runBlocking {
        for (i in 10L..1700L) e.server.add(i,"n$i",emptyList(),-1); e.repo.sync().getOrThrow()
        e.server.bookmarks.tailMap(10).clear(); e.repo.sync().getOrThrow(); assertEquals(3, e.repo.observeAll().first().size)
    } }
}
