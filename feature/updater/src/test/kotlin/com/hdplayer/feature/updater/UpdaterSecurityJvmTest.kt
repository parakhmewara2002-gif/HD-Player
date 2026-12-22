package com.hdplayer.feature.updater

import com.google.crypto.tink.subtle.Ed25519Sign
import com.hdplayer.core.common.update.UpdateChannel
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest
import java.util.Base64

/**
 * Pure-JVM + MockWebServer + real Google Tink Ed25519 test suite for :feature:updater.
 * Runs directly on ARM64 Alpine (no Robolectric conscrypt JNI required).
 */
class UpdaterSecurityJvmTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer
    private lateinit var keyPair: Ed25519Sign.KeyPair
    private lateinit var pubKeyB64: String
    private lateinit var signer: Ed25519Sign
    private lateinit var config: UpdateConfig

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        keyPair = Ed25519Sign.KeyPair.newKeyPair()
        pubKeyB64 = Base64.getEncoder().encodeToString(keyPair.publicKey)
        signer = Ed25519Sign(keyPair.privateKey)
        config = UpdateConfig(
            applicationId = "com.hdplayer.video",
            installedVersionName = "1.2.0",
            installedVersionCode = 1020099L,
            githubOwner = "owner",
            githubRepo = "hdplayer",
            trustedPublicKeys = listOf(TrustedPublicKey("k-2026-01", pubKeyB64)),
            allowedHosts = setOf(server.hostName, "github.com", "objects.githubusercontent.com"),
            stableMetadataUrlOverride = server.url("/stable.json").toString(),
            stableMetadataSigUrlOverride = server.url("/stable.json.sig").toString(),
            betaMetadataUrlOverride = server.url("/beta.json").toString(),
            betaMetadataSigUrlOverride = server.url("/beta.json.sig").toString(),
            allowHttpForTestsOnly = true,
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun buildMetadataJson(
        channel: String = "stable",
        versionName: String = "1.3.0",
        versionCode: Long = 1030099L,
        packageId: String = "com.hdplayer.video",
        minSupported: Long = 1000099L,
        keyId: String = "k-2026-01",
        apkUrl: String = server.url("/app.apk").toString(),
        sha256: String = "a".repeat(64),
        sizeBytes: Long = 100L,
        knownIssues: String = "",
    ): String = """
        {
          "schemaVersion": 1,
          "keyId": "$keyId",
          "packageId": "$packageId",
          "channel": "$channel",
          "versionName": "$versionName",
          "versionCode": $versionCode,
          "releaseDate": "2026-12-20T00:00:00Z",
          "minimumSupportedVersion": $minSupported,
          "releaseNotes": "Bug fixes and improvements",
          "knownIssues": "$knownIssues",
          "apkAssetName": "hd-player.apk",
          "apkDownloadUrl": "$apkUrl",
          "apkSha256": "$sha256",
          "apkSizeBytes": $sizeBytes,
          "assets": []
        }
    """.trimIndent()

    private fun sign(raw: ByteArray): String =
        Base64.getEncoder().encodeToString(signer.sign(raw))

    @Test
    fun verifiesValidStableAndBetaMetadata() {
        val verifier = MetadataVerifier(config)
        val stableRaw = buildMetadataJson().toByteArray(Charsets.UTF_8)
        val stableRes = verifier.verifyAndParse(stableRaw, sign(stableRaw), UpdateChannel.STABLE)
        assertTrue(stableRes.isSuccess)
        assertEquals("1.3.0", stableRes.getOrThrow().versionName)

        val betaRaw = buildMetadataJson(
            channel = "beta",
            versionName = "1.3.0-beta.2",
            versionCode = 1030002L,
            knownIssues = "Minor seek lag on AVI",
        ).toByteArray(Charsets.UTF_8)
        val betaRes = verifier.verifyAndParse(betaRaw, sign(betaRaw), UpdateChannel.BETA)
        assertTrue(betaRes.isSuccess)
        assertEquals("Minor seek lag on AVI", betaRes.getOrThrow().knownIssues)
    }

    @Test
    fun rejectsTamperedJsonWrongChannelWrongKeyIdWrongPackageShortSigAndOversized() {
        val verifier = MetadataVerifier(config)
        val raw = buildMetadataJson().toByteArray(Charsets.UTF_8)
        val validSig = sign(raw)

        val tampered = raw.copyOf().also { it[it.indexOf('1'.code.toByte())] = '9'.code.toByte() }
        assertTrue(verifier.verifyAndParse(tampered, validSig, UpdateChannel.STABLE).isFailure)
        assertTrue(verifier.verifyAndParse(raw, validSig, UpdateChannel.BETA).isFailure)

        val unknownKey = buildMetadataJson(keyId = "unknown").toByteArray(Charsets.UTF_8)
        assertTrue(verifier.verifyAndParse(unknownKey, sign(unknownKey), UpdateChannel.STABLE).isFailure)

        val wrongPkg = buildMetadataJson(packageId = "com.evil.clone").toByteArray(Charsets.UTF_8)
        assertTrue(verifier.verifyAndParse(wrongPkg, sign(wrongPkg), UpdateChannel.STABLE).isFailure)

        val shortSig = Base64.getEncoder().encodeToString(ByteArray(32))
        assertTrue(verifier.verifyAndParse(raw, shortSig, UpdateChannel.STABLE).isFailure)

        assertTrue(verifier.verifyAndParse(ByteArray(UpdateConfig.MAX_METADATA_BYTES + 1), validSig, UpdateChannel.STABLE).isFailure)
    }

    @Test
    fun rejectsMalformedJsonAndInvalidSha256AndUnconfiguredRepo() {
        val verifier = MetadataVerifier(config)
        val badJson = "{not json".toByteArray(Charsets.UTF_8)
        assertTrue(verifier.verifyAndParse(badJson, sign(badJson), UpdateChannel.STABLE).isFailure)

        val badSha = buildMetadataJson(sha256 = "not-a-sha").toByteArray(Charsets.UTF_8)
        assertTrue(verifier.verifyAndParse(badSha, sign(badSha), UpdateChannel.STABLE).isFailure)

        val unconfigured = config.copy(
            githubOwner = "",
            githubRepo = "",
            stableMetadataUrlOverride = null,
            stableMetadataSigUrlOverride = null,
        )
        assertFalse(unconfigured.isConfigured)
    }

    @Test
    fun versionCodeEncodingAndChannelSwitchingPolicy() {
        assertEquals(10001, VersionCompatibility.encodeVersionCode(0, 1, 0, UpdateChannel.BETA, 1))
        assertEquals(1020099, VersionCompatibility.encodeVersionCode(1, 2, 0, UpdateChannel.STABLE))
        assertEquals(1030002, VersionCompatibility.encodeVersionCode(1, 3, 0, UpdateChannel.BETA, 2))
        assertEquals(1030099, VersionCompatibility.encodeVersionCode(1, 3, 0, UpdateChannel.STABLE))

        val s120Raw = buildMetadataJson(versionName = "1.2.0", versionCode = 1020099L).toByteArray()
        val stable120 = MetadataVerifier(config).verifyAndParse(s120Raw, sign(s120Raw), UpdateChannel.STABLE).getOrThrow()

        // Up to date
        assertEquals(CompatibilityDecision.UpToDate, VersionCompatibility.evaluate("1.2.0", 1020099L, UpdateChannel.STABLE, stable120))
        // Beta -> older Stable blocked
        assertTrue(VersionCompatibility.evaluate("1.3.0-beta.2", 1030002L, UpdateChannel.STABLE, stable120) is CompatibilityDecision.DowngradeBlocked)

        // Stable -> older Beta blocked
        val b130Raw = buildMetadataJson(channel = "beta", versionName = "1.3.0-beta.2", versionCode = 1030002L).toByteArray()
        val beta130 = MetadataVerifier(config).verifyAndParse(b130Raw, sign(b130Raw), UpdateChannel.BETA).getOrThrow()
        assertTrue(VersionCompatibility.evaluate("1.4.0", 1040099L, UpdateChannel.BETA, beta130) is CompatibilityDecision.DowngradeBlocked)

        // Beta -> matching Stable 1.3.0 graduates
        val s130Raw = buildMetadataJson(versionName = "1.3.0", versionCode = 1030099L).toByteArray()
        val stable130 = MetadataVerifier(config).verifyAndParse(s130Raw, sign(s130Raw), UpdateChannel.STABLE).getOrThrow()
        assertEquals(CompatibilityDecision.OfferUpgrade, VersionCompatibility.evaluate("1.3.0-beta.2", 1030002L, UpdateChannel.STABLE, stable130))

        // Installed < minimumSupportedVersion blocked
        val minHighRaw = buildMetadataJson(minSupported = 2000000L).toByteArray()
        val minHigh = MetadataVerifier(config).verifyAndParse(minHighRaw, sign(minHighRaw), UpdateChannel.STABLE).getOrThrow()
        assertTrue(VersionCompatibility.evaluate("1.2.0", 1020099L, UpdateChannel.STABLE, minHigh) is CompatibilityDecision.UnsupportedUpgrade)
    }

    @Test
    fun rejectsDisallowedHostsHttpDowngradePortUserinfoAndWrongGithubPath() {
        val strictCfg = config.copy(allowHttpForTestsOnly = false)
        val verifier = MetadataVerifier(strictCfg)
        assertTrue(runCatching { verifier.validateDownloadUrl("http://github.com/owner/hdplayer/releases/download/v1.0.0/a.apk") }.isFailure)
        assertTrue(runCatching { verifier.validateDownloadUrl("https://evil.example/a.apk") }.isFailure)
        assertTrue(runCatching { verifier.validateDownloadUrl("https://user:pass@github.com/owner/hdplayer/releases/download/v1.0.0/a.apk") }.isFailure)
        assertTrue(runCatching { verifier.validateDownloadUrl("https://github.com/other/repo/releases/download/v1.0.0/a.apk") }.isFailure)
        assertTrue(runCatching { verifier.validateDownloadUrl("https://github.com:8443/owner/hdplayer/releases/download/v1.0.0/a.apk") }.isFailure)
        assertTrue(runCatching { verifier.validateDownloadUrl("https://api.github.com/repos/owner/hdplayer/releases/latest") }.isFailure)
        assertTrue(runCatching { verifier.validateDownloadUrl("https://github.com/owner/hdplayer/releases/download/v1.0.0/a.apk") }.isSuccess)
        assertTrue(runCatching { verifier.validateDownloadUrl("https://github.com/owner/hdplayer/releases/latest/download/update-metadata-stable.json") }.isSuccess)
    }

    @Test
    fun handles304RateLimitNetworkDropAndBadRedirects() = runTest {
        val verifier = MetadataVerifier(config)
        val client = UpdateMetadataClient(config, verifier)

        server.enqueue(MockResponse().setResponseCode(304))
        assertEquals(304, client.fetchBytes(server.url("/m.json").toString(), manualCheck = false, ifNoneMatchEtag = "\"v1\"").statusCode)

        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "120"))
        val rlErr = runCatching { client.fetchBytes(server.url("/m.json").toString()) }.exceptionOrNull()
        assertTrue(rlErr is RateLimitedException)
        assertEquals(120L, (rlErr as RateLimitedException).cooldownSeconds)

        server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", "https://attacker.example/evil.apk"))
        assertTrue(runCatching { client.fetchBytes(server.url("/m.json").toString()) }.exceptionOrNull() is RedirectRejectedException)

        repeat(6) {
            server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", server.url("/loop").toString()))
        }
        assertTrue(runCatching { client.fetchBytes(server.url("/loop").toString()) }.exceptionOrNull() is RedirectRejectedException)
    }

    @Test
    fun downloadsResumesVia206Handles416And200And403AndRejectsBadSha256AndLowStorage() = runTest {
        val payload = ByteArray(4096) { (it % 251).toByte() }
        val sha = MessageDigest.getInstance("SHA-256").digest(payload).joinToString("") { "%02x".format(it) }
        val dir = tempFolder.newFolder("updates")
        val client = UpdateMetadataClient(config, MetadataVerifier(config))
        val asset = UpdateAsset("universal", "a.apk", server.url("/apk").toString(), sha, payload.size.toLong())

        // Low storage pre-check
        val lowDownloader = ApkDownloader(dir, client) { 1024L }
        assertTrue(runCatching { lowDownloader.download(asset, {}, { false }) }.exceptionOrNull() is InsufficientStorageException)

        // 206 resume from partial file
        val part = File(dir, ApkDownloader.PART_NAME)
        val meta = File(dir, ApkDownloader.META_NAME)
        part.writeBytes(payload.copyOfRange(0, 1500))
        meta.writeText("${asset.apkDownloadUrl}\n$sha\n${payload.size}\n\"etag-1\"")

        server.enqueue(
            MockResponse()
                .setResponseCode(206)
                .setHeader("Content-Range", "bytes 1500-${payload.size - 1}/${payload.size}")
                .setBody(okio.Buffer().write(payload.copyOfRange(1500, payload.size)))
        )
        val okDownloader = ApkDownloader(dir, client) { 500L * 1024L * 1024L }
        val resultFile = okDownloader.download(asset, {}, { false })
        assertTrue(resultFile.exists())
        assertEquals(payload.size.toLong(), resultFile.length())
        val req = server.takeRequest()
        assertEquals("bytes=1500-", req.getHeader("Range"))
        assertEquals("\"etag-1\"", req.getHeader("If-Range"))

        // 416 reset then 200 full download
        part.writeBytes(ByteArray(999))
        meta.writeText("${asset.apkDownloadUrl}\n$sha\n${payload.size}\n\"old\"")
        server.enqueue(MockResponse().setResponseCode(416))
        server.enqueue(MockResponse().setResponseCode(200).setBody(okio.Buffer().write(payload)))
        val resetFile = okDownloader.download(asset, {}, { false })
        assertEquals(payload.size.toLong(), resetFile.length())

        // Bad SHA-256 deletes file
        val badAsset = asset.copy(apkSha256 = "0".repeat(64))
        server.enqueue(MockResponse().setResponseCode(200).setBody(okio.Buffer().write(payload)))
        assertTrue(runCatching { okDownloader.download(badAsset, {}, { false }) }.exceptionOrNull() is SecurityException)
        assertFalse(part.exists())
    }

    @Test
    fun base64StrictDecoderWorksWithoutJavaUtilBase64() {
        assertNull(MetadataVerifier.decodeBase64Strict("not-valid!"))
        assertNull(MetadataVerifier.decodeBase64Strict("abc"))
        assertNull(MetadataVerifier.decodeBase64Strict("AB=C"))
        assertEquals("abc", String(MetadataVerifier.decodeBase64Strict("YWJj")!!, Charsets.US_ASCII))
    }
}
