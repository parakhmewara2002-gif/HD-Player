package com.hdplayer.feature.updater

import android.content.Context
import android.os.Build
import com.hdplayer.core.common.update.AvailableUpdateInfo
import com.hdplayer.core.common.update.UpdateChannel
import com.hdplayer.core.common.update.UpdateChecker
import com.hdplayer.core.common.update.UpdateStatus
import com.hdplayer.core.common.update.UpdateUiState
import com.hdplayer.core.preferences.PreferencesRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitHubUpdateChecker @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: PreferencesRepository,
    private val config: UpdateConfig,
) : UpdateChecker {
    override val isSupported: Boolean = true

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val verifier = MetadataVerifier(config)
    private val client = UpdateMetadataClient(config, verifier)
    private val updatesDir = File(context.cacheDir, "updates")
    private val downloader = ApkDownloader(updatesDir, client)
    private val apkVerifier = ApkVerifier(context)
    private val installer = ApkInstaller(context)

    private var checkJob: Job? = null
    private var downloadJob: Job? = null
    private val cancelRequested = AtomicBoolean(false)
    private var latestMetadata: UpdateMetadata? = null
    private var latestAsset: UpdateAsset? = null
    private var latestInfo: AvailableUpdateInfo? = null

    private val _state = MutableStateFlow(
        UpdateUiState(
            isFeatureAvailable = true,
            installedVersionName = config.installedVersionName,
            installedVersionCode = config.installedVersionCode,
            isInstalledBeta = config.installedVersionName.contains("-beta.", ignoreCase = true),
            isConfigured = config.isConfigured,
            status = if (config.isConfigured) UpdateStatus.Idle else UpdateStatus.NotConfigured,
            browserReleaseUrl = config.releasesPageUrl,
        )
    )
    override val state: StateFlow<UpdateUiState> = _state.asStateFlow()

    init {
        scope.launch {
            preferences.preferences.collect { prefs ->
                val ch = if (prefs.updateIncludePrerelease) UpdateChannel.BETA else UpdateChannel.STABLE
                _state.update {
                    it.copy(
                        betaOptInEnabled = prefs.updateIncludePrerelease,
                        selectedChannel = ch,
                        autoCheckEnabled = prefs.updateAutoCheckEnabled,
                    )
                }
            }
        }
        scope.launch {
            InstallEventBus.events.collect { event ->
                val info = latestInfo ?: return@collect
                when (event) {
                    InstallEvent.Success -> _state.update {
                        it.copy(status = UpdateStatus.UpToDate("Update installed.", System.currentTimeMillis()))
                    }
                    InstallEvent.Cancelled -> _state.update {
                        it.copy(status = UpdateStatus.InstallCancelled(info, downloader.finalFile.absolutePath))
                    }
                    is InstallEvent.Failed -> _state.update {
                        it.copy(status = UpdateStatus.Error(event.message, canRetry = true))
                    }
                }
            }
        }
    }

    override fun checkForUpdates(manual: Boolean) {
        if (!config.isConfigured) {
            _state.update { it.copy(status = UpdateStatus.NotConfigured) }
            return
        }
        checkJob?.cancel()
        checkJob = scope.launch {
            _state.update { it.copy(status = UpdateStatus.Checking) }
            val prefs = preferences.preferences.first()
            val channel = if (prefs.updateIncludePrerelease) UpdateChannel.BETA else UpdateChannel.STABLE
            val metaUrl = if (channel == UpdateChannel.BETA) config.betaMetadataUrl else config.stableMetadataUrl
            val sigUrl = if (channel == UpdateChannel.BETA) config.betaMetadataSigUrl else config.stableMetadataSigUrl

            try {
                val metaResp = client.fetchBytes(
                    url = metaUrl,
                    manualCheck = manual,
                    ifNoneMatchEtag = if (manual) null else prefs.updateLastEtag.ifBlank { null },
                )
                if (metaResp.statusCode == 304) {
                    _state.update {
                        it.copy(status = UpdateStatus.UpToDate("You're up to date.", System.currentTimeMillis()))
                    }
                    return@launch
                }
                val rawJson = metaResp.body ?: error("Missing update metadata bytes")
                val sigResp = client.fetchBytes(url = sigUrl, manualCheck = true, maxBytes = 4096)
                val sigB64 = String(sigResp.body ?: error("Missing metadata signature"), Charsets.UTF_8)

                val metadata = verifier.verifyAndParse(rawJson, sigB64, channel).getOrThrow()
                val asset = config.selectAssetForAbis(metadata, Build.SUPPORTED_ABIS.toList())
                latestMetadata = metadata
                latestAsset = asset

                val now = System.currentTimeMillis()
                preferences.setUpdateMetadataState(metaResp.etag.orEmpty(), now)

                val decision = VersionCompatibility.evaluate(
                    installedVersionName = config.installedVersionName,
                    installedVersionCode = config.installedVersionCode,
                    targetChannel = channel,
                    metadata = metadata,
                )

                val info = AvailableUpdateInfo(
                    channel = channel,
                    versionName = metadata.versionName,
                    versionCode = metadata.versionCode,
                    releaseDate = metadata.releaseDate,
                    releaseNotes = metadata.releaseNotes,
                    knownIssues = metadata.knownIssues,
                    sizeBytes = asset.apkSizeBytes,
                    minimumSupportedVersion = metadata.minimumSupportedVersion,
                    isUpgradeSupported = decision is CompatibilityDecision.OfferUpgrade,
                    isDowngradeBlocked = decision is CompatibilityDecision.DowngradeBlocked,
                    statusMessage = when (decision) {
                        CompatibilityDecision.UpToDate -> "You're up to date (${config.installedVersionName})."
                        CompatibilityDecision.OfferUpgrade -> if (channel == UpdateChannel.BETA) "Beta update available." else "Stable update available."
                        is CompatibilityDecision.DowngradeBlocked -> decision.reason
                        is CompatibilityDecision.UnsupportedUpgrade -> decision.reason
                    },
                )
                latestInfo = info

                val nextStatus = when (decision) {
                    CompatibilityDecision.UpToDate -> UpdateStatus.UpToDate(info.statusMessage, now)
                    CompatibilityDecision.OfferUpgrade -> UpdateStatus.UpdateAvailable(info)
                    is CompatibilityDecision.DowngradeBlocked -> UpdateStatus.DowngradeBlocked(info)
                    is CompatibilityDecision.UnsupportedUpgrade -> UpdateStatus.UnsupportedUpgrade(info)
                }
                _state.update { it.copy(status = nextStatus) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: RateLimitedException) {
                _state.update {
                    it.copy(
                        status = UpdateStatus.Error(
                            message = e.message ?: "Rate limit reached.",
                            canRetry = false,
                            cooldownSeconds = e.cooldownSeconds,
                        )
                    )
                }
            } catch (t: Throwable) {
                _state.update {
                    it.copy(
                        status = UpdateStatus.Error(
                            message = t.message ?: "Unable to check for updates (offline or invalid response).",
                            canRetry = true,
                        )
                    )
                }
            }
        }
    }

    override fun setBetaChannelEnabled(enabled: Boolean) {
        checkJob?.cancel()
        scope.launch {
            preferences.setUpdateIncludePrerelease(enabled)
            if (config.isConfigured) {
                checkForUpdates(manual = true)
            }
        }
    }

    override fun setAutoCheckEnabled(enabled: Boolean) {
        scope.launch { preferences.setUpdateAutoCheckEnabled(enabled) }
    }

    override fun startDownload() {
        val info = latestInfo ?: return
        val asset = latestAsset ?: return
        val metadata = latestMetadata ?: return
        if (!info.isUpgradeSupported) return

        cancelRequested.set(false)
        downloadJob?.cancel()
        downloadJob = scope.launch {
            try {
                val apkFile = downloader.download(
                    asset = asset,
                    onProgress = { prog ->
                        _state.update {
                            it.copy(
                                status = UpdateStatus.Downloading(
                                    info = info,
                                    bytesDownloaded = prog.bytesDownloaded,
                                    totalBytes = prog.totalBytes,
                                    speedBytesPerSec = prog.speedBytesPerSec,
                                )
                            )
                        }
                    },
                    isCancelled = { cancelRequested.get() },
                )
                _state.update { it.copy(status = UpdateStatus.Verifying(info)) }
                when (val result = kotlinx.coroutines.withContext(Dispatchers.IO) { apkVerifier.verify(
                    apkFile = apkFile,
                    expectedPackageId = config.applicationId,
                    expectedSha256 = asset.apkSha256,
                    expectedSizeBytes = asset.apkSizeBytes,
                    currentVersionCode = config.installedVersionCode,
                ) }) {
                    ApkVerificationResult.Valid -> {
                        if (!config.inAppInstallEnabled) {
                            _state.update {
                                it.copy(status = UpdateStatus.PermissionRequired(info, apkFile.absolutePath))
                            }
                        } else {
                            _state.update {
                                it.copy(status = UpdateStatus.ReadyToInstall(info, apkFile.absolutePath))
                            }
                        }
                    }
                    is ApkVerificationResult.Rejected -> {
                        _state.update {
                            it.copy(status = UpdateStatus.Error("Verification failed: ${result.reason}", canRetry = true))
                        }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (t: Throwable) {
                val msg = if (cancelRequested.get()) "Download cancelled." else (t.message ?: "Download failed.")
                _state.update { it.copy(status = UpdateStatus.Error(msg, canRetry = metadata.versionCode > config.installedVersionCode)) }
            }
        }
    }

    override fun cancelDownload() {
        cancelRequested.set(true)
        downloadJob?.cancel()
        downloader.clearAll()
        val info = latestInfo
        _state.update {
            it.copy(status = if (info != null && info.isUpgradeSupported) UpdateStatus.UpdateAvailable(info) else UpdateStatus.Idle)
        }
    }

    override fun retryDownload() = startDownload()

    private var installJob: kotlinx.coroutines.Job? = null

    override fun requestInstall() {
        val info = latestInfo ?: return
        val asset = latestAsset ?: return
        val apkFile = downloader.finalFile
        // Immediate visible feedback; the heavy work (hash re-check + copying ~30 MB) runs off the main thread.
        _state.update { it.copy(status = UpdateStatus.Installing(info)) }
        installJob?.cancel()
        installJob = scope.launch(Dispatchers.IO) {
            if (!apkFile.exists()) {
                _state.update { it.copy(status = UpdateStatus.Error("Verified APK missing. Download again.", canRetry = true)) }
                return@launch
            }
            // Re-verify APK right before PackageInstaller commit to close cacheDir TOCTOU window.
            val recheck = apkVerifier.verify(
                apkFile = apkFile,
                expectedPackageId = config.applicationId,
                expectedSha256 = asset.apkSha256,
                expectedSizeBytes = asset.apkSizeBytes,
                currentVersionCode = config.installedVersionCode,
            )
            if (recheck is ApkVerificationResult.Rejected) {
                _state.update { it.copy(status = UpdateStatus.Error("Re-verification failed: ${recheck.reason}", canRetry = true)) }
                return@launch
            }
            if (!config.inAppInstallEnabled || !installer.canRequestPackageInstalls()) {
                _state.update { it.copy(status = UpdateStatus.PermissionRequired(info, apkFile.absolutePath)) }
                return@launch
            }
            val started = installer.startUserConfirmedInstall(apkFile)
            started.onFailure { err ->
                _state.update {
                    it.copy(status = UpdateStatus.Error(err.message ?: "Unable to launch package installer."))
                }
            }
            if (started.isSuccess) {
                // Watchdog: if the OS never reports back, return to a retry-able state instead of spinning forever.
                kotlinx.coroutines.delay(90_000L)
                _state.update { cur ->
                    if (cur.status is UpdateStatus.Installing) {
                        cur.copy(status = UpdateStatus.ReadyToInstall(info, apkFile.absolutePath))
                    } else cur
                }
            }
        }
    }

    override fun cleanupStaleDownloads() {
        scope.launch(Dispatchers.IO) {
            downloader.cleanupStale()
        }
    }
}
