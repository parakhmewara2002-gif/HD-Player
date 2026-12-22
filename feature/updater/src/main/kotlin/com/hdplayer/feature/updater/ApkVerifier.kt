package com.hdplayer.feature.updater

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.security.MessageDigest
import java.util.Locale

sealed interface ApkVerificationResult {
    data object Valid : ApkVerificationResult
    data class Rejected(val reason: String) : ApkVerificationResult
}

/**
 * Verifies downloaded APK integrity, identity, monotonic versionCode, and signing-cert continuity.
 * - Constant-time SHA-256 + exact file size.
 * - PackageManager.PackageInfoFlags on API 33+ vs legacy Int flags on API 24–32.
 * - Fail closed on archive == null.
 * - PackageInfoCompat.getLongVersionCode(archive) for API 24–27 safety.
 * - API 28+: require signingInfo != null, reject hasMultipleSigners(), match signingCertificateHistory (v3 lineage).
 * - API 24–27: require single signature matching original v2 cert.
 * Deletes the APK immediately on any rejection!
 */
class ApkVerifier(
    private val context: Context,
) {
    fun verify(
        apkFile: File,
        expectedPackageId: String,
        expectedSha256: String,
        expectedSizeBytes: Long,
        currentVersionCode: Long,
        trustedInstalledCertSha256s: Set<String> = readInstalledCertSha256s(context),
    ): ApkVerificationResult {
        if (!apkFile.exists()) {
            return ApkVerificationResult.Rejected("Downloaded APK file is missing.")
        }
        fun reject(reason: String): ApkVerificationResult {
            apkFile.delete()
            return ApkVerificationResult.Rejected(reason)
        }

        if (!SHA256_HEX_REGEX.matches(expectedSha256)) {
            return reject("Invalid expected SHA-256 format.")
        }
        if (apkFile.length() != expectedSizeBytes) {
            return reject("APK size mismatch (${apkFile.length()} != $expectedSizeBytes bytes).")
        }
        val actualHash = ApkDownloader.sha256Hex(apkFile)
        val okHash = MessageDigest.isEqual(
            ApkDownloader.hexToBytes(actualHash),
            ApkDownloader.hexToBytes(expectedSha256),
        )
        if (!okHash) {
            return reject("APK SHA-256 mismatch.")
        }

        val pm = context.packageManager
        val archive = getArchiveInfoCompat(pm, apkFile.absolutePath)
            ?: return reject("Downloaded APK is corrupt or unreadable by Android PackageManager.")

        if (archive.packageName != expectedPackageId) {
            return reject("APK packageId mismatch ('${archive.packageName}' != '$expectedPackageId').")
        }

        val archiveVersionCode = PackageInfoCompat.getLongVersionCode(archive)
        if (archiveVersionCode <= currentVersionCode) {
            return reject("APK versionCode ($archiveVersionCode) is not newer than installed ($currentVersionCode). Downgrade blocked.")
        }

        if (trustedInstalledCertSha256s.isEmpty()) {
            return reject("Unable to determine trusted installed signing certificate.")
        }

        val certCheck = verifyArchiveSignerContinuity(archive, trustedInstalledCertSha256s)
        if (certCheck != null) return reject(certCheck)

        return ApkVerificationResult.Valid
    }

    @Suppress("DEPRECATION")
    private fun getArchiveInfoCompat(pm: PackageManager, path: String): PackageInfo? {
        val flagBits = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(flagBits.toLong()))
        } else {
            pm.getPackageArchiveInfo(path, flagBits)
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyArchiveSignerContinuity(
        archive: PackageInfo,
        trustedCerts: Set<String>,
    ): String? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = archive.signingInfo ?: return "APK missing signingInfo."
            if (info.hasMultipleSigners()) {
                return "APK has unexpected multiple signers; rejected."
            }
            val history = info.signingCertificateHistory
            if (history.isNullOrEmpty()) return "APK signingCertificateHistory is empty."
            // Match Android v3 key-rotation upgrade semantics: the installed app's current signer
            // must appear in the archive's signingCertificateHistory (prevents downgrade to a rotated-out old key).
            val archiveCertHashes = history.map { certSha256(it.toByteArray()) }.toSet()
            if (archiveCertHashes.intersect(trustedCerts).isEmpty()) {
                "APK signing certificate does not match installed HD Player certificate lineage."
            } else {
                null
            }
        } else {
            val sigs = archive.signatures
            if (sigs == null || sigs.size != 1) {
                return "APK must have exactly one signing certificate on API 24–27."
            }
            val archiveCert = certSha256(sigs[0].toByteArray())
            if (archiveCert !in trustedCerts) {
                "APK signing certificate does not match installed HD Player v2 certificate."
            } else {
                null
            }
        }
    }

    companion object {
        fun certSha256(certBytes: ByteArray): String =
            MessageDigest.getInstance("SHA-256").digest(certBytes)
                .joinToString("") { "%02x".format(Locale.ROOT, it) }

        @Suppress("DEPRECATION")
        fun readInstalledCertSha256s(context: Context): Set<String> = runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                PackageManager.GET_SIGNATURES
            }
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                pm.getPackageInfo(context.packageName, flags)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = info.signingInfo ?: return@runCatching emptySet()
                val certs = if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    // Use current active signer (last entry in signingCertificateHistory) so rotated-out old keys cannot spoof updates.
                    signingInfo.signingCertificateHistory?.lastOrNull()?.let { arrayOf(it) }
                        ?: signingInfo.apkContentsSigners
                }
                certs?.map { certSha256(it.toByteArray()) }?.toSet() ?: emptySet()
            } else {
                info.signatures?.map { certSha256(it.toByteArray()) }?.toSet() ?: emptySet()
            }
        }.getOrDefault(emptySet())

        private val SHA256_HEX_REGEX = Regex("^[0-9a-fA-F]{64}$")
    }
}
