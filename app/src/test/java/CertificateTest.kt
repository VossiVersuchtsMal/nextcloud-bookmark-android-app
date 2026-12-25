package tests
import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import io.github.vossiversuchtsmal.bkmrks.auth.LoginException
import io.github.vossiversuchtsmal.bkmrks.network.CertificateTrust
import io.github.vossiversuchtsmal.bkmrks.ui.screens.list.*
import io.github.vossiversuchtsmal.bkmrks.ui.screens.login.*
import io.github.vossiversuchtsmal.bkmrks.ui.theme.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Request
import org.junit.Assert.*
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*
import java.io.File
private fun fingerprint(name: String): String { val ks = java.security.KeyStore.getInstance("PKCS12").apply { File(System.getProperty("certs"), "$name.p12").inputStream().use { load(it, "testtest".toCharArray()) } }
    return java.security.MessageDigest.getInstance("SHA-256").digest(ks.getCertificate("k").encoded).joinToString("") { "%02X".format(it) } }
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34], application = Application::class)
class CertificateTest {
    private fun Env.code(url: String = base) = http.newCall(Request.Builder().url("$url/latest").build()).execute().use { it.code }
    private fun Env.failure(url: String = base) = runCatching { code(url) }.exceptionOrNull() ?: throw AssertionError("was accepted")
    @Test fun rejectedUntilConfirmedThenOnlyThisOne() = runBlocking {
        val e = Env(cert = "a"); val err = e.repo.sync().exceptionOrNull()!!
        val c = e.trust.inspect(err, e.base)!!; assertEquals(fingerprint("a"), c.fingerprint); assertFalse(c.replacesTrusted); assertEquals("localhost", c.host); assertTrue(c.subject.contains("cloud-a"))
        assertEquals("nothing may be sent before", 0, e.server.requests); e.failure()
        e.trust.trust(c); e.repo.sync().getOrThrow(); assertTrue(e.server.requests > 0)
        // same host, other port, other or even the same certificate
        val other = Env(cert = "b"); val same = Env(cert = "a"); assertTrue(e.failure(other.base) is javax.net.ssl.SSLException); assertTrue(e.failure(same.base) is javax.net.ssl.SSLException); assertEquals(0, other.server.requests + same.server.requests)
        // kept after a restart
        val again = CertificateTrust(e.ctx); assertEquals(404, okhttp3.OkHttpClient.Builder().addInterceptor(again.interceptor).build().newCall(Request.Builder().url("${e.base}/latest").build()).execute().use { it.code })
        e.trust.forget(); e.failure(); Unit }
    @Test fun changedCertificateIsRejectedAndReported() = runBlocking {
        val e = Env(cert = "a"); e.trust.trust(e.trust.inspect(e.failure(), e.base)!!); assertEquals(404, e.code())
        // Pretend another certificate had been confirmed: the server now shows a "different" one
        e.trust.trust(e.trust.run { io.github.vossiversuchtsmal.bkmrks.network.ServerCertificate("localhost", e.server.web.port, "x", java.util.Date(), fingerprint("b"), false) })
        val before = e.server.requests; val c = e.trust.inspect(e.failure(), e.base)!!; assertTrue(c.replacesTrusted); assertEquals(fingerprint("a"), c.fingerprint); assertEquals(before, e.server.requests) }
    @Test fun certificateWithOtherName() = runBlocking { val e = Env(cert = "name"); val c = e.trust.inspect(e.failure(), e.base)!!; e.trust.trust(c); assertEquals(404, e.code()) }
    @Test fun otherErrorsAskNothing() = runBlocking { val e = Env(cert = "a"); assertNull(e.trust.inspect(java.io.IOException("x"), e.base)); assertNull(e.trust.inspect(javax.net.ssl.SSLException("reset"), e.base)); assertNull(e.trust.inspect(e.failure(), "http://localhost"))
        assertNotNull(e.trust.inspect(LoginException(1, cause = e.failure()), e.base)); Unit }
}
@RunWith(RobolectricTestRunner::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], application = Application::class, qualifiers = "de-w360dp-h740dp-xhdpi")
class CertificateScreenTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    @Test fun login() { val e = Env(login = false, cert = "a"); val vm = LoginViewModel(e.auth, e.trust); var done = false
        rule.setContent { BookmarksTheme { LoginScreen({ done = true }, vm) } }
        vm.onServerUrlChanged(e.base); vm.startLoginFlow(); await("asks", rule = rule) { vm.uiState.value.certificate != null }; rule.onNodeWithText("Diesem Zertifikat vertrauen?").assertExists()
        val w = org.robolectric.shadows.ShadowDialog.getLatestDialog().window!!.decorView; rule.waitForIdle(); rule.runOnIdle { val b = android.graphics.Bitmap.createBitmap(w.width, w.height, android.graphics.Bitmap.Config.ARGB_8888); w.draw(android.graphics.Canvas(b)); File(System.getProperty("shots") + "/certificate.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
        rule.onNodeWithText("Abbrechen").performClick(); rule.waitForIdle(); assertEquals(0, e.server.requests); rule.onNodeWithText("Dem Zertifikat des Servers wird nicht vertraut.").assertExists()
        vm.startLoginFlow(); await("asks", rule = rule) { vm.uiState.value.certificate != null }; rule.onNodeWithText("Vertrauen").performClick()
        await("logged in", rule = rule) { done }; assertEquals(e.base, runBlocking { e.auth.credentials.first() }!!.serverUrl) }
    @Test fun list() { val e = Env(cert = "a"); e.server.add(1,"Eins",emptyList(),-1)
        val vm = BookmarkListViewModel(e.repo, ThemeRepository(e.settings), e.auth, ViewModePreference(e.settings), e.prefs, e.updates, e.trust)
        rule.setContent { BookmarksTheme { BookmarkListScreen({}, {}, {}, {}, vm) } }
        await("asks", rule = rule) { vm.certificate != null }; rule.onNodeWithText("Vertrauen").performClick(); await("synced", rule = rule) { vm.uiState.value.bookmarks.size == 1 }; assertNull(vm.uiState.value.syncError) }
}
