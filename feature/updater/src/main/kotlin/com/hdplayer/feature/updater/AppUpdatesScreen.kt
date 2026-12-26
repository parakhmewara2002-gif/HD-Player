package com.hdplayer.feature.updater

import com.hdplayer.core.ui.components.HdAlertDialog
import com.hdplayer.core.ui.components.rubberBand
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import com.hdplayer.core.ui.components.HdNavBar
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hdplayer.core.common.Formatters
import com.hdplayer.core.common.update.UpdateChannel
import com.hdplayer.core.common.update.UpdateChecker
import com.hdplayer.core.common.update.UpdateStatus
import com.hdplayer.core.ui.components.MediaBadgePill
import com.hdplayer.core.ui.components.SectionHeader
import com.hdplayer.core.ui.components.HdSwitch
import com.hdplayer.core.ui.theme.HdSpacing
import com.hdplayer.core.ui.theme.HdTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdatesScreen(
    updateChecker: UpdateChecker,
    onBack: () -> Unit,
) {
    val state by updateChecker.state.collectAsState()
    val context = LocalContext.current
    var showBetaConfirm by remember { mutableStateOf(false) }

    if (showBetaConfirm) {
        HdAlertDialog(
            onDismissRequest = { showBetaConfirm = false },
            title = { Text("Enable Beta updates?") },
            text = {
                Text(
                    "Beta releases deliver upcoming features early, but may contain bugs. " +
                        "Every update remains Ed25519-verified and asks your confirmation before installing. " +
                        "Switching back to Stable cannot automatically downgrade if Beta has a higher version code."
                )
            },
            confirmButton = {
                Button(onClick = { showBetaConfirm = false; updateChecker.setBetaChannelEnabled(true) }) {
                    Text("Enable Beta")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBetaConfirm = false }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("App Updates") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { updateChecker.checkForUpdates(manual = true) }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Check for updates")
                    }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding).rubberBand()
                .verticalScroll(rememberScrollState())
                .padding(HdSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HdSpacing.md),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(HdSpacing.md), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        val isBeta = state.isInstalledBeta || state.selectedChannel == UpdateChannel.BETA
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("v${state.installedVersionName}", style = MaterialTheme.typography.titleMedium)
                            MediaBadgePill(
                                text = if (isBeta) "BETA" else "STABLE",
                                containerColor = if (isBeta) HdTheme.colors.badgeBetaBg else HdTheme.colors.badgeSuccessBg,
                                contentColor = if (isBeta) HdTheme.colors.badgeBetaFg else HdTheme.colors.badgeSuccessFg,
                            )
                        }
                        Text(
                            "Code ${state.installedVersionCode} · ${if (state.selectedChannel == UpdateChannel.BETA) "Beta channel" else "Stable channel"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            SectionHeader("Channels")
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(horizontal = HdSpacing.md, vertical = 2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Beta updates", style = MaterialTheme.typography.bodyLarge)
                            Text("Opt-in pre-releases from GitHub", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HdSwitch(
                            checked = state.betaOptInEnabled,
                            onCheckedChange = { enable -> if (enable) showBetaConfirm = true else updateChecker.setBetaChannelEnabled(false) },
                        )
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-check weekly", style = MaterialTheme.typography.bodyLarge)
                            Text("Never downloads or installs silently", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HdSwitch(
                            checked = state.autoCheckEnabled,
                            onCheckedChange = { updateChecker.setAutoCheckEnabled(it) },
                        )
                    }
                }
            }

            when (val status = state.status) {
                UpdateStatus.Idle -> {
                    Button(
                        onClick = { updateChecker.checkForUpdates(manual = true) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Check for updates")
                    }
                }
                UpdateStatus.NotConfigured -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Text("Repository not configured", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                "Live updates require the owner's GitHub repository and Ed25519 public key at build time. Local offline playback works completely without updates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                UpdateStatus.Checking -> {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Checking GitHub Releases…", style = MaterialTheme.typography.titleSmall)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)))
                        }
                    }
                }
                is UpdateStatus.UpToDate -> {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = HdTheme.colors.badgeSuccessFg, modifier = Modifier.size(18.dp))
                                Text(status.message, style = MaterialTheme.typography.titleSmall)
                            }
                            OutlinedButton(onClick = { updateChecker.checkForUpdates(manual = true) }, shape = RoundedCornerShape(12.dp)) {
                                Text("Check again")
                            }
                        }
                    }
                }
                is UpdateStatus.UpdateAvailable -> {
                    val info = status.info
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("${info.versionName} (code ${info.versionCode})", style = MaterialTheme.typography.titleMedium)
                                if (info.channel == UpdateChannel.BETA) {
                                    MediaBadgePill("BETA", containerColor = HdTheme.colors.badgeBetaBg, contentColor = HdTheme.colors.badgeBetaFg)
                                }
                            }
                            Text(
                                "${info.releaseDate} · ${Formatters.formatSize(info.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(info.releaseNotes, style = MaterialTheme.typography.bodyMedium)
                            if (info.knownIssues.isNotBlank()) {
                                Surface(color = HdTheme.colors.badgeBetaBg, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = HdTheme.colors.badgeBetaFg, modifier = Modifier.size(16.dp))
                                        Text(info.knownIssues, style = MaterialTheme.typography.bodySmall, color = HdTheme.colors.badgeBetaFg)
                                    }
                                }
                            }
                            Button(onClick = { updateChecker.startDownload() }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Download verified APK")
                            }
                        }
                    }
                }
                is UpdateStatus.DowngradeBlocked, is UpdateStatus.UnsupportedUpgrade -> {
                    val msg = if (status is UpdateStatus.DowngradeBlocked) status.info.statusMessage else (status as UpdateStatus.UnsupportedUpgrade).info.statusMessage
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(msg, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                            state.browserReleaseUrl?.let { url ->
                                OutlinedButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }) {
                                    Text("Open GitHub Releases")
                                }
                            }
                        }
                    }
                }
                is UpdateStatus.Downloading -> {
                    val pct = if (status.totalBytes > 0) status.bytesDownloaded.toFloat() / status.totalBytes else 0f
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Downloading ${status.info.versionName}", style = MaterialTheme.typography.titleSmall)
                                Text("${(pct * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            }
                            LinearProgressIndicator(progress = { pct.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)))
                            Text(
                                "${Formatters.formatSize(status.bytesDownloaded)} / ${Formatters.formatSize(status.totalBytes)} · ${Formatters.formatSpeed(status.speedBytesPerSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(onClick = { updateChecker.cancelDownload() }, shape = RoundedCornerShape(12.dp)) { Text("Cancel") }
                        }
                    }
                }
                is UpdateStatus.Verifying -> {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Verifying integrity & signature…", style = MaterialTheme.typography.titleSmall)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)))
                        }
                    }
                }
                is UpdateStatus.Installing -> {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Preparing install… ${status.info.versionName}", style = MaterialTheme.typography.titleSmall)
                            Text("Android will ask you to confirm. Tap Install in the system dialog.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)))
                        }
                    }
                }
                is UpdateStatus.ReadyToInstall -> {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = HdTheme.colors.badgeSuccessFg)
                                Text("Verified: ${status.info.versionName}", style = MaterialTheme.typography.titleSmall)
                            }
                            Text("Android will ask you to confirm installation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(onClick = { updateChecker.requestInstall() }, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                                Text("Install update")
                            }
                        }
                    }
                }
                is UpdateStatus.PermissionRequired -> {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Install permission needed", style = MaterialTheme.typography.titleSmall)
                            Text("Allow 'Install unknown apps' for HD Player to proceed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { runCatching { context.startActivity(ApkInstaller(context).buildUnknownAppsSettingsIntent()) } }) { Text("Settings") }
                                OutlinedButton(onClick = { updateChecker.requestInstall() }) { Text("Retry") }
                            }
                            state.browserReleaseUrl?.let { url ->
                                TextButton(onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } }) { Text("Open in browser") }
                            }
                        }
                    }
                }
                is UpdateStatus.InstallCancelled -> {
                    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Installation cancelled. Verified APK is still saved.")
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { updateChecker.requestInstall() }) { Text("Install") }
                                OutlinedButton(onClick = { updateChecker.cancelDownload() }) { Text("Delete") }
                            }
                        }
                    }
                }
                is UpdateStatus.Error -> {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(status.message, color = MaterialTheme.colorScheme.onErrorContainer)
                            if (status.canRetry) {
                                OutlinedButton(onClick = { updateChecker.checkForUpdates(manual = true) }) { Text("Retry") }
                            }
                        }
                    }
                }
            }

            Text(
                "Ed25519 signed metadata · SHA-256 · Signing cert check · Zero embedded tokens",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
