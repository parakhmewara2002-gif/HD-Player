package com.hdplayer.app.ui

import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.Canvas
import com.hdplayer.core.ui.components.IosIconTile
import com.hdplayer.core.ui.components.HdDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.hdplayer.core.ui.components.HdAlertDialog
import com.hdplayer.core.ui.components.rubberBand
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import com.hdplayer.core.ui.components.HdNavBar
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.LargeTopAppBar
import android.app.LocaleManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import coil.compose.AsyncImage
import com.hdplayer.app.BuildConfig
import com.hdplayer.app.R
import com.hdplayer.core.common.Formatters
import com.hdplayer.core.database.EqPresetEntity
import com.hdplayer.core.database.TrashFallbackEntryEntity
import com.hdplayer.core.database.VaultEntryEntity
import com.hdplayer.core.mediaindex.VideoItem
import com.hdplayer.core.player.AspectRatioMode
import com.hdplayer.core.player.EqualizerSnapshot
import com.hdplayer.core.player.PlayerQuickButton
import com.hdplayer.core.preferences.PlayerPreferences
import com.hdplayer.core.security.BiometricAuthHelper
import com.hdplayer.core.security.VaultPinStore
import com.hdplayer.core.ui.components.CompactTag
import com.hdplayer.core.ui.components.EmptyStateView
import com.hdplayer.core.ui.components.HdBottomSheet
import com.hdplayer.core.ui.components.MediaBadgePill
import com.hdplayer.core.ui.components.SectionHeader
import com.hdplayer.core.ui.components.pressScale
import com.hdplayer.core.ui.theme.AdaptiveGraphicsEngine
import com.hdplayer.core.ui.theme.AppearanceMode
import com.hdplayer.core.ui.theme.GraphicsSetting
import com.hdplayer.core.ui.theme.HdSpacing
import com.hdplayer.core.ui.theme.HdTheme
import com.hdplayer.core.ui.components.HdSegmentedControl
import com.hdplayer.core.ui.components.HdSwitch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    snapshot: EqualizerSnapshot,
    presets: List<EqPresetEntity>,
    activePresetId: Long,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPresetEntity) -> Unit,
    onCreatePreset: (String) -> Unit = {},
    onRenamePreset: (Long, String) -> Unit = { _, _ -> },
    onDeletePreset: (Long) -> Unit = {},
    onBandChanged: (Short, Short) -> Unit,
    onBassChanged: (Int) -> Unit,
    onLoudnessChanged: (Int) -> Unit,
    onVirtualizerChanged: (Int) -> Unit = {},
    onReverbChanged: (Int) -> Unit = {},
) {
    LaunchedEffect(Unit) { onRefresh() }
    var showCreatePreset by remember { mutableStateOf(false) }
    var presetNameDraft by remember { mutableStateOf("") }
    var renamingPreset by remember { mutableStateOf<EqPresetEntity?>(null) }
    val activeCustomPreset = presets.firstOrNull { it.id == activePresetId && !it.isBuiltIn }
    val reverbLabels = listOf("None", "Small Room", "Med Room", "Large Room", "Med Hall", "Large Hall", "Plate")

    if (showCreatePreset) {
        HdAlertDialog(
            onDismissRequest = { showCreatePreset = false },
            title = { Text("Save custom EQ preset") },
            text = { OutlinedTextField(value = presetNameDraft, onValueChange = { presetNameDraft = it }, label = { Text("Preset name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = { onCreatePreset(presetNameDraft); presetNameDraft = ""; showCreatePreset = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreatePreset = false }) { Text("Cancel") } },
        )
    }
    renamingPreset?.let { p ->
        HdAlertDialog(
            onDismissRequest = { renamingPreset = null },
            title = { Text("Rename preset") },
            text = { OutlinedTextField(value = presetNameDraft, onValueChange = { presetNameDraft = it }, singleLine = true) },
            confirmButton = {
                Button(onClick = { onRenamePreset(p.id, presetNameDraft); renamingPreset = null }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renamingPreset = null }) { Text("Cancel") } },
        )
    }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("HD Player Equalizer") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
                actions = {
                    IconButton(onClick = { presetNameDraft = ""; showCreatePreset = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Save custom preset")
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
                Row(
                    modifier = Modifier.padding(HdSpacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Audio effects", style = MaterialTheme.typography.titleMedium)
                        Text(snapshot.statusNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HdSwitch(checked = snapshot.enabled, onCheckedChange = onToggleEnabled)
                }
            }

            if (presets.isNotEmpty()) {
                SectionHeader("Presets")
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = activePresetId == preset.id,
                            onClick = { onSelectPreset(preset) },
                            enabled = snapshot.enabled,
                            border = null,
                            shape = RoundedCornerShape(999.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text(preset.name) },
                        )
                    }
                }
                if (activeCustomPreset != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { presetNameDraft = activeCustomPreset.name; renamingPreset = activeCustomPreset }) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Rename")
                        }
                        OutlinedButton(onClick = { onDeletePreset(activeCustomPreset.id) }) {
                            Icon(Icons.Rounded.Delete, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete")
                        }
                    }
                }
            }

            SectionHeader("Reverb")
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                reverbLabels.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = snapshot.reverbPreset.toInt() == idx,
                        onClick = { onReverbChanged(idx) },
                        enabled = snapshot.enabled,
                        border = null,
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                    )
                }
            }

            SectionHeader("Frequency bands")
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = HdSpacing.md, horizontal = 4.dp)) {
                    snapshot.bands.forEach { band ->
                        val freqLabel = if (band.centerFreqHz >= 1000) "${band.centerFreqHz / 1000}k" else "${band.centerFreqHz}"
                        val db = band.levelMb / 100f
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "${if (db > 0f) "+" else ""}${"%.1f".format(db)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                            Box(modifier = Modifier.fillMaxWidth().height(180.dp), contentAlignment = Alignment.Center) {
                                Slider(
                                    value = band.levelMb.toFloat(),
                                    onValueChange = { onBandChanged(band.index, it.toInt().toShort()) },
                                    valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                                    enabled = snapshot.enabled && snapshot.supported,
                                    modifier = Modifier.verticalSlider().width(172.dp).height(36.dp),
                                )
                            }
                            Text(freqLabel, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        }
                    }
                }
            }

            SectionHeader("Enhancement")
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Bass boost", style = MaterialTheme.typography.titleSmall)
                        Text("${snapshot.bassBoostStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = snapshot.bassBoostStrength.toFloat(),
                        onValueChange = { onBassChanged(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = snapshot.enabled,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Virtualizer", style = MaterialTheme.typography.titleSmall)
                        Text("${snapshot.virtualizerStrength / 10}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = snapshot.virtualizerStrength.toFloat(),
                        onValueChange = { onVirtualizerChanged(it.toInt()) },
                        valueRange = 0f..1000f,
                        enabled = snapshot.enabled,
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Loudness enhancer", style = MaterialTheme.typography.titleSmall)
                        Text("+${snapshot.loudnessGainMb} mB", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(
                        value = snapshot.loudnessGainMb.toFloat(),
                        onValueChange = { onLoudnessChanged(it.toInt()) },
                        valueRange = 0f..1500f,
                        enabled = snapshot.enabled,
                    )
                }
            }
        }
    }
}

/** Turns a horizontal Slider vertical: rotates it and swaps the measured width and height. */
private fun Modifier.verticalSlider(): Modifier = this
    .graphicsLayer {
        rotationZ = 270f
        transformOrigin = TransformOrigin(0f, 0f)
    }
    .layout { measurable, constraints ->
        val placeable = measurable.measure(
            Constraints(
                minWidth = constraints.minHeight,
                maxWidth = constraints.maxHeight,
                minHeight = constraints.minWidth,
                maxHeight = constraints.maxWidth,
            ),
        )
        layout(placeable.height, placeable.width) { placeable.place(-placeable.width, 0) }
    }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrivateVaultScreen(
    unlocked: Boolean,
    pinStore: VaultPinStore,
    entries: List<VaultEntryEntity>,
    onUnlocked: () -> Unit,
    onLock: () -> Unit,
    onPlayVaultEntry: (VaultEntryEntity) -> Unit,
    onRestoreVaultEntry: (VaultEntryEntity) -> Unit,
    onDeleteVaultEntry: (VaultEntryEntity) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity

    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }

    var pinInput by remember { mutableStateOf("") }
    var authError by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<VaultEntryEntity?>(null) }
    var sheetEntry by remember { mutableStateOf<VaultEntryEntity?>(null) }
    var infoEntry by remember { mutableStateOf<VaultEntryEntity?>(null) }
    var showChangePin by remember { mutableStateOf(false) }

    // XPlayer bottom_sheet_private_video.xml
    sheetEntry?.let { entry ->
        HdBottomSheet(onDismissRequest = { sheetEntry = null }) {
            Column(modifier = Modifier.padding(horizontal = HdSpacing.md, vertical = 4.dp)) {
                Text(entry.originalDisplayName, style = MaterialTheme.typography.titleMedium, maxLines = 2, modifier = Modifier.padding(bottom = 8.dp))
                HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider)
                SettingsNavRow("Play encrypted", "Decrypts strictly in memory", Icons.Rounded.PlayArrow) { sheetEntry = null; onPlayVaultEntry(entry) }
                SettingsNavRow("Unlock & restore", "Decrypt back to Movies/HD Player", Icons.Rounded.Restore) { sheetEntry = null; onRestoreVaultEntry(entry) }
                SettingsNavRow("Properties", "${Formatters.formatSize(entry.sizeBytes)} · AES-256-GCM", Icons.Rounded.Info) { sheetEntry = null; infoEntry = entry }
                SettingsNavRow("Delete permanently", "Removes encrypted Vault copy", Icons.Rounded.Delete, isDestructive = true) { sheetEntry = null; pendingDelete = entry }
                Spacer(Modifier.height(HdSpacing.md))
            }
        }
    }
    infoEntry?.let { entry ->
        HdAlertDialog(
            onDismissRequest = { infoEntry = null },
            title = { Text("Vault file details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${entry.originalDisplayName}", style = MaterialTheme.typography.bodySmall)
                    Text("Size: ${Formatters.formatSize(entry.sizeBytes)}", style = MaterialTheme.typography.bodySmall)
                    Text("Cipher: AES-256-GCM (Keystore)", style = MaterialTheme.typography.bodySmall)
                    Text("MIME: ${entry.originalMimeType}", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { infoEntry = null }) { Text("Done") } },
        )
    }
    var newPinInput by remember { mutableStateOf("") }
    var newPinError by remember { mutableStateOf<String?>(null) }
    val hasPin = remember { mutableStateOf(pinStore.hasPin()) }

    if (showChangePin) {
        HdAlertDialog(
            onDismissRequest = { newPinInput = ""; newPinError = null; showChangePin = false },
            title = { Text("Change Vault PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { newPinInput = it; newPinError = null },
                        label = { Text("New PIN (min 4 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                    )
                    newPinError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newPinInput.length >= 4) {
                        pinStore.savePin(newPinInput)
                        newPinInput = ""
                        newPinError = null
                        showChangePin = false
                    } else {
                        newPinError = "PIN must be at least 4 characters."
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { newPinInput = ""; newPinError = null; showChangePin = false }) { Text("Cancel") } },
        )
    }

    pendingDelete?.let { entry ->
        HdAlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete from Vault?") },
            text = { Text("Permanently remove the encrypted copy of '${entry.originalDisplayName}'? This cannot be undone.") },
            confirmButton = {
                Button(onClick = { onDeleteVaultEntry(entry); pendingDelete = null }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("Cancel") } },
        )
    }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Private Vault") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
                actions = {
                    if (unlocked) {
                        TextButton(onClick = { showChangePin = true }) { Text("PIN") }
                        TextButton(onClick = onLock) { Text("Lock") }
                    }
                },
            )
        }
    ) { padding ->
        if (!unlocked) {
            // The padlock opens before the vault contents replace this screen.
            var unlocking by remember { mutableStateOf(false) }
            var wrongCount by remember { mutableIntStateOf(0) }
            LaunchedEffect(unlocking) {
                if (unlocking) {
                    kotlinx.coroutines.delay(450L)
                    onUnlocked()
                }
            }
            fun submit() {
                if (unlocking) return
                val lockSec = pinStore.remainingLockoutSeconds()
                if (lockSec > 0L) {
                    authError = "Too many wrong attempts. Try again in ${lockSec}s."
                    wrongCount++
                } else if (pinInput.length < 4) {
                    authError = "PIN must be at least 4 characters."
                } else if (!hasPin.value) {
                    pinStore.savePin(pinInput)
                    hasPin.value = true
                    pinInput = ""
                    authError = null
                    unlocking = true
                } else if (pinStore.verifyPin(pinInput)) {
                    pinInput = ""
                    authError = null
                    unlocking = true
                } else {
                    pinInput = ""
                    wrongCount++
                    val newLock = pinStore.remainingLockoutSeconds()
                    authError = if (newLock > 0L) "Too many wrong attempts. Locked for ${newLock}s."
                    else "Incorrect Vault PIN."
                }
            }
            VaultPinPanel(
                modifier = Modifier.padding(padding),
                creating = !hasPin.value,
                pin = pinInput,
                error = authError,
                wrongCount = wrongCount,
                unlocking = unlocking,
                onPinChange = { pinInput = it; authError = null },
                onSubmit = { submit() },
                onBiometric = if (hasPin.value && activity != null) {
                    {
                        BiometricAuthHelper.launchPrompt(
                            activity = activity,
                            title = "Unlock Private Vault",
                            subtitle = "Authenticate with biometric",
                            onSuccess = { unlocking = true },
                            onFallbackToPin = { authError = "Enter your Vault PIN." },
                            onError = { authError = it },
                        )
                    }
                } else {
                    null
                },
            )
        } else if (entries.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Security,
                title = "Vault is empty",
                subtitle = "Use any video's menu → 'Move to Vault' to encrypt it here.",
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).rubberBand(),
                contentPadding = PaddingValues(horizontal = HdSpacing.sm, vertical = HdSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                items(entries, key = { it.id }, contentType = { "vault_item" }) { entry ->
                    Row(
                        modifier = Modifier.fillMaxWidth().animateItem().pressScale(0.97f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).clickable { onPlayVaultEntry(entry) }.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = HdTheme.colors.vaultAccent)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(entry.originalDisplayName, style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                MediaBadgePill("AES-256", containerColor = HdTheme.colors.badgeSuccessBg, contentColor = HdTheme.colors.badgeSuccessFg)
                                Text(Formatters.formatSize(entry.sizeBytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { sheetEntry = entry }) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

/** Locked vault: glowing padlock, PIN dots and a number pad. Older text PINs can use the keyboard. */
@Composable
private fun VaultPinPanel(
    creating: Boolean,
    pin: String,
    error: String?,
    wrongCount: Int,
    unlocking: Boolean,
    onPinChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBiometric: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var useKeyboard by remember { mutableStateOf(false) }
    val glow = Color(0xFF1E90FF)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val errorColor = MaterialTheme.colorScheme.error
    val haptic = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    LaunchedEffect(wrongCount) {
        if (wrongCount > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            listOf(-22f, 20f, -16f, 12f, -7f, 0f).forEach { shake.animateTo(it, tween(55)) }
        }
    }
    val open by animateFloatAsState(if (unlocking) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow), label = "lockOpen")
    val wrong = shake.isRunning
    Column(
        modifier = modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Canvas(
            Modifier.size(120.dp).graphicsLayer {
                translationX = shake.value.dp.toPx()
                scaleX = 1f + 0.08f * open
                scaleY = 1f + 0.08f * open
            },
        ) {
            val w = size.width
            drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.45f), Color.Transparent)), radius = w * 0.6f)
            val shackle = Path().apply {
                moveTo(w * 0.33f, w * 0.48f)
                lineTo(w * 0.33f, w * 0.30f)
                cubicTo(w * 0.33f, w * 0.06f, w * 0.67f, w * 0.06f, w * 0.67f, w * 0.30f)
                lineTo(w * 0.67f, w * 0.48f)
            }
            translate(top = -w * 0.11f * open) {
                drawPath(shackle, Color(0xFF7CC4FF), style = Stroke(width = w * 0.07f, cap = StrokeCap.Round))
            }
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF4FB0FF), Color(0xFF0A4FC4))),
                topLeft = Offset(w * 0.22f, w * 0.45f),
                size = Size(w * 0.56f, w * 0.43f),
                cornerRadius = CornerRadius(w * 0.1f),
            )
            drawCircle(Color.White, radius = w * 0.05f, center = Offset(w * 0.5f, w * 0.62f))
            drawLine(Color.White, Offset(w * 0.5f, w * 0.62f), Offset(w * 0.5f, w * 0.75f), strokeWidth = w * 0.04f, cap = StrokeCap.Round)
        }
        Text("Private Vault", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Locked · AES-256 encrypted", style = MaterialTheme.typography.bodyMedium, color = muted)
        Spacer(Modifier.height(12.dp))
        Text(if (creating) "Create a PIN (4 or more)" else "Enter PIN", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        if (useKeyboard) {
            OutlinedTextField(
                value = pin,
                onValueChange = onPinChange,
                label = { Text("PIN") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Row(
                modifier = Modifier.graphicsLayer { translationX = shake.value.dp.toPx() },
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                repeat(maxOf(4, pin.length)) { i ->
                    val filled = unlocking || i < pin.length
                    val scale by animateFloatAsState(
                        targetValue = if (filled) 1.25f else 1f,
                        animationSpec = spring(dampingRatio = 0.4f, stiffness = Spring.StiffnessMedium),
                        label = "dotScale",
                    )
                    val fill by animateColorAsState(if (filled) glow else Color.Transparent, tween(120), label = "dotFill")
                    val ring = if (wrong) errorColor else if (filled) glow else muted
                    Box(
                        Modifier.size(14.dp)
                            .graphicsLayer { scaleX = scale; scaleY = scale }
                            .clip(CircleShape)
                            .background(fill)
                            .border(1.5.dp, ring, CircleShape),
                    )
                }
            }
        }
        Box(Modifier.height(32.dp), contentAlignment = Alignment.Center) {
            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center) }
        }
        if (!useKeyboard) {
            val rows = listOf(
                listOf("1" to "", "2" to "ABC", "3" to "DEF"),
                listOf("4" to "GHI", "5" to "JKL", "6" to "MNO"),
                listOf("7" to "PQRS", "8" to "TUV", "9" to "WXYZ"),
            )
            fun type(digit: String) {
                if (!unlocking && pin.length < 12) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPinChange(pin + digit)
                }
            }
            Column(Modifier.widthIn(max = 340.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        row.forEach { (digit, letters) ->
                            VaultKey(Modifier.weight(1f), onClick = { type(digit) }) {
                                Text(digit, style = MaterialTheme.typography.headlineSmall)
                                if (letters.isNotEmpty()) Text(letters, style = MaterialTheme.typography.labelSmall, color = muted)
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VaultKey(Modifier.weight(1f), onClick = { onPinChange(pin.dropLast(1)) }) {
                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Delete digit")
                    }
                    VaultKey(Modifier.weight(1f), onClick = { type("0") }) {
                        Text("0", style = MaterialTheme.typography.headlineSmall)
                    }
                    if (onBiometric != null) {
                        VaultKey(Modifier.weight(1f), onClick = onBiometric) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = "Use biometric", tint = glow, modifier = Modifier.size(32.dp))
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onSubmit, enabled = pin.length >= 4, modifier = Modifier.fillMaxWidth().height(48.dp), shape = CircleShape) {
            Text(if (creating) "Save PIN & enter" else "Unlock")
        }
        TextButton(onClick = { useKeyboard = !useKeyboard; onPinChange("") }) {
            Text(if (useKeyboard) "Use number pad" else "Use keyboard")
        }
        if (useKeyboard && onBiometric != null) TextButton(onClick = onBiometric) { Text("Use biometric") }
    }
}

@Composable
private fun VaultKey(modifier: Modifier, onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    // Key lights up blue while held and fades back, like the iOS passcode pad.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val idle = MaterialTheme.colorScheme.surfaceContainerHigh
    val fill by animateColorAsState(
        if (pressed) Color(0xFF1E90FF).copy(alpha = 0.55f) else idle,
        tween(if (pressed) 40 else 320),
        label = "keyFill",
    )
    Column(
        modifier = modifier
            .height(60.dp)
            .pressScale(0.93f)
            .clip(RoundedCornerShape(16.dp))
            .background(fill)
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        content = content,
    )
}

@Composable
private fun TrashActions(
    name: String,
    detail: String,
    thumbnailUri: String?,
    onRestore: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = HdSpacing.md, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (thumbnailUri != null) {
                ContainerSizedThumbnail(thumbnailUri, null, Modifier.width(128.dp).height(76.dp).clip(RoundedCornerShape(12.dp)))
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 2)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Button(onClick = onRestore, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Restore")
        }
        OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Icon(Icons.Rounded.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Delete permanently", color = MaterialTheme.colorScheme.error)
        }
        TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Cancel") }
        Spacer(Modifier.height(HdSpacing.sm))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrashScreen(
    api30Items: List<VideoItem>,
    fallbackItems: List<TrashFallbackEntryEntity>,
    onRestoreApi30: (Uri) -> Unit,
    onDeleteApi30: (Uri) -> Unit,
    onRestoreFallback: (String) -> Unit,
    onDeleteFallback: (String) -> Unit,
    onEmptyAllTrash: () -> Unit,
    onBack: () -> Unit,
) {
    var confirmEmpty by remember { mutableStateOf(false) }
    var sheetApi30 by remember { mutableStateOf<VideoItem?>(null) }
    var sheetFallback by remember { mutableStateOf<TrashFallbackEntryEntity?>(null) }
    var deleteFallbackId by remember { mutableStateOf<String?>(null) }

    // Re-checked on resume, since the access is granted on a system settings page.
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var canManage by remember { mutableStateOf(false) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && Build.VERSION.SDK_INT >= 31) {
                canManage = android.provider.MediaStore.canManageMedia(context)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    deleteFallbackId?.let { id ->
        HdAlertDialog(
            onDismissRequest = { deleteFallbackId = null },
            title = { Text("Delete permanently?") },
            text = { Text("This video cannot be recovered.") },
            confirmButton = {
                TextButton(onClick = { deleteFallbackId = null; onDeleteFallback(id) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteFallbackId = null }) { Text("Cancel") } },
        )
    }

    sheetApi30?.let { item ->
        HdBottomSheet(onDismissRequest = { sheetApi30 = null }) {
            TrashActions(
                name = item.displayName,
                detail = Formatters.formatSize(item.sizeBytes),
                thumbnailUri = item.contentUri,
                onRestore = { sheetApi30 = null; onRestoreApi30(Uri.parse(item.contentUri)) },
                onDelete = { sheetApi30 = null; onDeleteApi30(Uri.parse(item.contentUri)) },
                onCancel = { sheetApi30 = null },
            )
        }
    }
    sheetFallback?.let { item ->
        HdBottomSheet(onDismissRequest = { sheetFallback = null }) {
            TrashActions(
                name = item.displayName,
                detail = "Staged copy · restores to Movies/HD Player",
                thumbnailUri = null,
                onRestore = { sheetFallback = null; onRestoreFallback(item.id) },
                onDelete = { sheetFallback = null; deleteFallbackId = item.id },
                onCancel = { sheetFallback = null },
            )
        }
    }

    if (confirmEmpty) {
        HdAlertDialog(
            onDismissRequest = { confirmEmpty = false },
            title = { Text("Empty Trash?") },
            text = { Text("All staged items in Trash will be permanently deleted. This cannot be undone.") },
            confirmButton = {
                Button(onClick = { confirmEmpty = false; onEmptyAllTrash() }) { Text("Empty") }
            },
            dismissButton = { TextButton(onClick = { confirmEmpty = false }) { Text("Cancel") } },
        )
    }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Trash") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
                actions = {
                    if (api30Items.isNotEmpty() || fallbackItems.isNotEmpty()) {
                        TextButton(onClick = { confirmEmpty = true }) {
                            Text("Empty", color = MaterialTheme.colorScheme.error)
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (Build.VERSION.SDK_INT >= 31 && !canManage) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.navigationBarsPadding().fillMaxWidth().padding(12.dp),
                ) {
                    Row(Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Delete without Android's popup: allow Manage media.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA, Uri.parse("package:${context.packageName}")),
                                )
                            }
                        }) { Text("Turn on") }
                    }
                }
            }
        }
    ) { padding ->
        if (api30Items.isEmpty() && fallbackItems.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Delete,
                title = "Trash is empty",
                subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    "Uses Android's native MediaStore Trash bin."
                } else {
                    "Uses app-private staging trash on Android 7.0–10."
                },
            )
            return@Scaffold
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).rubberBand(),
            contentPadding = PaddingValues(horizontal = HdSpacing.sm, vertical = HdSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    Text(
                        "Files moved to Trash are kept for up to 30 days before permanent removal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }
            items(api30Items, key = { it.contentUri }, contentType = { "trash_item" }) { item ->
                Row(
                    modifier = Modifier.fillMaxWidth().animateItem().pressScale(0.97f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).clickable { sheetApi30 = item }.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.width(104.dp).height(62.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        ContainerSizedThumbnail(item.contentUri, null, Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                        Text(Formatters.formatSize(item.sizeBytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { sheetApi30 = item }) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(fallbackItems, key = { it.id }) { item ->
                val daysLeft = ((item.expiresAtMs - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
                Row(
                    modifier = Modifier.fillMaxWidth().animateItem().pressScale(0.97f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).clickable { sheetFallback = item }.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.displayName, style = MaterialTheme.typography.titleSmall)
                        Text("Staged copy · $daysLeft days left", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { sheetFallback = item }) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: PlayerPreferences,
    updaterAvailable: Boolean,
    onThemeChanged: (String) -> Unit,
    onGraphicsChanged: (String) -> Unit,
    onPickCustomBg: (Uri) -> Unit,
    onCustomBgDimChanged: (Float) -> Unit,
    onCustomBgBlurChanged: (Float) -> Unit = {},
    onClearCustomBg: () -> Unit,
    onShowNomediaChanged: (Boolean) -> Unit,
    onMinDurationChanged: (Long) -> Unit = {},
    onUnhideFolder: (String) -> Unit,
    onOpenPlaybackSettings: () -> Unit,
    onOpenSubtitleSettings: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenAbout: () -> Unit,
    onBack: () -> Unit,
) {
    val bgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) onPickCustomBg(uri)
    }
    var showHiddenDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    val settingsCtx = LocalContext.current

    if (showLanguageDialog) {
        val locales = listOf(
            "System default" to "",
            "English" to "en",
            "हिन्दी (Hindi)" to "hi",
            "Español" to "es",
            "العربية" to "ar",
            "Français" to "fr",
            "Português" to "pt",
            "Русский" to "ru",
            "Bahasa Indonesia" to "id",
            "বাংলা" to "bn",
        )
        HdAlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("App language") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "Note: HD Player UI strings are currently English-only. Selecting a locale prepares Android 13+ per-app preference; translations are coming in a future update.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    locales.forEach { (label, tag) ->
                        TextButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val lm = settingsCtx.getSystemService(LocaleManager::class.java)
                                    lm?.applicationLocales = if (tag.isEmpty()) LocaleList.getEmptyLocaleList()
                                    else LocaleList.forLanguageTags(tag)
                                }
                                showLanguageDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(label, modifier = Modifier.weight(1f)) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguageDialog = false }) { Text("Close") } },
        )
    }

    if (showHiddenDialog) {
        val hiddenNames = LocalContext.current.getSharedPreferences(com.hdplayer.app.HIDDEN_FOLDER_NAMES, 0)
        HdAlertDialog(
            onDismissRequest = { showHiddenDialog = false },
            title = { Text("Hidden folders (${prefs.excludedFolders.size})") },
            text = {
                if (prefs.excludedFolders.isEmpty()) {
                    Text("No folders are currently hidden from scan list.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        prefs.excludedFolders.forEach { bucketId ->
                            val folderName = hiddenNames.getString(bucketId, null) ?: bucketId
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(folderName, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onUnhideFolder(bucketId) }) { Text("Restore") }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showHiddenDialog = false }) { Text("Done") } },
        )
    }

    var graphicsMenu by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .rubberBand()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = HdSpacing.md, vertical = HdSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(HdSpacing.md),
        ) {
            SettingsGroup {
                Row(
                    modifier = Modifier.fillMaxWidth().pressScale(0.98f).clickable(onClick = onOpenAbout).padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(painter = painterResource(R.drawable.ic_brand_hero), contentDescription = null, modifier = Modifier.size(58.dp))
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("HD Player", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Local Media Player", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                }
            }
            SectionHeader("Theme")
            SettingsGroup {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    AppearanceMode.entries.forEach { mode ->
                        ThemePreviewCard(
                            mode = mode,
                            selected = AppearanceMode.from(prefs.themeMode) == mode,
                            modifier = Modifier.weight(1f),
                            onClick = { onThemeChanged(mode.name) },
                        )
                    }
                }
            }
            val graphics = GraphicsSetting.from(prefs.graphicsMode)
            SettingsGroup {
                Box {
                    SettingsNavRow("Graphics quality", "", Icons.Rounded.DesktopWindows, tint = Color(0xFF5856D6), value = graphics.label) {
                        graphicsMenu = true
                    }
                    HdDropdownMenu(expanded = graphicsMenu, onDismissRequest = { graphicsMenu = false }) {
                        GraphicsSetting.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(if (option == graphics) "● ${option.label}" else option.label) },
                                onClick = { graphicsMenu = false; onGraphicsChanged(option.name) },
                            )
                        }
                    }
                }
            }
            Text(
                graphics.description + if (graphics == GraphicsSetting.AUTO) " Now: " + AdaptiveGraphicsEngine.autoQuality.name.lowercase() + "." else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 14.dp),
            )
            SettingsGroup {
                SettingsNavRow("Playback", "", Icons.Rounded.PlayArrow, tint = Color(0xFF007AFF), onClick = onOpenPlaybackSettings)
                SettingsDivider()
                SettingsNavRow("Subtitles", "", Icons.Rounded.ClosedCaption, tint = Color(0xFFAF52DE), onClick = onOpenSubtitleSettings)
                SettingsDivider()
                SettingsNavRow("AI Features", "", Icons.Rounded.AutoAwesome, tint = Color(0xFFFF2D55), onClick = onOpenAi)
                SettingsDivider()
                SettingsNavRow("Equalizer", "", Icons.Rounded.Equalizer, tint = Color(0xFF34C759), onClick = onOpenEqualizer)
                SettingsDivider()
                SettingsNavRow("Hidden folders", "", Icons.Rounded.Folder, tint = Color(0xFFFF9500), value = "${prefs.excludedFolders.size}") {
                    showHiddenDialog = true
                }
                SettingsDivider()
                SettingsNavRow("App language", "", Icons.Rounded.Language, tint = Color(0xFF007AFF)) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        showLanguageDialog = true
                    } else {
                        runCatching { settingsCtx.startActivity(Intent(Settings.ACTION_LOCALE_SETTINGS)) }
                    }
                }
                SettingsDivider()
                SettingsNavRow("About", "", Icons.Rounded.Info, tint = Color(0xFF8E8E93), value = "v${BuildConfig.VERSION_NAME}", onClick = onOpenAbout)
            }
            SectionHeader("Library & privacy")
            SettingsGroup {
                SettingsToggleRow(
                    "Deep scan .nomedia (SAF)",
                    "Include folders containing .nomedia inside user-added SAF trees",
                    prefs.showHiddenNomedia,
                    onChange = onShowNomediaChanged,
                )
                SettingsDivider()
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text("Hide short videos", style = MaterialTheme.typography.bodyLarge)
                    Text("Filter out short clips from library scan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Off" to 0L, "> 5s" to 5_000L, "> 15s" to 15_000L, "> 30s" to 30_000L, "> 60s" to 60_000L).forEach { (lbl, ms) ->
                            FilterChip(
                                selected = prefs.minVideoDurationMs == ms,
                                onClick = { onMinDurationChanged(ms) },
                                border = null,
                                shape = RoundedCornerShape(999.dp),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                label = { Text(lbl, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }
                }
                SettingsDivider()
                SettingsNavRow("Private Vault", "", Icons.Rounded.Lock, tint = Color(0xFF30B0C7), onClick = onOpenVault)
                SettingsDivider()
                SettingsNavRow("Trash", "", Icons.Rounded.Delete, tint = Color(0xFFFF3B30), onClick = onOpenTrash)
                if (updaterAvailable) {
                    SettingsDivider()
                    SettingsNavRow("App Updates", "", Icons.Rounded.SystemUpdate, tint = Color(0xFF34C759), onClick = onOpenUpdates)
                }
            }
            SectionHeader("Background image")
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val bgCtx = LocalContext.current
                    val bgFile = remember(prefs.customBgPath) {
                        val allowedDir = File(bgCtx.filesDir, "theme").canonicalFile
                        prefs.customBgPath.takeIf { it.isNotBlank() }?.let { File(it).canonicalFile }
                            ?.takeIf { it.parentFile == allowedDir && it.exists() }
                    }
                    val hasBg = bgFile != null
                    if (hasBg) {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(12.dp)),
                        ) {
                            AsyncImage(
                                model = bgFile,
                                contentDescription = "Custom background preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().then(
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.customBgBlurDp > 0f) {
                                        Modifier.blur(prefs.customBgBlurDp.dp)
                                    } else Modifier
                                ),
                            )
                            Box(
                                modifier = Modifier.fillMaxSize().background(
                                    MaterialTheme.colorScheme.background.copy(alpha = prefs.customBgDim)
                                )
                            )
                            Text(
                                "Dim ${(prefs.customBgDim * 100).toInt()}% · Blur ${prefs.customBgBlurDp.toInt()}dp",
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.align(Alignment.Center),
                            )
                        }
                        Text("Transparency / Dim", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Slider(
                            value = prefs.customBgDim,
                            onValueChange = { onCustomBgDimChanged(it) },
                            valueRange = 0.2f..0.95f,
                        )
                        Text(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Blur (${prefs.customBgBlurDp.toInt()} dp)"
                            else "Blur (requires Android 12+)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = prefs.customBgBlurDp,
                            onValueChange = { onCustomBgBlurChanged(it) },
                            valueRange = 0f..28f,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { bgPicker.launch("image/*") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (hasBg) "Change image" else "Pick image")
                        }
                        if (hasBg) {
                            OutlinedButton(onClick = onClearCustomBg, shape = RoundedCornerShape(12.dp)) {
                                Text("Clear")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(HdSpacing.sm))
        }
    }
}
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PlaybackSettingsScreen(
    prefs: PlayerPreferences,
    onBack: () -> Unit,
    onAutoplayChanged: (Boolean) -> Unit,
    onMatchFrameRateChanged: (Boolean) -> Unit = {},
    onHapticChanged: (Boolean) -> Unit,
    onGlassControlsChanged: (Boolean) -> Unit = {},
    onPauseHistoryChanged: (Boolean) -> Unit,
    onResumeModeChanged: (String) -> Unit,
    onRememberRatioChanged: (Boolean) -> Unit,
    onRememberBrightnessChanged: (Boolean) -> Unit = {},
    onGestureFlagsChanged: (Boolean?, Boolean?, Boolean?, Boolean?, Boolean?, Boolean?) -> Unit = { _, _, _, _, _, _ -> },
    onDoubleTapSeekChanged: (Int) -> Unit,
    onLongPressSpeedChanged: (Float) -> Unit,
    onDefaultSpeedChanged: (Float) -> Unit,
    onDefaultRatioChanged: (String) -> Unit,
    onQuickButtonsChanged: (String) -> Unit,
    onDecoderModeChanged: (String) -> Unit = {},
) {
    val activeSlots = remember(prefs.playerQuickButtons) { PlayerQuickButton.fromCsv(prefs.playerQuickButtons) }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Playback") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).rubberBand().verticalScroll(rememberScrollState()).padding(HdSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HdSpacing.md),
        ) {
            SectionHeader("General")
            SettingsGroup {
                SettingsToggleRow("Autoplay next", "Continue playback when a video ends", prefs.autoplayNext, icon = Icons.Rounded.PlayCircle, onChange = onAutoplayChanged)
                SettingsDivider()
                SettingsToggleRow("Match frame rate", "Sync display Hz (24/25/30/60) to video on Android 11+", prefs.matchFrameRate, icon = Icons.Rounded.Sync, onChange = onMatchFrameRateChanged)
                SettingsDivider()
                SettingsToggleRow("Remember ratio", "Keep chosen aspect ratio across videos", prefs.rememberRatio, icon = Icons.Rounded.AspectRatio, onChange = onRememberRatioChanged)
                SettingsDivider()
                SettingsToggleRow("Remember brightness", "Keep player brightness across videos", prefs.rememberBrightness, icon = Icons.Rounded.BrightnessHigh, onChange = onRememberBrightnessChanged)
                SettingsDivider()
                SettingsToggleRow("Pause watch history", "Do not save resume positions", prefs.pauseHistory, icon = Icons.Rounded.PauseCircle, onChange = onPauseHistoryChanged)
                SettingsDivider()
                SettingsToggleRow("Haptic feedback", "Subtle pulse on long-press speed", prefs.hapticFeedback, icon = Icons.Rounded.Vibration, onChange = onHapticChanged)
                SettingsDivider()
                SettingsToggleRow("Glass player controls", "Blurred liquid-glass controls over the video", prefs.glassControls, icon = Icons.Rounded.BlurOn, onChange = onGlassControlsChanged)
            }

            SectionHeader("Gestures")
            SettingsGroup {
                SettingsToggleRow("Brightness swipe (left)", "Swipe vertically on left half", prefs.gestureBrightnessEnabled, icon = Icons.Rounded.BrightnessMedium) { onGestureFlagsChanged(it, null, null, null, null, null) }
                SettingsDivider()
                SettingsToggleRow("Volume & 200% boost (right)", "Swipe vertically on right half", prefs.gestureVolumeEnabled, icon = Icons.AutoMirrored.Rounded.VolumeUp) { onGestureFlagsChanged(null, it, null, null, null, null) }
                SettingsDivider()
                SettingsToggleRow("Horizontal seek swipe", "Drag left/right to scrub smoothly", prefs.gestureSeekEnabled, icon = Icons.Rounded.SwapHoriz) { onGestureFlagsChanged(null, null, it, null, null, null) }
                SettingsDivider()
                SettingsToggleRow("Double-tap seek", "Tap left/right half to jump", prefs.doubleTapSeekEnabled, icon = Icons.Rounded.TouchApp) { onGestureFlagsChanged(null, null, null, it, null, null) }
                SettingsDivider()
                SettingsToggleRow("Long-press speed boost", "Hold video to speed up", prefs.longPressSpeedEnabled, icon = Icons.Rounded.Speed) { onGestureFlagsChanged(null, null, null, null, it, null) }
                SettingsDivider()
                SettingsToggleRow("Pinch to zoom", "Two-finger zoom up to 3×", prefs.pinchZoomEnabled, icon = Icons.Rounded.ZoomIn) { onGestureFlagsChanged(null, null, null, null, null, it) }
            }

            SectionHeader("Resume mode")
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AUTO" to "Auto resume", "ASK" to "Ask each time", "START_OVER" to "Start over").forEach { (key, label) ->
                    FilterChip(
                        selected = prefs.resumeMode == key,
                        onClick = { onResumeModeChanged(key) },
                        border = null,
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                    )
                }
            }

            SectionHeader("Player quick bar (choose 4)")
            Text(
                "Current: ${activeSlots.joinToString(" · ") { it.label }} (tap an unselected chip to swap it in)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlayerQuickButton.entries.forEach { btn ->
                    val selected = btn in activeSlots
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val next = if (selected) {
                                if (activeSlots.size > 1) activeSlots - btn else activeSlots
                            } else {
                                (activeSlots + btn).takeLast(4)
                            }
                            if (next.size == 4) onQuickButtonsChanged(PlayerQuickButton.toCsv(next))
                        },
                        border = null,
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(btn.label) },
                    )
                }
            }

            SettingsGroup {
                var menu by remember { mutableStateOf(false) }
                Box {
                    SettingsNavRow("Double-tap seek", "", Icons.Rounded.TouchApp, tint = Color(0xFF007AFF), value = "${prefs.doubleTapSeekSec}s") { menu = true }
                    HdDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        listOf(5, 10, 15, 30).forEach { option ->
                            DropdownMenuItem(
                                text = { Text("${option}s") },
                                onClick = { menu = false; onDoubleTapSeekChanged(option) },
                            )
                        }
                    }
                }
            }

            SectionHeader("Video decoder")
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("AUTO" to "Auto", "HARDWARE" to "Hardware only", "SOFTWARE" to "Software first").forEach { (mode, label) ->
                    FilterChip(
                        selected = prefs.decoderMode == mode,
                        onClick = { onDecoderModeChanged(mode) },
                        border = null,
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        label = { Text(label) },
                    )
                }
            }
            Text(
                "Auto uses the phone's hardware decoder and falls back to FFmpeg. Choose Software first if a video has no sound or a black screen. Applies the next time the player starts (restart the app).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )

            SettingsGroup {
                var menu by remember { mutableStateOf(false) }
                Box {
                    SettingsNavRow("Long-press speed", "", Icons.Rounded.Speed, tint = Color(0xFF007AFF), value = "${prefs.longPressSpeed}×") { menu = true }
                    HdDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        listOf(1.5f, 2.0f, 2.5f, 3.0f).forEach { option ->
                            DropdownMenuItem(
                                text = { Text("${option}×") },
                                onClick = { menu = false; onLongPressSpeedChanged(option) },
                            )
                        }
                    }
                }
            }

            SettingsGroup {
                var menu by remember { mutableStateOf(false) }
                Box {
                    SettingsNavRow("Default speed", "", Icons.Rounded.Speed, tint = Color(0xFF007AFF), value = "${prefs.defaultSpeed}×") { menu = true }
                    HdDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { option ->
                            DropdownMenuItem(
                                text = { Text("${option}×") },
                                onClick = { menu = false; onDefaultSpeedChanged(option) },
                            )
                        }
                    }
                }
            }

            SectionHeader("Default aspect ratio")
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioMode.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.defaultRatio == mode.name,
                        onClick = { onDefaultRatioChanged(mode.name) },
                        border = null,
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(mode.label) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubtitleSettingsScreen(
    prefs: PlayerPreferences,
    onBack: () -> Unit,
    onSave: (Float, Float, String, Long, Int) -> Unit,
) {
    var fontSizeSp by remember(prefs.subFontSizeSp) { mutableFloatStateOf(prefs.subFontSizeSp) }
    var bgAlpha by remember(prefs.subBgAlpha) { mutableFloatStateOf(prefs.subBgAlpha) }
    var encoding by remember(prefs.subEncoding) { mutableStateOf(prefs.subEncoding) }
    var fgColor by remember(prefs.subFgColor) { mutableStateOf(prefs.subFgColor) }
    var bottomMarginDp by remember(prefs.subBottomMarginDp) { mutableIntStateOf(prefs.subBottomMarginDp) }

    var encodingMenu by remember { mutableStateOf(false) }

    val colorChoices = listOf(
        "White" to 0xFFFFFFFFL,
        "Yellow" to 0xFFFFEB3BL,
        "Cyan" to 0xFF00E5FFL,
        "Green" to 0xFF69F0AEL,
        "Amber" to 0xFFFFAB00L,
    )

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Subtitles") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).rubberBand().verticalScroll(rememberScrollState()).padding(HdSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HdSpacing.md),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF5B7DB1), Color(0xFF16324F)))),
                contentAlignment = Alignment.BottomCenter,
            ) {
                Text(
                    text = "Sample subtitle preview",
                    color = Color(fgColor),
                    fontSize = fontSizeSp.sp,
                    style = MaterialTheme.typography.bodyLarge.copy(
                        shadow = Shadow(color = Color.Black, offset = Offset(1f, 2f), blurRadius = 4f),
                    ),
                    modifier = Modifier
                        .padding(bottom = (bottomMarginDp / 2).coerceIn(8, 64).dp, start = 16.dp, end = 16.dp)
                        .background(Color.Black.copy(alpha = bgAlpha), RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            SectionHeader("One-tap preset styles")
            val presetStyles = listOf(
                Triple("Classic", 0xFFFFFFFFL, 0.55f),
                Triple("Cinema", 0xFFFFEB3BL, 0.35f),
                Triple("Soft Box", 0xFFFFFFFFL, 0.78f),
                Triple("Cyan", 0xFF00E5FFL, 0.45f),
                Triple("Minimal", 0xFFFFFFFFL, 0.0f),
            )
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                presetStyles.forEach { (pName, pColor, pAlpha) ->
                    FilterChip(
                        selected = fgColor == pColor && kotlin.math.abs(bgAlpha - pAlpha) < 0.05f,
                        onClick = { fgColor = pColor; bgAlpha = pAlpha },
                        border = null,
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(pName) },
                    )
                }
            }

            SettingsGroup {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Text size", style = MaterialTheme.typography.titleSmall)
                        Text("${fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 12f..34f)
                    Text("Text color", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(vertical = 6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        colorChoices.forEach { (label, hex) ->
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(2.5.dp, if (fgColor == hex) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
                                    .clickable(onClickLabel = label) { fgColor = hex }
                                    .padding(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(0.5.dp, Color.Gray, CircleShape),
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Background opacity", style = MaterialTheme.typography.titleSmall)
                        Text("${(bgAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = bgAlpha, onValueChange = { bgAlpha = it }, valueRange = 0f..0.9f)
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Bottom margin", style = MaterialTheme.typography.titleSmall)
                        Text("$bottomMarginDp dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Slider(value = bottomMarginDp.toFloat(), onValueChange = { bottomMarginDp = it.toInt() }, valueRange = 8f..96f)
                }
            }

            SettingsGroup {
                Box {
                    SettingsNavRow("Encoding", "", Icons.Rounded.TextFields, tint = Color(0xFF8E8E93), value = encoding) { encodingMenu = true }
                    HdDropdownMenu(expanded = encodingMenu, onDismissRequest = { encodingMenu = false }) {
                        listOf("AUTO", "UTF-8", "UTF-16", "windows-1252", "ISO-8859-1").forEach { enc ->
                            DropdownMenuItem(
                                text = { Text(if (enc == encoding) "● $enc" else enc) },
                                onClick = { encoding = enc; encodingMenu = false },
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onSave(fontSizeSp, bgAlpha, encoding, fgColor, bottomMarginDp); onBack() },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(18.dp),
            ) { Text("Save defaults") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("About") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).rubberBand().verticalScroll(rememberScrollState()).padding(HdSpacing.md),
            verticalArrangement = Arrangement.spacedBy(HdSpacing.md),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = HdSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_brand_hero),
                    contentDescription = "HD Player icon",
                    modifier = Modifier.size(72.dp),
                )
                Spacer(Modifier.height(HdSpacing.sm))
                Text("HD Player", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Version ${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}) · ${BuildConfig.FLAVOR}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(HdSpacing.sm))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CompactTag("No ads", Icons.Rounded.VisibilityOff)
                    CompactTag("No trackers", Icons.Rounded.Shield)
                    CompactTag("Offline first", Icons.Rounded.CloudOff)
                }
            }

            SectionHeader("Architecture & libraries")
            SettingsGroup {
                InfoRow("Playback engine", "AndroidX Media3 (ExoPlayer) + MediaSessionService")
                SettingsDivider()
                InfoRow("UI framework", "Kotlin + Jetpack Compose + Material 3")
                SettingsDivider()
                InfoRow("Storage & Vault", "Room SQLite + DataStore + Keystore AES-256-GCM")
                SettingsDivider()
                InfoRow("Updater crypto", "Google Tink Ed25519 + SHA-256 + cert check")
            }

            SectionHeader("Codec & roadmap notes")
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Unsupported in v1 without optional Phase 5 audio codecs: WMV/ASF, RMVB, MPEG-2/VC-1, and complex styled ASS/PGS subtitles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "Planned future modules (not yet included in v1): Chromecast/DLNA casting, USB/OTG direct playback, and network streaming.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 11.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ThemeSwatch(
    label: String,
    primarySwatch: Color,
    secondarySwatch: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.pressScale(0.95f).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(7.dp)).background(primarySwatch),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier.size(14.dp).clip(CircleShape).background(secondarySwatch),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(11.dp))
                    }
                }
            }
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ThemePreviewCard(mode: AppearanceMode, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val light = Color(0xFFF2F2F7)
    val dark = Color(0xFF1C1C1E)
    Column(
        modifier = modifier.pressScale(0.95f).clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    if (selected) 2.5.dp else 0.5.dp,
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp),
                ),
        ) {
            val halves = when (mode) {
                AppearanceMode.SYSTEM -> listOf(light, dark)
                AppearanceMode.LIGHT -> listOf(light)
                AppearanceMode.DARK -> listOf(dark)
            }
            halves.forEach { bg ->
                Column(
                    modifier = Modifier.weight(1f).height(92.dp).background(bg).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(3) {
                        Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(5.dp)).background(Color.Gray.copy(alpha = 0.35f)))
                    }
                }
            }
        }
        Text(
            mode.label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(vertical = 6.dp),
        )
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
                .border(1.5.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = HdSpacing.md, vertical = 2.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider, modifier = Modifier.padding(start = 44.dp))
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, icon: ImageVector? = null, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().pressScale(0.98f).padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(horizontal = 2.dp).size(26.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        HdSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    isDestructive: Boolean = false,
    tint: Color? = null,
    value: String = "",
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().pressScale(0.97f).clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tile = tint ?: when {
            isDestructive -> Color(0xFFFF3B30)
            else -> listOf(
                Color(0xFF007AFF), Color(0xFF34C759), Color(0xFFFF9500),
                Color(0xFFAF52DE), Color(0xFFFF2D55), Color(0xFF5856D6),
            )[title.length % 6]
        }
        IosIconTile(icon, tile, size = 30.dp)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
            if (subtitle.isNotEmpty()) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (value.isNotEmpty()) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
    }
}
