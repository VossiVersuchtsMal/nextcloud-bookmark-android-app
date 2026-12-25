package io.github.vossiversuchtsmal.bkmrks.network

import android.annotation.SuppressLint
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import java.security.KeyStore
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.Date
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HostnameVerifier
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.TrustManagerFactory
import javax.net.ssl.X509TrustManager

/** What a server presented, for the user to compare and confirm. */
data class ServerCertificate(
    val host: String,
    val port: Int,
    val subject: String,
    val validUntil: Date,
    /** SHA-256 in upper-case hex. */
    val fingerprint: String,
    /** The user trusted a different certificate for this server before. */
    val replacesTrusted: Boolean,
)

/**
 * Lets the user accept one certificate the platform does not trust, such as a self-signed
 * one. It counts only for the server it was confirmed for and only as long as the server
 * presents exactly this certificate. Every other connection is verified as usual.
 */
@Singleton
class CertificateTrust @Inject constructor(@ApplicationContext context: Context) {

    private class Trusted(val host: String, val port: Int, val fingerprint: String) {
        fun isFor(url: HttpUrl) = url.isHttps && url.host == host && url.port == port
    }

    private val store = context.getSharedPreferences("trusted_certificate", Context.MODE_PRIVATE)

    @Volatile private var trusted: Trusted? = load()
    @Volatile private var client: Pair<Trusted, OkHttpClient>? = null

    private val systemTrust: X509TrustManager by lazy {
        TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
            .apply { init(null as KeyStore?) }
            .trustManagers.filterIsInstance<X509TrustManager>().first()
    }

    /** Sends requests to the confirmed server through a client that knows its certificate. */
    val interceptor = Interceptor { chain ->
        val request = chain.request()
        val current = trusted
        if (current != null && current.isFor(request.url)) clientFor(current).newCall(request).execute()
        else chain.proceed(request)
    }

    fun trust(certificate: ServerCertificate) {
        store.edit()
            .putString("host", certificate.host)
            .putInt("port", certificate.port)
            .putString("fingerprint", certificate.fingerprint)
            .apply()
        trusted = Trusted(certificate.host, certificate.port, certificate.fingerprint)
    }

    fun forget() {
        store.edit().clear().apply()
        trusted = null
        client = null
    }

    /**
     * If [error] means that the certificate of [serverUrl] was rejected, returns that
     * certificate so the user can decide. No request is sent to the server for this.
     */
    suspend fun inspect(error: Throwable, serverUrl: String): ServerCertificate? {
        if (!isCertificateProblem(error)) return null
        val url = serverUrl.toHttpUrlOrNull()?.takeIf { it.isHttps } ?: return null
        val presented = withContext(Dispatchers.IO) { readCertificate(url) } ?: return null
        val known = trusted?.takeIf { it.isFor(url) }
        val fingerprint = presented.sha256()
        // Already confirmed, so the problem is something else
        if (known?.fingerprint == fingerprint) return null
        return ServerCertificate(
            host            = url.host,
            port            = url.port,
            subject         = presented.subjectX500Principal.name,
            validUntil      = presented.notAfter,
            fingerprint     = fingerprint,
            replacesTrusted = known != null,
        )
    }

    private fun load(): Trusted? {
        val host        = store.getString("host", null) ?: return null
        val fingerprint = store.getString("fingerprint", null) ?: return null
        return Trusted(host, store.getInt("port", 443), fingerprint)
    }

    private fun clientFor(current: Trusted): OkHttpClient {
        client?.let { (owner, existing) -> if (owner === current) return existing }
        val trustManager = ConfirmedOrSystemTrust(current.fingerprint)
        val strictNames  = OkHttpClient().hostnameVerifier
        return builder(trustManager)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .hostnameVerifier(HostnameVerifier { host, session ->
                val leaf = session.peerCertificates.firstOrNull() as? X509Certificate
                // The user confirmed this certificate for this host, whatever name is in it
                (host == current.host && leaf?.sha256() == current.fingerprint) || strictNames.verify(host, session)
            })
            .build()
            .also { client = current to it }
    }

    /** Runs only the TLS handshake, notes the certificate and then breaks off. */
    private fun readCertificate(url: HttpUrl): X509Certificate? {
        val recorder = RecordAndReject()
        val probe = builder(recorder)
            .callTimeout(15, TimeUnit.SECONDS)
            .retryOnConnectionFailure(false)
            .build()
        runCatching { probe.newCall(Request.Builder().url(url).head().build()).execute().close() }
        return recorder.presented
    }

    private fun builder(trustManager: X509TrustManager): OkHttpClient.Builder {
        val context = SSLContext.getInstance("TLS").apply { init(null, arrayOf(trustManager), null) }
        return OkHttpClient.Builder().sslSocketFactory(context.socketFactory, trustManager)
    }

    @SuppressLint("CustomX509TrustManager")
    private inner class ConfirmedOrSystemTrust(private val fingerprint: String) : X509TrustManager {
        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
            if (chain.isNotEmpty() && chain[0].sha256() == fingerprint) return
            systemTrust.checkServerTrusted(chain, authType)
        }
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) =
            systemTrust.checkClientTrusted(chain, authType)
        override fun getAcceptedIssuers(): Array<X509Certificate> = systemTrust.acceptedIssuers
    }

    @SuppressLint("CustomX509TrustManager")
    private class RecordAndReject : X509TrustManager {
        @Volatile var presented: X509Certificate? = null

        override fun checkServerTrusted(chain: Array<X509Certificate>, authType: String) {
            presented = chain.firstOrNull()
            throw CertificateException("Only reading the certificate")
        }
        override fun checkClientTrusted(chain: Array<X509Certificate>, authType: String) =
            throw CertificateException("Not supported")
        override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    }

    private companion object {
        fun X509Certificate.sha256(): String =
            MessageDigest.getInstance("SHA-256").digest(encoded).joinToString("") { "%02X".format(it) }

        fun isCertificateProblem(error: Throwable): Boolean =
            generateSequence(error) { it.cause }.take(10)
                .any { it is CertificateException || it is SSLPeerUnverifiedException }
    }
}
