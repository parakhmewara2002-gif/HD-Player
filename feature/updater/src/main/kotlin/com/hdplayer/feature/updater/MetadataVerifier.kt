package com.hdplayer.feature.updater

import com.google.crypto.tink.subtle.Ed25519Verify
import com.hdplayer.core.common.update.UpdateChannel
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Verifies detached Ed25519 signatures over EXACT unmodified raw UTF-8 JSON bytes
 * using Google Tink (API 24+ safe) and validates every metadata field strictly.
 */
class MetadataVerifier(
    private val config: UpdateConfig,
) {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        ignoreUnknownKeys = false
        isLenient = false
        explicitNulls = true
    }

    private val sha256Regex = Regex("^[0-9a-f]{64}$")

    fun verifyAndParse(
        rawJsonBytes: ByteArray,
        signatureBase64: String,
        expectedChannel: UpdateChannel,
    ): Result<UpdateMetadata> = runCatching {
        require(rawJsonBytes.isNotEmpty()) { "Empty update metadata payload" }
        require(rawJsonBytes.size <= UpdateConfig.MAX_METADATA_BYTES) {
            "Metadata exceeds ${UpdateConfig.MAX_METADATA_BYTES} bytes limit"
        }
        val sigBytes = decodeBase64Strict(signatureBase64.trim())
            ?: error("Malformed Base64 metadata signature")
        require(sigBytes.size == 64) {
            "Ed25519 signature must be exactly 64 raw bytes (got ${sigBytes.size})"
        }

        val text = String(rawJsonBytes, Charsets.UTF_8)
        val metadata = json.decodeFromString(UpdateMetadata.serializer(), text)

        require(metadata.schemaVersion == 1) { "Unsupported metadata schemaVersion: ${metadata.schemaVersion}" }
        require(metadata.packageId == config.applicationId) {
            "Unexpected packageId '${metadata.packageId}' (expected '${config.applicationId}')"
        }
        require(metadata.channel == expectedChannel.wireName) {
            "Unexpected channel '${metadata.channel}' (expected '${expectedChannel.wireName}')"
        }
        require(metadata.versionName.isNotBlank()) { "Blank versionName" }
        require(metadata.versionCode >= 1L) { "Invalid versionCode: ${metadata.versionCode}" }
        require(metadata.minimumSupportedVersion >= 0L) { "Invalid minimumSupportedVersion" }
        require(isValidIso8601(metadata.releaseDate)) { "Invalid ISO-8601 releaseDate: ${metadata.releaseDate}" }

        // Look up pinned Ed25519 public key by keyId BEFORE trusting any metadata claim.
        val keyEntry = config.trustedPublicKeys.firstOrNull { it.keyId == metadata.keyId }
            ?: error("Untrusted or unknown metadata keyId: ${metadata.keyId}")
        val pubKeyBytes = decodeBase64Strict(keyEntry.ed25519PubKeyBase64.trim())
            ?: error("Malformed embedded Ed25519 public key")
        require(pubKeyBytes.size == 32) { "Ed25519 public key must be 32 raw bytes" }

        // Verify exact raw UTF-8 JSON bytes (no re-serialization!).
        Ed25519Verify(pubKeyBytes).verify(sigBytes, rawJsonBytes)

        // Validate primary asset & all split entries.
        validateAssetUrlAndHash(metadata.apkDownloadUrl, metadata.apkSha256, metadata.apkSizeBytes)
        metadata.assets.forEach { asset ->
            require(asset.abi.isNotBlank()) { "Blank asset ABI" }
            validateAssetUrlAndHash(asset.apkDownloadUrl, asset.apkSha256, asset.apkSizeBytes)
        }
        metadata
    }

    fun validateDownloadUrl(url: String, allowHttpForTests: Boolean = config.allowHttpForTestsOnly): Unit {
        val parsed = url.toHttpUrlOrNull() ?: error("Malformed URL: $url")
        if (!allowHttpForTests) {
            require(parsed.scheme.equals("https", ignoreCase = true)) { "Non-HTTPS URL rejected: $url" }
            require(parsed.port == 443) { "Unexpected port ${parsed.port} rejected" }
        } else {
            require(parsed.scheme == "http" || parsed.scheme == "https") { "Unsupported scheme: ${parsed.scheme}" }
        }
        require(parsed.encodedUsername.isEmpty() && parsed.encodedPassword.isEmpty()) {
            "URL userinfo is not permitted"
        }
        val host = parsed.host.lowercase(Locale.ROOT)
        require(host in config.allowedHosts) { "Host not in allowlist: $host" }
        if (host == "github.com" && config.githubOwner.isNotBlank() && config.githubRepo.isNotBlank()) {
            val tagPrefix = "/${config.githubOwner}/${config.githubRepo}/releases/download/"
            val latestPrefix = "/${config.githubOwner}/${config.githubRepo}/releases/latest/download/"
            require(
                parsed.encodedPath.startsWith(tagPrefix) || parsed.encodedPath.startsWith(latestPrefix)
            ) {
                "GitHub download path must stay under $tagPrefix or $latestPrefix"
            }
        }
    }

    private fun validateAssetUrlAndHash(url: String, sha256: String, sizeBytes: Long) {
        validateDownloadUrl(url)
        require(sha256Regex.matches(sha256)) { "Invalid SHA-256 hex digest: $sha256" }
        require(sizeBytes in 1L..UpdateConfig.MAX_APK_BYTES) {
            "APK size out of allowed range: $sizeBytes"
        }
    }

    private fun isValidIso8601(value: String): Boolean {
        val formats = listOf("yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd")
        return formats.any { fmt ->
            val sdf = SimpleDateFormat(fmt, Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val pos = ParsePosition(0)
            val parsed = sdf.parse(value, pos)
            parsed != null && pos.index == value.length
        }
    }

    companion object {
        /**
         * Strict RFC 4648 Base64 decoder compatible with API 24–36 AND plain JVM unit tests
         * (avoids java.util.Base64 which requires API 26+ without core-library desugaring).
         */
        fun decodeBase64Strict(value: String): ByteArray? {
            if (value.isEmpty() || value.length % 4 != 0) return null
            val table = IntArray(128) { -1 }
            val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
            for (i in alphabet.indices) table[alphabet[i].code] = i
            val out = java.io.ByteArrayOutputStream((value.length / 4) * 3)
            var i = 0
            while (i < value.length) {
                val c0 = value[i].code
                val c1 = value[i + 1].code
                val c2 = value[i + 2].code
                val c3 = value[i + 3].code
                if (c0 >= 128 || c1 >= 128 || c2 >= 128 || c3 >= 128) return null
                val v0 = table[c0]
                val v1 = table[c1]
                if (v0 < 0 || v1 < 0) return null
                val pad2 = c2 == '='.code
                val pad3 = c3 == '='.code
                if (pad2 && !pad3) return null
                if ((pad2 || pad3) && i + 4 != value.length) return null
                val v2 = if (pad2) 0 else table[c2]
                val v3 = if (pad3) 0 else table[c3]
                if ((!pad2 && v2 < 0) || (!pad3 && v3 < 0)) return null
                val triple = (v0 shl 18) or (v1 shl 12) or (v2 shl 6) or v3
                out.write((triple shr 16) and 0xFF)
                if (!pad2) out.write((triple shr 8) and 0xFF)
                if (!pad3) out.write(triple and 0xFF)
                i += 4
            }
            return out.toByteArray()
        }
    }
}
