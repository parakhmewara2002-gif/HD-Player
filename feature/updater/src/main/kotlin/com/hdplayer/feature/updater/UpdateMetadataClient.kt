package com.hdplayer.feature.updater

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

data class FetchResult(
    val statusCode: Int,
    val body: ByteArray?,
    val etag: String?,
    val retryAfterSeconds: Long? = null,
)

class RateLimitedException(
    val cooldownSeconds: Long?,
    message: String,
) : IOException(message)

class RedirectRejectedException(message: String) : IOException(message)

/**
 * HTTPS-only OkHttp client with auto-redirects DISABLED and a bounded 5-hop manual redirect loop
 * validating scheme, port, userinfo, host allowlist, and GitHub repo path prefix at EVERY hop.
 * Zero PATs or authentication headers are ever sent.
 */
class UpdateMetadataClient(
    private val config: UpdateConfig,
    private val verifier: MetadataVerifier,
    baseClient: OkHttpClient = defaultOkHttpClient(),
) {
    val httpClient: OkHttpClient = baseClient.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    suspend fun fetchBytes(
        url: String,
        manualCheck: Boolean = true,
        ifNoneMatchEtag: String? = null,
        maxBytes: Int = UpdateConfig.MAX_METADATA_BYTES,
    ): FetchResult = withContext(Dispatchers.IO) {
        val headers = mutableMapOf("User-Agent" to "HDPlayer/${config.installedVersionName}")
        if (manualCheck) headers["Cache-Control"] = "no-cache"
        if (!ifNoneMatchEtag.isNullOrBlank()) headers["If-None-Match"] = ifNoneMatchEtag

        executeWithValidatedRedirects(url, headers).use { response ->
            val code = response.code
            if (code == 304) {
                return@withContext FetchResult(304, null, response.header("ETag"))
            }
            if (code == 403 || code == 429) {
                val cooldown = parseRetryAfter(response)
                throw RateLimitedException(
                    cooldownSeconds = cooldown,
                    message = if (cooldown != null) {
                        "GitHub rate limit reached. Try again in ${cooldown}s."
                    } else {
                        "GitHub rate limit or access restriction (HTTP $code)."
                    },
                )
            }
            if (!response.isSuccessful) {
                throw IOException("Unexpected HTTP $code from update server")
            }
            val body = response.body ?: throw IOException("Empty response body")
            val bytes = readBounded(body.byteStream(), maxBytes)
            FetchResult(code, bytes, response.header("ETag"))
        }
    }

    internal fun executeWithValidatedRedirects(
        startUrl: String,
        headers: Map<String, String>,
    ): Response {
        var currentUrl = startUrl
        var hops = 0
        while (true) {
            try {
                verifier.validateDownloadUrl(currentUrl)
            } catch (t: Throwable) {
                throw RedirectRejectedException(t.message ?: "Blocked redirect target")
            }
            val reqBuilder = Request.Builder().url(currentUrl)
            headers.forEach { (k, v) -> reqBuilder.header(k, v) }
            val response = httpClient.newCall(reqBuilder.build()).execute()
            if (response.code in REDIRECT_CODES) {
                val location = response.header("Location")
                response.close()
                if (location.isNullOrBlank()) {
                    throw RedirectRejectedException("Redirect HTTP ${response.code} missing Location header")
                }
                if (++hops > UpdateConfig.MAX_REDIRECT_HOPS) {
                    throw RedirectRejectedException("Exceeded max redirect hops (${UpdateConfig.MAX_REDIRECT_HOPS})")
                }
                currentUrl = resolveRedirectUrl(currentUrl, location)
                continue
            }
            return response
        }
    }

    private fun resolveRedirectUrl(baseUrl: String, location: String): String {
        val parsedBase = baseUrl.toHttpUrlOrNull()
            ?: throw RedirectRejectedException("Invalid base URL: $baseUrl")
        val resolved = parsedBase.resolve(location)
            ?: throw RedirectRejectedException("Invalid redirect URL: $location")
        return resolved.toString()
    }

    private fun readBounded(stream: java.io.InputStream, maxBytes: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = stream.read(buf)
            if (n < 0) break
            total += n
            if (total > maxBytes) throw IOException("Response exceeds $maxBytes bytes limit")
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun parseRetryAfter(response: Response): Long? {
        response.header("Retry-After")?.toLongOrNull()?.let { return it.coerceAtLeast(1L) }
        val resetEpoch = response.header("X-RateLimit-Reset")?.toLongOrNull() ?: return null
        val remaining = resetEpoch - (System.currentTimeMillis() / 1000L)
        return remaining.coerceAtLeast(1L)
    }

    companion object {
        private val REDIRECT_CODES = setOf(301, 302, 303, 307, 308)

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build()
    }
}
