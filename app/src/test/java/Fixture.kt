package tests
import android.app.Application
import android.graphics.Bitmap
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.vossiversuchtsmal.bkmrks.auth.AuthManager
import io.github.vossiversuchtsmal.bkmrks.data.local.*
import io.github.vossiversuchtsmal.bkmrks.data.repository.BookmarkRepository
import io.github.vossiversuchtsmal.bkmrks.network.*
import io.github.vossiversuchtsmal.bkmrks.settings.AppPreferences
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.*
import org.json.*
import java.io.File

/** Minimal Nextcloud Bookmarks server plus ordinary web pages. */
class Server : Dispatcher() {
    val web = MockWebServer().also { it.dispatcher = this }
    val bookmarks = java.util.TreeMap<Long, JSONObject>()
    var folders = JSONArray()
    val pages = HashMap<String, String>()
    val log = java.util.Collections.synchronizedList(mutableListOf<String>())
    @Volatile var requests = 0
    @Volatile var release = ""
    @Volatile var releaseCode = 404
    @Volatile var releaseCalls = 0
    @Volatile var pageDelayMs = 0L
    fun add(id: Long, title: String, tags: List<String>, vararg inFolders: Long, url: String = "https://example.org/$id") {
        bookmarks[id] = JSONObject().put("id", id).put("url", url).put("title", title).put("description", "")
            .put("tags", JSONArray(tags)).put("folders", JSONArray(inFolders.toList())).put("added", 1000 + id)
    }
    override fun dispatch(r: RecordedRequest): MockResponse {
        val path = r.requestUrl!!.encodedPath
        requests++
        if (path.endsWith("/login/v2")) return MockResponse().setBody("{\"login\":\"https://localhost/flow\",\"poll\":{\"token\":\"t\",\"endpoint\":\"https://internal.example/index.php/login/v2/poll\"}}")
        if (path.endsWith("/login/v2/poll")) return MockResponse().setBody("{\"server\":\"https://localhost:${web.port}\",\"loginName\":\"demo\",\"appPassword\":\"pw\"}")
        val api = path.substringAfter("/rest/v2", "")
        if (api.isEmpty()) {
            if (path.startsWith("/index.php")) return MockResponse().setResponseCode(404)
            if (path == "/latest") { releaseCalls++; return MockResponse().setResponseCode(releaseCode).setBody("{\"tag_name\":\"$release\"}") }
            Thread.sleep(pageDelayMs)
            return pages[path]?.let { MockResponse().setHeader("Content-Type", "text/html").setBody(it) } ?: MockResponse().setResponseCode(404)
        }
        val body = r.body.readUtf8()
        if (r.method != "GET") log += "${r.method} $api $body"
        fun ok(o: JSONObject) = MockResponse().setBody(o.put("status", "success").toString())
        synchronized(this) {
            val id = api.substringAfter("/bookmark/", "").toLongOrNull()
            return when {
                api == "/folder" && r.method == "GET" -> ok(JSONObject().put("data", folders))
                api == "/folder" -> { val b = JSONObject(body).put("id", 900); ok(JSONObject().put("item", b)) }
                api == "/bookmark" && r.method == "GET" -> ok(JSONObject().put("data",
                    if (r.requestUrl!!.queryParameter("page") == "0") JSONArray(bookmarks.values) else JSONArray()))
                api == "/bookmark" -> { val b = JSONObject(body); val n = (bookmarks.keys.maxOrNull() ?: 0) + 1
                    b.put("id", n).put("added", 5); if (!b.has("folders")) b.put("folders", JSONArray(listOf(-1))); bookmarks[n] = b; ok(JSONObject().put("item", b)) }
                id != null && r.method == "GET" -> ok(JSONObject().put("item", bookmarks[id]))
                id != null && r.method == "PUT" -> { val b = JSONObject(body); val c = bookmarks[id]!!; b.keys().forEach { c.put(it, b.get(it)) }; ok(JSONObject().put("item", c)) }
                id != null && r.method == "DELETE" -> { bookmarks.remove(id); ok(JSONObject()) }
                else -> MockResponse().setResponseCode(404)
            }
        }
    }
}
fun folder(id: Long, title: String, vararg children: JSONObject) =
    JSONObject().put("id", id).put("title", title).put("children", JSONArray(children.toList()))

fun tls(name: String): javax.net.ssl.SSLSocketFactory { val ks = java.security.KeyStore.getInstance("PKCS12").apply { File(System.getProperty("certs"), "$name.p12").inputStream().use { load(it, "testtest".toCharArray()) } }
    val km = javax.net.ssl.KeyManagerFactory.getInstance(javax.net.ssl.KeyManagerFactory.getDefaultAlgorithm()).apply { init(ks, "testtest".toCharArray()) }
    return javax.net.ssl.SSLContext.getInstance("TLS").apply { init(km.keyManagers, null, null) }.socketFactory }
class Env(login: Boolean = true, shownServer: String? = null, cert: String? = null) {
    val ctx: Application = ApplicationProvider.getApplicationContext()
    private fun ds(n: String) = PreferenceDataStoreFactory.create { File(ctx.filesDir, "$n${System.nanoTime()}.preferences_pb") }
    val server = Server().also { if (cert != null) it.web.useHttps(tls(cert), false); it.web.start() }
    val base = if (cert != null) "https://localhost:${server.web.port}" else server.web.url("/").toString().trimEnd('/')
    val db = Room.inMemoryDatabaseBuilder(ctx, BookmarksDatabase::class.java).build()
    val settings = ds("s")
    val trust = CertificateTrust(ctx)
    val http = OkHttpClient.Builder().addInterceptor(trust.interceptor).build()
    val auth = AuthManager(ctx, ds("a"), http)
    val prefs = AppPreferences(settings)
    val repo = BookmarkRepository(db.bookmarkDao(), db.folderDao(), BookmarksApiClient(http), auth, prefs)
    val fetcher = PageInfoFetcher(http)
    val updates = io.github.vossiversuchtsmal.bkmrks.update.UpdateChecker(http, prefs).apply { installedVersion = "1.0.0"; latestReleaseUrl = "$base/latest" }
    init { if (login) runBlocking {
        val m = AuthManager::class.java.declaredMethods.first { it.name.startsWith("saveCredentials") }.apply { isAccessible = true }
        kotlin.coroutines.intrinsics.suspendCoroutineUninterceptedOrReturn<Any?> { c -> m.invoke(auth, shownServer ?: base, "demo", "x", c) }
    } }
}
fun idle() = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20))
fun await(what: String, ms: Long = 15_000, rule: AndroidComposeTestRule<*, *>? = null, cond: () -> Boolean) {
    val end = System.currentTimeMillis() + ms
    while (!cond()) { if (System.currentTimeMillis() > end) throw AssertionError("timeout: $what"); idle(); rule?.waitForIdle(); Thread.sleep(10) }
}
fun shot(rule: AndroidComposeTestRule<*, out androidx.activity.ComponentActivity>, name: String) {
    repeat(20) { idle(); rule.waitForIdle(); Thread.sleep(5) }
    rule.runOnIdle {
        val v = rule.activity.window.decorView
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
        File(System.getProperty("shots") + "/$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
