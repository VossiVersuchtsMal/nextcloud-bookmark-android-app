package tests
import android.app.Application
import io.github.vossiversuchtsmal.bkmrks.update.UpdateChecker
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34], application = Application::class)
class UpdateTest {
    @Test fun versions() { fun n(a: String, b: String) = UpdateChecker.isNewer(a, b)
        assertTrue(n("1.0.1","1.0.0")); assertTrue(n("1.10.0","1.9.9")); assertTrue(n("2","1.9")); assertTrue(n("v1.1","1.0.0"))
        for (v in listOf("1.0.0","1.0","0.9.9","v1.0.0","neu","","1.1.0-beta")) assertFalse(v, n(v,"1.0.0")) }
    @Test fun oncePerDay() = runBlocking { val e = Env(false); e.server.release = "v1.1.0"; e.server.releaseCode = 200
        listOf(1,2,3).map { async { e.updates.checkIfDue() } }.awaitAll(); assertEquals(1, e.server.releaseCalls); assertEquals("1.1.0", e.updates.announced.first())
        val now = System.currentTimeMillis(); e.prefs.setUpdateResult("1.1.0", now - 25 * 3_600_000L); e.updates.checkIfDue(); assertEquals(2, e.server.releaseCalls)
        e.prefs.setUpdateResult("1.1.0", now + 9_000_000L); e.updates.checkIfDue(); assertEquals(3, e.server.releaseCalls) }
    @Test fun dismissedUntilNextVersion() = runBlocking { val e = Env(false); e.server.release = "1.1.0"; e.server.releaseCode = 200; e.updates.checkNow(); e.prefs.setDismissedVersion("1.1.0")
        assertNull(e.updates.announced.first()); assertEquals("1.1.0", e.updates.available.first()); e.server.release = "1.2.0"; e.updates.checkNow(); assertEquals("1.2.0", e.updates.announced.first())
        e.updates.installedVersion = "1.2.0"; assertNull(e.updates.available.first()) }
    @Test fun offAndErrors() = runBlocking { val e = Env(false); e.prefs.setUpdateCheck(false); e.updates.checkIfDue(); assertEquals(0, e.server.releaseCalls)
        e.prefs.setUpdateCheck(true); e.server.releaseCode = 403; assertFalse(e.updates.checkNow()); assertNull(e.prefs.lastUpdateCheck.first())
        e.server.releaseCode = 404; assertTrue(e.updates.checkNow()); assertNotNull(e.prefs.lastUpdateCheck.first()); assertNull(e.updates.available.first())
        e.server.web.shutdown(); assertFalse(e.updates.checkNow()) }
}
