package com.hdplayer.core.common.update

import kotlinx.coroutines.flow.StateFlow

enum class UpdateChannel(val wireName: String) {
    STABLE("stable"),
    BETA("beta"),
}

data class AvailableUpdateInfo(
    val channel: UpdateChannel,
    val versionName: String,
    val versionCode: Long,
    val releaseDate: String,
    val releaseNotes: String,
    val knownIssues: String,
    val sizeBytes: Long,
    val minimumSupportedVersion: Long,
    val isUpgradeSupported: Boolean,
    val isDowngradeBlocked: Boolean,
    val statusMessage: String,
)

sealed interface UpdateStatus {
    data object Idle : UpdateStatus
    data object NotConfigured : UpdateStatus
    data object Checking : UpdateStatus
    data class UpToDate(val message: String, val checkedAtMs: Long) : UpdateStatus
    data class UpdateAvailable(val info: AvailableUpdateInfo) : UpdateStatus
    data class DowngradeBlocked(val info: AvailableUpdateInfo) : UpdateStatus
    data class UnsupportedUpgrade(val info: AvailableUpdateInfo) : UpdateStatus
    data class Downloading(
        val info: AvailableUpdateInfo,
        val bytesDownloaded: Long,
        val totalBytes: Long,
        val speedBytesPerSec: Long,
    ) : UpdateStatus
    data class Verifying(val info: AvailableUpdateInfo) : UpdateStatus
    data class ReadyToInstall(val info: AvailableUpdateInfo, val verifiedApkPath: String) : UpdateStatus
    data class Installing(val info: AvailableUpdateInfo) : UpdateStatus
    data class PermissionRequired(val info: AvailableUpdateInfo, val verifiedApkPath: String) : UpdateStatus
    data class InstallCancelled(val info: AvailableUpdateInfo, val verifiedApkPath: String) : UpdateStatus
    data class Error(val message: String, val canRetry: Boolean = true, val cooldownSeconds: Long? = null) : UpdateStatus
}

data class UpdateUiState(
    val isFeatureAvailable: Boolean = false,
    val installedVersionName: String = "",
    val installedVersionCode: Long = 0L,
    val isInstalledBeta: Boolean = false,
    val isConfigured: Boolean = false,
    val selectedChannel: UpdateChannel = UpdateChannel.STABLE,
    val betaOptInEnabled: Boolean = false,
    val autoCheckEnabled: Boolean = false,
    val status: UpdateStatus = UpdateStatus.Idle,
    val browserReleaseUrl: String? = null,
)

/**
 * Flavor-safe contract consumed by Settings UI.
 * - `direct` flavor binds the full GitHub Releases implementation from `:feature:updater`.
 * - `play` flavor binds a no-op implementation with zero network/install permissions.
 */
interface UpdateChecker {
    val isSupported: Boolean
    val state: StateFlow<UpdateUiState>

    fun checkForUpdates(manual: Boolean = true)
    fun setBetaChannelEnabled(enabled: Boolean)
    fun setAutoCheckEnabled(enabled: Boolean)
    fun startDownload()
    fun cancelDownload()
    fun retryDownload()
    fun requestInstall()
    fun cleanupStaleDownloads()
}
