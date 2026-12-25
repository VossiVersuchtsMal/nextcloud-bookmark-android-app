package io.github.vossiversuchtsmal.bkmrks.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class PageInfo(val title: String, val description: String)

/** Reads title and short description from a web page. */
@Singleton
class PageInfoFetcher @Inject constructor(okHttpClient: OkHttpClient) {

    // Own settings: give up early, and keep the visited addresses out of the log
    private val client = okHttpClient.newBuilder()
        .apply { interceptors().clear() }
        .callTimeout(12, TimeUnit.SECONDS)
        .build()

    /** Returns null if the page cannot be read or says nothing about itself. */
    suspend fun fetch(url: HttpUrl): PageInfo? = withContext(Dispatchers.IO) {
        runCatching {
            val pageRequest = Request.Builder().url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android; Mobile) Bkmrks/1.0")
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", Locale.getDefault().toLanguageTag())
                .build()
            client.newCall(pageRequest).execute().use { response ->
                val body = response.body
                val type = body?.contentType()
                if (!response.isSuccessful || body == null) return@use null
                if (type != null && !type.subtype.contains("html")) return@use null
                // Without a charset in the header, jsoup looks for it in the page
                val html = body.source().apply { request(MAX_BYTES) }.buffer
                    .let { it.readByteArray(minOf(it.size, MAX_BYTES)) }
                Jsoup.parse(html.inputStream(), type?.charset()?.name(), response.request.url.toString())
                    .toPageInfo()
            }
        }.getOrNull()
    }

    private fun Document.toPageInfo(): PageInfo? {
        val pageTitle = meta("og:title") ?: title().clean()
        val description = meta("og:description")
            ?: meta("description")
            ?: meta("twitter:description")
            ?: firstParagraph()
        if (pageTitle == null && description == null) return null
        return PageInfo(pageTitle.orEmpty().shorten(200), description.orEmpty().shorten(500))
    }

    private fun Document.meta(name: String): String? =
        select("meta[property=$name], meta[name=$name]").firstNotNullOfOrNull { it.attr("content").clean() }

    private fun Document.firstParagraph(): String? =
        sequenceOf("article p", "main p", "p")
            .flatMap { select(it).asSequence() }
            .mapNotNull { it.text().clean() }
            .firstOrNull { it.length >= 80 }

    private fun String.clean(): String? = replace(Regex("\\s+"), " ").trim().ifEmpty { null }

    /** Cuts at a word boundary. */
    private fun String.shorten(max: Int): String =
        if (length <= max) this else take(max - 1).substringBeforeLast(' ').trimEnd() + "…"

    companion object {
        private const val MAX_BYTES = 2L * 1024 * 1024

        /** The address if it is a complete web address; a missing "https://" is added. */
        fun parseUrl(text: String): HttpUrl? {
            val url = text.trim()
            if (url.isEmpty() || url.any { it.isWhitespace() }) return null
            return (if ("://" in url) url else "https://$url").toHttpUrlOrNull()
                ?.takeIf { '.' in it.host.trim('.') }
        }
    }
}
