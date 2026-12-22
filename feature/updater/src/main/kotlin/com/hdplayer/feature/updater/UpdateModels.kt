package com.hdplayer.feature.updater

import com.hdplayer.core.common.update.UpdateChannel
import kotlinx.serialization.Serializable

@Serializable
data class TrustedPublicKey(
    val keyId: String,
    val ed25519PubKeyBase64: String,
)

@Serializable
data class UpdateAsset(
    val abi: String,
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkSha256: String,
    val apkSizeBytes: Long,
)

@Serializable
data class UpdateMetadata(
    val schemaVersion: Int,
    val keyId: String,
    val packageId: String,
    val channel: String,
    val versionName: String,
    val versionCode: Long,
    val releaseDate: String,
    val minimumSupportedVersion: Long,
    val releaseNotes: String,
    val knownIssues: String = "",
    val apkAssetName: String,
    val apkDownloadUrl: String,
    val apkSha256: String,
    val apkSizeBytes: Long,
    val assets: List<UpdateAsset> = emptyList(),
)

data class UpdateConfig(
    val applicationId: String,
    val installedVersionName: String,
    val installedVersionCode: Long,
    val githubOwner: String,
    val githubRepo: String,
    val trustedPublicKeys: List<TrustedPublicKey>,
    val inAppInstallEnabled: Boolean = true,
    val allowedHosts: Set<String> = DEFAULT_ALLOWED_HOSTS,
    /** Override URLs strictly for local MockWebServer tests; production derives from owner/repo. */
    val stableMetadataUrlOverride: String? = null,
    val stableMetadataSigUrlOverride: String? = null,
    val betaMetadataUrlOverride: String? = null,
    val betaMetadataSigUrlOverride: String? = null,
    val allowHttpForTestsOnly: Boolean = false,
) {
    val isConfigured: Boolean
        get() = (stableMetadataUrlOverride != null && stableMetadataSigUrlOverride != null) ||
            (githubOwner.isNotBlank() && githubRepo.isNotBlank() && trustedPublicKeys.isNotEmpty())

    val stableMetadataUrl: String
        get() = stableMetadataUrlOverride
            ?: "https://github.com/$githubOwner/$githubRepo/releases/latest/download/update-metadata-stable.json"

    val stableMetadataSigUrl: String
        get() = stableMetadataSigUrlOverride
            ?: "https://github.com/$githubOwner/$githubRepo/releases/latest/download/update-metadata-stable.json.sig"

    val betaMetadataUrl: String
        get() = betaMetadataUrlOverride
            ?: "https://github.com/$githubOwner/$githubRepo/releases/download/beta-channel/update-metadata-beta.json"

    val betaMetadataSigUrl: String
        get() = betaMetadataSigUrlOverride
            ?: "https://github.com/$githubOwner/$githubRepo/releases/download/beta-channel/update-metadata-beta.json.sig"

    val releasesPageUrl: String?
        get() = if (githubOwner.isNotBlank() && githubRepo.isNotBlank()) {
            "https://github.com/$githubOwner/$githubRepo/releases"
        } else {
            null
        }

    fun selectAssetForAbis(metadata: UpdateMetadata, supportedAbis: List<String>): UpdateAsset {
        if (metadata.assets.isNotEmpty()) {
            for (abi in supportedAbis) {
                metadata.assets.firstOrNull { it.abi.equals(abi, ignoreCase = true) }?.let { return it }
            }
            metadata.assets.firstOrNull { it.abi.equals("universal", ignoreCase = true) }?.let { return it }
        }
        return UpdateAsset(
            abi = "universal",
            apkAssetName = metadata.apkAssetName,
            apkDownloadUrl = metadata.apkDownloadUrl,
            apkSha256 = metadata.apkSha256,
            apkSizeBytes = metadata.apkSizeBytes,
        )
    }

    companion object {
        val DEFAULT_ALLOWED_HOSTS = setOf(
            "github.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com",
        )
        const val MAX_METADATA_BYTES = 128 * 1024
        const val MAX_APK_BYTES = 250L * 1024L * 1024L
        const val MAX_REDIRECT_HOPS = 5
    }
}

sealed interface CompatibilityDecision {
    data object UpToDate : CompatibilityDecision
    data object OfferUpgrade : CompatibilityDecision
    data class DowngradeBlocked(val reason: String) : CompatibilityDecision
    data class UnsupportedUpgrade(val reason: String) : CompatibilityDecision
}

/** Monotonic versionCode arithmetic & Stable/Beta compatibility policy. */
object VersionCompatibility {
    fun encodeVersionCode(major: Int, minor: Int, patch: Int, channel: UpdateChannel, betaNumber: Int = 1): Int {
        require(major in 0..2000) { "major out of range: $major" }
        require(minor in 0..99) { "minor out of range: $minor" }
        require(patch in 0..99) { "patch out of range: $patch" }
        val chBuild = when (channel) {
            UpdateChannel.STABLE -> 99
            UpdateChannel.BETA -> {
                require(betaNumber in 1..89) { "betaNumber must be 1..89: $betaNumber" }
                betaNumber
            }
        }
        val code = (major * 1_000_000) + (minor * 10_000) + (patch * 100) + chBuild
        require(code >= 1) { "versionCode must be >= 1" }
        return code
    }

    fun evaluate(
        installedVersionName: String,
        installedVersionCode: Long,
        targetChannel: UpdateChannel,
        metadata: UpdateMetadata,
    ): CompatibilityDecision {
        if (installedVersionCode < metadata.minimumSupportedVersion) {
            return CompatibilityDecision.UnsupportedUpgrade(
                "Installed version ($installedVersionName / $installedVersionCode) is below the minimum supported version " +
                    "(${metadata.minimumSupportedVersion}) for direct upgrade. Review release notes for manual migration."
            )
        }
        if (metadata.versionCode == installedVersionCode) {
            return CompatibilityDecision.UpToDate
        }
        if (metadata.versionCode < installedVersionCode) {
            val installedIsBeta = installedVersionName.contains("-beta.", ignoreCase = true)
            val reason = when {
                installedIsBeta && targetChannel == UpdateChannel.STABLE ->
                    "Installed Beta ($installedVersionName) is newer than current Stable (${metadata.versionName}). " +
                        "Android does not allow automatic downgrades. You will move to Stable once ${metadata.versionName.substringBefore('-')} or a newer Stable reaches a higher version code."
                !installedIsBeta && targetChannel == UpdateChannel.BETA ->
                    "No newer Beta available (latest Beta ${metadata.versionName} is older than your installed Stable $installedVersionName)."
                else ->
                    "Available release (${metadata.versionName} / ${metadata.versionCode}) is older than installed ($installedVersionName / $installedVersionCode). Downgrade blocked."
            }
            return CompatibilityDecision.DowngradeBlocked(reason)
        }
        return CompatibilityDecision.OfferUpgrade
    }
}
