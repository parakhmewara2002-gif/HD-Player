package com.hdplayer.feature.updater

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/**
 * Robolectric test for Android PackageManager archive verification.
 * Note: requires host conscrypt JNI (passes on x86_64 glibc CI / Android Studio;
 * unsupported on Alpine Linux musl aarch64 where Robolectric 4.14.1 lacks conscrypt_openjdk_jni-linux-aarch_64).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ApkVerifierRobolectricTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun rejectsAndDeletesCorruptArchive() {
        val ctx = RuntimeEnvironment.getApplication()
        val fakeApk = tempFolder.newFile("corrupt.apk").apply { writeBytes("not an apk".toByteArray()) }
        val sha = ApkDownloader.sha256Hex(fakeApk)
        val res = ApkVerifier(ctx).verify(
            apkFile = fakeApk,
            expectedPackageId = "com.hdplayer.video",
            expectedSha256 = sha,
            expectedSizeBytes = fakeApk.length(),
            currentVersionCode = 1000099L,
            trustedInstalledCertSha256s = setOf("a".repeat(64)),
        )
        assertTrue(res is ApkVerificationResult.Rejected)
        assertFalse("Corrupt APK must be deleted", fakeApk.exists())
    }
}
