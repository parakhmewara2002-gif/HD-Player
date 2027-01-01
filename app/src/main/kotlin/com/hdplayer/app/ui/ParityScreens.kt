package com.hdplayer.app.ui

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import kotlin.math.roundToInt
import com.hdplayer.core.player.QueueEntry
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Canvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.DisposableEffect
import com.hdplayer.core.ui.components.HdSwitch
import com.hdplayer.core.ui.components.HdDropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.SliderDefaults
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import com.hdplayer.core.ui.components.HdSegmentedControl
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import com.hdplayer.core.ui.components.withBarInset
import com.hdplayer.core.ui.components.HdAlertDialog
import com.hdplayer.core.ui.components.rubberBand
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import com.hdplayer.core.ui.components.HdNavBar
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.hdplayer.app.R
import com.hdplayer.app.network.DirectMediaDownloader
import com.hdplayer.core.common.Formatters
import com.hdplayer.core.database.PlaybackHistoryEntity
import com.hdplayer.core.database.PlaylistEntity
import com.hdplayer.core.mediaindex.AudioItem
import com.hdplayer.core.mediaindex.DuplicateGroup
import com.hdplayer.core.mediaindex.StatusMediaItem
import com.hdplayer.core.mediaindex.VideoItem
import com.hdplayer.core.player.PlaybackQueue
import com.hdplayer.core.player.PlaybackService
import com.hdplayer.core.subtitles.LrcParser
import com.hdplayer.core.subtitles.LyricLine
import com.hdplayer.core.subtitles.SubtitleParser
import com.hdplayer.core.ui.components.AnimatedPlayPauseIcon
import com.hdplayer.core.ui.components.CinemaBufferingArc
import com.hdplayer.core.ui.components.EmptyStateView
import com.hdplayer.core.ui.components.EqualizerWaveBars
import com.hdplayer.core.ui.components.HdBottomSheet
import com.hdplayer.core.ui.components.MediaBadgePill
import com.hdplayer.core.ui.components.VinylDiscArtwork
import com.hdplayer.core.ui.components.SectionHeader
import com.hdplayer.core.ui.components.pressScale
import com.hdplayer.core.ui.theme.HdSpacing
import com.hdplayer.core.ui.theme.HdTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicTabContent(
    tracks: List<AudioItem>,
    isRefreshing: Boolean = false,
    folderMap: Map<String, String> = emptyMap(),
    audioPlaylists: List<PlaylistEntity> = emptyList(),
    onPlayTrack: (AudioItem, List<AudioItem>) -> Unit,
    onCreateAudioPlaylist: (String) -> Unit = {},
    onAddTrackToPlaylist: (Long, AudioItem) -> Unit = { _, _ -> },
    onOpenPlaylist: (PlaylistEntity) -> Unit = {},
    onDeletePlaylist: (Long) -> Unit = {},
    onRefreshAudio: () -> Unit,
    subTab: Int,
    onSubTabChange: (Int) -> Unit,
) {
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefreshAudio() }
    val audioPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    // subTab: 0=Songs, 1=Folders, 2=Artists, 3=Albums, 4=Playlists. Folders and Playlists open from the menu.
    var nowPlaying by remember { mutableStateOf<String?>(null) }
    var audioActive by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            nowPlaying = PlaybackQueue.current()?.takeIf { it.isAudio }?.uri
            audioActive = PlaybackService.activePlayer?.isPlaying == true
            delay(500L)
        }
    }
    var activeGroup by remember { mutableStateOf<Pair<String, List<AudioItem>>?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var playlistNameDraft by remember { mutableStateOf("") }
    var pickerTrack by remember { mutableStateOf<AudioItem?>(null) }

    if (showCreatePlaylist) {
        HdAlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text("New music playlist") },
            text = {
                OutlinedTextField(
                    value = playlistNameDraft,
                    onValueChange = { playlistNameDraft = it },
                    label = { Text("Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreateAudioPlaylist(playlistNameDraft)
                    playlistNameDraft = ""
                    showCreatePlaylist = false
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") } },
        )
    }

    pickerTrack?.let { t ->
        HdAlertDialog(
            onDismissRequest = { pickerTrack = null },
            title = { Text("Add to music playlist") },
            text = {
                if (audioPlaylists.isEmpty()) {
                    Text("Create a music playlist first in Music → Playlists.")
                } else {
                    Column {
                        audioPlaylists.forEach { pl ->
                            TextButton(
                                onClick = { onAddTrackToPlaylist(pl.id, t); pickerTrack = null },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null)
                                Spacer(Modifier.width(8.dp))
                                Text(pl.name, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { pickerTrack = null }) { Text("Close") } },
        )
    }

    BackHandler(enabled = activeGroup != null) { activeGroup = null }

    PullToRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefreshAudio) {
    Column(modifier = Modifier.fillMaxSize()) {
        if (subTab == 1 || subTab == 4) {
            Row(modifier = Modifier.padding(horizontal = HdSpacing.sm)) {
                TextButton(onClick = { activeGroup = null; onSubTabChange(0) }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back", modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (subTab == 1) "Folders" else "Music playlists")
                }
            }
        } else {
            HdSegmentedControl(
                options = listOf("Songs", "Albums", "Artists"),
                selectedIndex = when (subTab) { 3 -> 1; 2 -> 2; else -> 0 },
                onSelect = { onSubTabChange(when (it) { 1 -> 3; 2 -> 2; else -> 0 }); activeGroup = null },
                modifier = Modifier.fillMaxWidth().padding(horizontal = HdSpacing.sm, vertical = 4.dp),
            )
        }

        if (subTab == 4) {
            LazyColumn(
                contentPadding = withBarInset(PaddingValues(horizontal = HdSpacing.sm, vertical = HdSpacing.xs)),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    OutlinedButton(
                        onClick = { showCreatePlaylist = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("New music playlist")
                    }
                }
                if (audioPlaylists.isEmpty()) {
                    item {
                        EmptyStateView(Icons.AutoMirrored.Rounded.PlaylistPlay, "No music playlists yet", "Create one above to group songs separately from videos.")
                    }
                } else {
                    items(audioPlaylists, key = { it.id }) { pl ->
                        Row(
                            modifier = Modifier.fillMaxWidth().animateItem().pressScale(0.97f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).clickable { onOpenPlaylist(pl) }.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(pl.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            IconButton(onClick = { onDeletePlaylist(pl.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete playlist", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            return@Column
        }

        if (tracks.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.MusicNote,
                title = "No music found",
                subtitle = "Grant audio permission to index local songs, folders, artists, and albums.",
                primaryLabel = "Allow audio access",
                onPrimary = { permLauncher.launch(audioPerm) },
                secondaryLabel = "Refresh",
                onSecondary = onRefreshAudio,
            )
            return@Column
        }

        val currentGroup = activeGroup
        if (currentGroup != null) {
            LazyColumn(
                contentPadding = withBarInset(PaddingValues(horizontal = HdSpacing.sm, vertical = HdSpacing.xs)),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = { activeGroup = null }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(currentGroup.first)
                        }
                        Spacer(Modifier.weight(1f))
                        OutlinedButton(onClick = { onPlayTrack(currentGroup.second.first(), currentGroup.second) }, shape = RoundedCornerShape(999.dp)) {
                            Text("Play all")
                        }
                    }
                }
                itemsIndexed(currentGroup.second, key = { _, t -> t.contentUri }) { i, track ->
                    MusicTrackRow(track, i, currentGroup.second.size, track.contentUri == nowPlaying, audioActive, { onPlayTrack(track, currentGroup.second) }, { pickerTrack = track })
                }
            }
            return@Column
        }

        when (subTab) {
            1, 2, 3 -> {
                val grouped = remember(tracks, folderMap, subTab) {
                    when (subTab) {
                        1 -> tracks.groupBy { folderMap[it.contentUri] ?: "Music" }
                        2 -> tracks.groupBy { it.artist }
                        else -> tracks.groupBy { it.album }
                    }.entries.sortedBy { it.key.lowercase() }
                }
                val icon = when (subTab) {
                    1 -> Icons.Rounded.Folder
                    2 -> Icons.Rounded.Person
                    else -> Icons.Rounded.Album
                }
                LazyColumn(
                    contentPadding = withBarInset(PaddingValues(horizontal = HdSpacing.sm, vertical = HdSpacing.xs)),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(grouped, key = { it.key }) { (groupName, groupTracks) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().animateItem().pressScale(0.97f).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainer).clickable { activeGroup = groupName to groupTracks }.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(groupName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${groupTracks.size} ${if (groupTracks.size == 1) "track" else "tracks"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                        }
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = withBarInset(PaddingValues(horizontal = HdSpacing.sm, vertical = HdSpacing.xs)),
                ) {
                    itemsIndexed(tracks, key = { _, t -> t.contentUri }) { i, track ->
                        MusicTrackRow(track, i, tracks.size, track.contentUri == nowPlaying, audioActive, { onPlayTrack(track, tracks) }, { pickerTrack = track })
                    }
                }
            }
        }
    }
    }
}

/** One row of the grouped song card; the playing song is tinted and shows equalizer bars. */
@Composable
private fun MusicTrackRow(
    track: AudioItem,
    index: Int,
    count: Int,
    current: Boolean,
    playing: Boolean,
    onPlay: () -> Unit,
    onAddToPlaylist: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val top = if (index == 0) 16.dp else 0.dp
    val bottom = if (index == count - 1) 16.dp else 0.dp
    Column(
        Modifier
            .clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom))
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(if (current) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                .clickable(onClick = onPlay)
                .padding(start = 10.dp, end = 2.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AudioArtwork(Uri.parse(track.albumArtUri), Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)), iconSize = 22.dp)
            Spacer(Modifier.width(12.dp))
            if (current) {
                EqualizerWaveBars(isPlaying = playing, color = accent)
                Spacer(Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(track.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(Formatters.formatDuration(track.durationMs), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "Add to playlist", modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (index < count - 1) {
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), modifier = Modifier.padding(start = 70.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioPlayerScreen(
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onSwitchTrack: (Int) -> Unit,
    durations: Map<String, Long> = emptyMap(),
) {
    val player = PlaybackService.activePlayer
    var current = PlaybackQueue.current()
    var isPlaying by remember { mutableStateOf(player?.isPlaying == true) }
    var posMs by remember { mutableLongStateOf(player?.currentPosition ?: 0L) }
    var durMs by remember { mutableLongStateOf(player?.duration?.coerceAtLeast(0L) ?: 0L) }
    var repeatMode by remember { mutableIntStateOf(player?.repeatMode ?: androidx.media3.common.Player.REPEAT_MODE_OFF) }
    var shuffle by remember { mutableStateOf(player?.shuffleModeEnabled == true) }
    var audioSpeed by remember { mutableFloatStateOf(player?.playbackParameters?.speed ?: 1.0f) }
    var skipSilence by remember { mutableStateOf(player?.skipSilenceEnabled == true) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var queueVersion by remember { mutableIntStateOf(0) }
    var showLyrics by remember { mutableStateOf(false) }
    var lyricLines by remember { mutableStateOf<List<LyricLine>>(emptyList()) }
    var lyricFileName by remember { mutableStateOf<String?>(null) }
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val lrcPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch(kotlinx.coroutines.Dispatchers.IO) {
                val bytes = runCatching {
                    ctx.contentResolver.openInputStream(uri)?.use { stream ->
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val n = stream.read(buf)
                            if (n <= 0) break
                            total += n
                            if (total > 2 * 1024 * 1024) return@use null
                            out.write(buf, 0, n)
                        }
                        out.toByteArray()
                    }
                }.getOrNull() ?: return@launch
                val text = SubtitleParser.decodeBytes(bytes, null)
                val parsed = LrcParser.parse(text)
                val label = uri.lastPathSegment?.substringAfterLast('/') ?: "lyrics.lrc"
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    lyricLines = parsed
                    lyricFileName = label
                    showLyrics = true
                }
            }
        }
    }

    LaunchedEffect(player) {
        while (true) {
            player?.let { p ->
                isPlaying = p.isPlaying
                posMs = p.currentPosition.coerceAtLeast(0L)
                durMs = p.duration.coerceAtLeast(0L)
                repeatMode = p.repeatMode
                shuffle = p.shuffleModeEnabled
                // Follow auto-advance and notification next/previous.
                val index = p.currentMediaItemIndex
                if (p.mediaItemCount == PlaybackQueue.items.size && index != PlaybackQueue.currentIndex) {
                    PlaybackQueue.moveTo(index)
                }
            }
            current = PlaybackQueue.current()
            delay(350L)
        }
    }

    var menuOpen by remember { mutableStateOf(false) }
    var artworkUri by remember { mutableStateOf(player?.currentMediaItem?.mediaMetadata?.artworkUri) }
    LaunchedEffect(player) {
        while (true) {
            artworkUri = player?.currentMediaItem?.mediaMetadata?.artworkUri
            delay(350L)
        }
    }

    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val content = if (dark) Color.White else Color(0xFF1C1C1E)

    // Status bar icons have to contrast with this screen's own backdrop.
    val view = LocalView.current
    DisposableEffect(dark) {
        val window = (view.context as? android.app.Activity)?.window
        val controller = window?.let { androidx.core.view.WindowInsetsControllerCompat(it, view) }
        val wasLight = controller?.isAppearanceLightStatusBars ?: false
        controller?.isAppearanceLightStatusBars = !dark
        onDispose { controller?.isAppearanceLightStatusBars = wasLight }
    }

    // Follows the loudness of what is playing: quick to rise, slower to fall.
    val beat = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            withFrameNanos { }
            val level = PlaybackService.audioDelayProcessor?.levelAt(System.nanoTime()) ?: 0f
            beat.floatValue = maxOf((level * 3f).coerceAtMost(1f), beat.floatValue * 0.9f)
        }
        beat.floatValue = 0f
    }

    val accent = Color(0xFF0A84FF)
    val glass = Color.White.copy(alpha = if (dark) 0.12f else 0.6f)

    if (showQueueSheet) {
        HdBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            // Reading the version recomposes the sheet after a reorder.
            val queue = remember(queueVersion, current) { PlaybackQueue.items }
            UpNextSheet(
                queue = queue,
                currentIndex = PlaybackQueue.currentIndex,
                isPlaying = isPlaying,
                shuffle = shuffle,
                skipSilence = skipSilence,
                speed = audioSpeed,
                accent = accent,
                artworkAt = { idx -> player?.takeIf { idx < it.mediaItemCount }?.getMediaItemAt(idx)?.mediaMetadata?.artworkUri },
                durations = durations,
                onPlayPause = { player?.let { if (it.isPlaying) it.pause() else it.play() } },
                onNext = { onSwitchTrack(PlaybackQueue.currentIndex + 1) },
                onShuffle = { player?.shuffleModeEnabled = !shuffle },
                onPlayIndex = { onSwitchTrack(it) },
                onMove = { from, to ->
                    player?.takeIf { it.mediaItemCount == PlaybackQueue.items.size }?.let {
                        it.moveMediaItem(from, to)
                        PlaybackQueue.move(from, to)
                        queueVersion++
                    }
                },
                onSkipSilence = { skipSilence = it; player?.skipSilenceEnabled = it },
                onSpeed = { audioSpeed = it; player?.playbackParameters = androidx.media3.common.PlaybackParameters(it) },
            )
        }
    }

    val (tintA, tintB) = artPalette(current?.title.orEmpty())
    var artLoaded by remember(artworkUri) { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize().background(if (dark) Color(0xFF101014) else Color(0xFFF2F2F7))) {
        // Soft colour glows; album art, when the file really has some, covers them.
        Box(
            Modifier.fillMaxSize().drawBehind {
                val strength = if (dark) 0.6f else 0.45f
                listOf(
                    Triple(tintA, Offset(size.width * 0.1f, size.height * 0.12f), size.width),
                    Triple(tintB, Offset(size.width * 0.95f, size.height * 0.48f), size.width * 1.1f),
                    Triple(tintA, Offset(size.width * 0.2f, size.height * 0.95f), size.width * 0.9f),
                ).forEach { (color, center, radius) ->
                    drawCircle(Brush.radialGradient(listOf(color.copy(alpha = strength), Color.Transparent), center, radius), radius, center)
                }
            },
        )
        // A very small decode stretched to full screen gives a soft blur on every Android version.
        artworkUri?.let { art ->
            val ctxBg = LocalContext.current
            val request = remember(art) { ImageRequest.Builder(ctxBg).data(art).size(24, 24).crossfade(300).build() }
            AsyncImage(model = request, contentDescription = null, contentScale = ContentScale.Crop, onSuccess = { artLoaded = true }, modifier = Modifier.fillMaxSize())
        }
        if (artLoaded) {
            Box(Modifier.fillMaxSize().background(if (dark) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.7f)))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .rubberBand()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Back", tint = content, modifier = Modifier.size(30.dp)) }
                Spacer(Modifier.weight(1f))
                Box {
                    IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = content) }
                    HdDropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(text = { Text("Equalizer") }, onClick = { menuOpen = false; onOpenEqualizer() })
                        DropdownMenuItem(text = { Text("Back 10 seconds") }, onClick = { player?.let { it.seekTo((it.currentPosition - 10_000L).coerceAtLeast(0L)) } })
                        DropdownMenuItem(text = { Text("Forward 10 seconds") }, onClick = { player?.let { it.seekTo((it.currentPosition + 10_000L).coerceAtMost(durMs)) } })
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth().aspectRatio(1f)) {
                if (showLyrics) {
                    val activeIdx = remember(lyricLines, posMs) { LrcParser.activeLineIndex(lyricLines, posMs) }
                    val lyricsListState = rememberLazyListState()
                    LaunchedEffect(activeIdx, lyricLines.size) {
                        if (activeIdx >= 0 && activeIdx < lyricLines.size) {
                            lyricsListState.animateScrollToItem((activeIdx - 1).coerceAtLeast(0))
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (lyricLines.isEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(18.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text("No .lrc lyrics loaded", style = MaterialTheme.typography.titleSmall)
                                Spacer(Modifier.height(6.dp))
                                Text("Tap below to open a synced .lrc file.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { lrcPicker.launch(arrayOf("*/*")) }, shape = RoundedCornerShape(12.dp)) {
                                    Text("Open .lrc")
                                }
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(lyricFileName ?: "Lyrics", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { lrcPicker.launch(arrayOf("*/*")) }) { Text("Change", style = MaterialTheme.typography.labelSmall) }
                                    TextButton(onClick = { lyricLines = emptyList(); lyricFileName = null }) { Text("Clear", style = MaterialTheme.typography.labelSmall) }
                                }
                                LazyColumn(state = lyricsListState, modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    itemsIndexed(lyricLines, key = { idx, ln -> "${idx}_${ln.timeMs}_${ln.text.hashCode()}" }) { idx, ln ->
                                        val active = idx == activeIdx
                                        Text(
                                            text = ln.text,
                                            style = if (active) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
                                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { player?.seekTo(ln.timeMs) }
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    AudioArtwork(artworkUri, Modifier.fillMaxSize().clip(RoundedCornerShape(24.dp)), iconSize = 96.dp, seed = current?.title.orEmpty(), pulse = { beat.floatValue })
                }
            }
            Spacer(Modifier.height(28.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(current?.title ?: "No track playing", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(current?.artist?.ifBlank { "Local audio" } ?: "", style = MaterialTheme.typography.titleMedium, color = content.copy(alpha = 0.65f), maxLines = 1)
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(glass).clickable { menuOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "More options", tint = content, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
            ThinSeekBar(
                fraction = if (durMs > 0L) (posMs.toFloat() / durMs).coerceIn(0f, 1f) else 0f,
                accent = accent,
                track = content.copy(alpha = 0.22f),
                onSeek = { player?.seekTo((it * durMs).toLong()) },
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(Formatters.formatDuration(posMs), style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.65f))
                Text("-" + Formatters.formatDuration((durMs - posMs).coerceAtLeast(0L)), style = MaterialTheme.typography.labelMedium, color = content.copy(alpha = 0.65f))
            }
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                IconButton(onClick = { player?.shuffleModeEnabled = !shuffle }) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) accent else content.copy(alpha = 0.55f))
                }
                IconButton(onClick = { onSwitchTrack(PlaybackQueue.currentIndex - 1) }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = content, modifier = Modifier.size(40.dp))
                }
                Box(
                    modifier = Modifier.size(76.dp).pressScale(0.91f).clip(CircleShape).background(glass)
                        .border(1.dp, content.copy(alpha = 0.25f), CircleShape)
                        .clickable { player?.let { if (it.isPlaying) it.pause() else it.play() } },
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedPlayPauseIcon(isPlaying = isPlaying, tint = content, size = 38.dp)
                }
                IconButton(onClick = { onSwitchTrack(PlaybackQueue.currentIndex + 1) }, modifier = Modifier.size(56.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = content, modifier = Modifier.size(40.dp))
                }
                IconButton(onClick = { player?.repeatMode = (repeatMode + 1) % 3 }) {
                    Icon(
                        if (repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF) accent else content.copy(alpha = 0.55f),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(
                    Triple(if (showLyrics) "Artwork" else "Lyrics", Icons.Rounded.Subtitles, { showLyrics = !showLyrics }),
                    Triple("Queue", Icons.AutoMirrored.Rounded.PlaylistPlay, { showQueueSheet = true }),
                ).forEach { (label, icon, action) ->
                    Row(
                        modifier = Modifier.weight(1f).height(44.dp).pressScale(0.96f).clip(RoundedCornerShape(16.dp)).background(glass)
                            .border(1.dp, content.copy(alpha = 0.18f), RoundedCornerShape(16.dp)).clickable(onClick = action),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(label, color = content)
                    }
                }
            }
        }
    }
}

/** "Up Next": mini player, upcoming songs with drag handles, skip silence and speed. */
@Composable
private fun UpNextSheet(
    queue: List<QueueEntry>,
    currentIndex: Int,
    isPlaying: Boolean,
    shuffle: Boolean,
    skipSilence: Boolean,
    speed: Float,
    accent: Color,
    artworkAt: (Int) -> Uri?,
    durations: Map<String, Long>,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onMove: (Int, Int) -> Unit,
    onSkipSilence: (Boolean) -> Unit,
    onSpeed: (Float) -> Unit,
) {
    var dragFrom by remember { mutableIntStateOf(-1) }
    var dragDy by remember { mutableFloatStateOf(0f) }
    var rowPx by remember { mutableIntStateOf(0) }
    var speedMenu by remember { mutableStateOf(false) }
    val box = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val upcoming = queue.indices.filter { it > currentIndex }

    Column(modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 4.dp)) {
        queue.getOrNull(currentIndex)?.let { now ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                AudioArtwork(artworkAt(currentIndex), Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)), iconSize = 24.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(now.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (now.artist.isNotBlank()) Text(now.artist, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1)
                }
                IconButton(onClick = onPlayPause) { AnimatedPlayPauseIcon(isPlaying = isPlaying, tint = MaterialTheme.colorScheme.onSurface, size = 28.dp) }
                IconButton(onClick = onNext) { Icon(Icons.Rounded.SkipNext, contentDescription = "Next", modifier = Modifier.size(28.dp)) }
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Up Next", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            IconButton(onClick = onShuffle) { Icon(Icons.Rounded.Shuffle, contentDescription = "Shuffle", tint = if (shuffle) accent else muted) }
        }
        if (upcoming.isEmpty()) {
            Text("Nothing else in the queue.", style = MaterialTheme.typography.bodyMedium, color = muted, modifier = Modifier.padding(vertical = 16.dp))
        }
        LazyColumn(modifier = Modifier.weight(1f, fill = false).heightIn(max = 340.dp).clip(RoundedCornerShape(16.dp)).background(box)) {
            itemsIndexed(upcoming, key = { _, idx -> "${idx}_${queue[idx].uri}" }) { row, idx ->
                val item = queue[idx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (dragFrom == idx) 1f else 0f)
                        .graphicsLayer { translationY = if (dragFrom == idx) dragDy else 0f }
                        .onSizeChanged { rowPx = it.height }
                        .clickable { onPlayIndex(idx) }
                        .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AudioArtwork(artworkAt(idx), Modifier.size(46.dp).clip(RoundedCornerShape(8.dp)), iconSize = 20.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (item.artist.isNotBlank()) Text(item.artist, style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1)
                    }
                    durations[item.uri]?.let { Text(Formatters.formatDuration(it), style = MaterialTheme.typography.labelMedium, color = muted) }
                    Icon(
                        Icons.Rounded.DragHandle,
                        contentDescription = "Drag to reorder",
                        tint = muted,
                        modifier = Modifier
                            .size(40.dp)
                            .pointerInput(queue, idx, currentIndex) {
                                detectDragGestures(
                                    onDragStart = { dragFrom = idx; dragDy = 0f },
                                    onDragEnd = {
                                        if (rowPx > 0) onMove(idx, (idx + (dragDy / rowPx).roundToInt()).coerceIn(currentIndex + 1, queue.lastIndex))
                                        dragFrom = -1
                                        dragDy = 0f
                                    },
                                    onDragCancel = { dragFrom = -1; dragDy = 0f },
                                ) { change, amount ->
                                    change.consume()
                                    dragDy += amount.y
                                }
                            }
                            .padding(10.dp),
                    )
                }
                if (row < upcoming.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), modifier = Modifier.padding(start = 68.dp))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(16.dp)).background(box).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Skip silence", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                HdSwitch(checked = skipSilence, onCheckedChange = onSkipSilence)
            }
            Box {
                Row(
                    modifier = Modifier.height(52.dp).clip(RoundedCornerShape(16.dp)).background(box).clickable { speedMenu = true }.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${"%.2f".format(speed).trimEnd('0').trimEnd('.')}×", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Speed", modifier = Modifier.size(20.dp))
                }
                HdDropdownMenu(expanded = speedMenu, onDismissRequest = { speedMenu = false }) {
                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { s ->
                        DropdownMenuItem(text = { Text("${s.toString().removeSuffix(".0")}×") }, onClick = { speedMenu = false; onSpeed(s) })
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

/** Hairline progress track with a small round knob; tap or drag to seek. */
@Composable
private fun ThinSeekBar(fraction: Float, accent: Color, track: Color, onSeek: (Float) -> Unit) {
    val seek by rememberUpdatedState(onSeek)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .pointerInput(Unit) {
                detectTapGestures { seek((it.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    seek((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
    ) {
        val y = size.height / 2f
        val x = size.width * fraction
        val stroke = 4.dp.toPx()
        drawLine(track, Offset(0f, y), Offset(size.width, y), stroke, StrokeCap.Round)
        drawLine(accent, Offset(0f, y), Offset(x, y), stroke, StrokeCap.Round)
        drawCircle(Color.Black.copy(alpha = 0.18f), 8.dp.toPx(), Offset(x, y))
        drawCircle(Color.White, 7.dp.toPx(), Offset(x, y))
    }
}

private val ArtPalettes = listOf(
    Color(0xFF3A7BFF) to Color(0xFF7B4DFF),
    Color(0xFFFF6A5B) to Color(0xFFB63FA6),
    Color(0xFF12B5A5) to Color(0xFF1F6FD1),
    Color(0xFFFF9F43) to Color(0xFFE8466B),
    Color(0xFF6A5BFF) to Color(0xFFD04ED6),
    Color(0xFF2FBF71) to Color(0xFF0E7C86),
)

private fun artPalette(seed: String): Pair<Color, Color> = ArtPalettes[Math.floorMod(seed.hashCode(), ArtPalettes.size)]

/** Album art over a colourful record-style cover, which stays visible for tracks that have no art. */
@Composable
internal fun AudioArtwork(
    art: Uri?,
    modifier: Modifier,
    iconSize: androidx.compose.ui.unit.Dp,
    seed: String = art?.toString().orEmpty(),
    pulse: () -> Float = { 0f },
) {
    val (from, to) = artPalette(seed)
    Box(
        modifier = modifier.drawBehind {
            drawRect(Brush.linearGradient(listOf(from, to), Offset.Zero, Offset(size.width, size.height)))
            drawCircle(Color.White.copy(alpha = 0.16f), size.minDimension * 0.55f, Offset(size.width * 0.9f, size.height * 0.08f))
            drawCircle(Color.Black.copy(alpha = 0.12f), size.minDimension * 0.5f, Offset(size.width * 0.05f, size.height * 0.98f))
            // Read while drawing only, so the beat never recomposes the screen. Outer rings move most.
            val beat = pulse()
            listOf(0.40f, 0.32f, 0.24f).forEachIndexed { i, r ->
                drawCircle(
                    Color.White.copy(alpha = 0.16f + 0.4f * beat),
                    size.minDimension * r * (1f + beat * (0.2f - 0.05f * i)),
                    style = Stroke(1.dp.toPx() + 2.dp.toPx() * beat),
                )
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize).graphicsLayer {
                val grow = 1f + pulse() * 0.18f
                scaleX = grow
                scaleY = grow
            },
        )
        if (art != null) AsyncImage(model = art, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsHubScreen(
    networkEnabled: Boolean,
    onOpenCleaner: () -> Unit,
    onOpenStatusSaver: () -> Unit,
    onOpenNetworkStream: () -> Unit,
    onOpenDownloader: () -> Unit,
    onPickUsbSaf: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenCast: () -> Unit = {},
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Tools") },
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
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Image(painter = painterResource(R.drawable.ic_brand_hero), contentDescription = "HD Player", modifier = Modifier.size(40.dp))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("HD Player Toolbox", style = MaterialTheme.typography.titleMedium)
                        Text("Local-first utilities · Zero trackers or ads", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            SectionHeader("Local & storage tools")
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = HdSpacing.md, vertical = 4.dp)) {
                    ToolRow(Icons.Rounded.CleaningServices, "Duplicate & large videos", "Partial SHA-256 hash scan (offline)", null, onOpenCleaner)
                    ToolDivider()
                    ToolRow(Icons.Rounded.Usb, "USB / OTG folder (SAF)", "Open mounted external drive via Android SAF", "SAF", onPickUsbSaf)
                    ToolDivider()
                    ToolRow(Icons.Rounded.SaveAlt, "Status Saver (SAF)", "Lawful user-picked folder preview & save", "SAF", onOpenStatusSaver)
                    ToolDivider()
                    ToolRow(Icons.Rounded.Cast, "Cast screen to TV", "Mirror to a TV or Cast device on your Wi-Fi", null, onOpenCast)
                }
            }
            if (networkEnabled) {
                SectionHeader("Network (direct flavor)")
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = HdSpacing.md, vertical = 4.dp)) {
                        ToolRow(Icons.Rounded.Language, "Network stream", "HTTPS, HLS (.m3u8), DASH (.mpd), RTSP", null, onOpenNetworkStream)
                        ToolDivider()
                        ToolRow(Icons.Rounded.Download, "Direct media downloader", "User-entered HTTPS direct media links", null, onOpenDownloader)
                    }
                }
            }
            SectionHeader("Support")
            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = HdSpacing.md, vertical = 4.dp)) {
                    ToolRow(Icons.AutoMirrored.Rounded.HelpOutline, "Help, FAQ & limitations", "Codecs, privacy, SAF, updates", null, onOpenHelp)
                }
            }
        }
    }
}

@Composable
private fun ToolDivider() = HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider)

@Composable
private fun ToolRow(icon: ImageVector, title: String, subtitle: String, badge: String?, onClick: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().pressScale(0.97f).clickable(onClick = onClick).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        val tint = listOf(
            Color(0xFFFF9500), Color(0xFFAF52DE), Color(0xFF34C759), Color(0xFF0A84FF), Color(0xFF32ADE6), Color(0xFFFF453A),
        )[title.length % 6]
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (badge != null) MediaBadgePill(badge, containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
    }
}

@Composable
private fun ToolInfoRow(icon: ImageVector, title: String, subtitle: String, badge: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        MediaBadgePill(badge, containerColor = HdTheme.colors.badgeBetaBg, contentColor = HdTheme.colors.badgeBetaFg)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuplicateCleanerScreen(
    videos: List<VideoItem>,
    historyMap: Map<String, PlaybackHistoryEntity> = emptyMap(),
    duplicateGroups: List<DuplicateGroup>,
    isScanning: Boolean,
    onScan: () -> Unit,
    onDeleteVideo: (VideoItem) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onBack: () -> Unit,
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = duplicates, 1 = watched, 2 = large
    var minLargeMb by remember { mutableIntStateOf(50) }
    val watchedVideos = remember(videos, historyMap) {
        videos.filter { historyMap[it.contentUri]?.completed == true }.sortedByDescending { it.sizeBytes }
    }
    val largeVideos = remember(videos, minLargeMb) {
        videos.filter { it.sizeBytes >= minLargeMb * 1024L * 1024L }.sortedByDescending { it.sizeBytes }
    }
    val dupBytes = remember(duplicateGroups) { duplicateGroups.sumOf { it.reclaimableBytes } }
    val watchedBytes = remember(watchedVideos) { watchedVideos.sumOf { it.sizeBytes } }
    LaunchedEffect(Unit) { if (duplicateGroups.isEmpty()) onScan() }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("HD Player Cleaner") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).rubberBand()) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = HdSpacing.md, vertical = 6.dp),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Found reclaimable space", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.formatSize(dupBytes + watchedBytes), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    OutlinedButton(onClick = onScan, shape = RoundedCornerShape(999.dp)) { Text("Rescan") }
                }
            }
            val cleanerChipColors = FilterChipDefaults.filterChipColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Row(modifier = Modifier.padding(horizontal = HdSpacing.md, vertical = 4.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    border = null,
                    shape = RoundedCornerShape(999.dp),
                    colors = cleanerChipColors,
                    label = { Text("Duplicates (${duplicateGroups.size})") },
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    border = null,
                    shape = RoundedCornerShape(999.dp),
                    colors = cleanerChipColors,
                    label = { Text("Watched (${watchedVideos.size})") },
                )
                FilterChip(
                    selected = mode == 2,
                    onClick = { mode = 2 },
                    border = null,
                    shape = RoundedCornerShape(999.dp),
                    colors = cleanerChipColors,
                    label = { Text("Large (${largeVideos.size})") },
                )
            }
            if (isScanning) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CinemaBufferingArc(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(44.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("Computing partial SHA-256 fingerprints…", style = MaterialTheme.typography.bodySmall)
                    }
                }
            } else if (mode == 0) {
                if (duplicateGroups.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.CleaningServices,
                        title = "No duplicate videos found",
                        subtitle = "Checked size, duration, and head/mid/tail SHA-256 samples.",
                        primaryLabel = "Scan again",
                        onPrimary = onScan,
                    )
                } else {
                    LazyColumn(contentPadding = PaddingValues(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Text("Duplicate savings: ${Formatters.formatSize(dupBytes)}", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        items(duplicateGroups, key = { it.fingerprint }) { grp ->
                            Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(HdSpacing.sm)) {
                                    Text("${grp.items.size} identical copies · ${Formatters.formatSize(grp.sizeBytes)} each", style = MaterialTheme.typography.labelLarge)
                                    grp.items.forEachIndexed { idx, v ->
                                        Row(modifier = Modifier.fillMaxWidth().pressScale(0.97f).clip(RoundedCornerShape(8.dp)).clickable { onPlayVideo(v) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier.width(60.dp).height(36.dp).clip(RoundedCornerShape(7.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                ContainerSizedThumbnail(v.contentUri, null, Modifier.fillMaxSize())
                                            }
                                            Spacer(Modifier.width(10.dp))
                                            Text(
                                                "${if (idx == 0) "[Keep] " else ""}${v.displayName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            OutlinedButton(onClick = { onDeleteVideo(v) }) { Text("Delete") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (mode == 1) {
                if (watchedVideos.isEmpty()) {
                    EmptyStateView(Icons.Rounded.CleaningServices, "No watched videos found", "Videos you finish watching appear here for quick cleanup.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(watchedVideos, key = { it.contentUri }) { v ->
                            Row(modifier = Modifier.fillMaxWidth().pressScale(0.97f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainer).clickable { onPlayVideo(v) }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.width(64.dp).height(38.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ContainerSizedThumbnail(v.contentUri, null, Modifier.fillMaxSize())
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${Formatters.formatSize(v.sizeBytes)} · Watched · ${v.folderName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.width(6.dp))
                                OutlinedButton(onClick = { onDeleteVideo(v) }) { Text("Delete") }
                            }
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.padding(horizontal = HdSpacing.md), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(50, 100, 500).forEach { mb ->
                        FilterChip(
                            selected = minLargeMb == mb,
                            onClick = { minLargeMb = mb },
                            border = null,
                            shape = RoundedCornerShape(999.dp),
                            colors = cleanerChipColors,
                            label = { Text("> $mb MB") },
                        )
                    }
                }
                if (largeVideos.isEmpty()) {
                    EmptyStateView(Icons.Rounded.CleaningServices, "No videos over $minLargeMb MB", "Lower the threshold to inspect smaller files.")
                } else {
                    LazyColumn(contentPadding = PaddingValues(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(largeVideos, key = { it.contentUri }) { v ->
                            Row(modifier = Modifier.fillMaxWidth().pressScale(0.97f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainer).clickable { onPlayVideo(v) }.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.width(64.dp).height(38.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    ContainerSizedThumbnail(v.contentUri, null, Modifier.fillMaxSize())
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(v.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${Formatters.formatSize(v.sizeBytes)} · ${v.folderName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.width(6.dp))
                                OutlinedButton(onClick = { onDeleteVideo(v) }) { Text("Delete") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkStreamScreen(
    history: List<String> = emptyList(),
    onClearHistory: () -> Unit = {},
    onPlayUrl: (String) -> Unit,
    onBack: () -> Unit,
) {
    var urlInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Network stream") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).rubberBand().imePadding().verticalScroll(rememberScrollState()).padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Supported: HTTPS (MP4, WebM, MKV, HLS .m3u8, DASH .mpd) and RTSP. HD Player never reads your clipboard silently.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it; errorMsg = null },
                label = { Text("Stream URL (https:// or rtsp://)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            errorMsg?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            Button(
                onClick = {
                    PlaybackQueue.validateStreamUrl(urlInput)
                        .onSuccess { onPlayUrl(it) }
                        .onFailure { errorMsg = it.message }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(18.dp),
            ) { Text("Play stream") }
            Text(
                "Plain HTTP is blocked by network_security_config (cleartextTrafficPermitted=false). SMB, FTP, RTMP, and MMS require separate protocol libraries not bundled in this build.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (history.isNotEmpty()) {
                HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Recent streams (${history.size})", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = onClearHistory) { Text("Clear") }
                }
                history.forEach { savedUrl ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                            PlaybackQueue.validateStreamUrl(savedUrl)
                                .onSuccess { onPlayUrl(it) }
                                .onFailure { errorMsg = it.message }
                        },
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(savedUrl, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusSaverScreen(
    items: List<StatusMediaItem>,
    onPickFolder: (Uri) -> Unit,
    onSaveItem: (StatusMediaItem) -> Unit,
    onPreviewVideo: (StatusMediaItem) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            onPickFolder(uri)
        }
    }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Status Saver (SAF)") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        if (items.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.FolderOpen,
                title = "Select an authorized folder",
                subtitle = "Choose the Status folder manually via Android SAF (no all-files access or hidden package scraping).",
                primaryLabel = "Choose folder",
                onPrimary = { launcher.launch(null) },
                modifier = Modifier.padding(padding).rubberBand(),
            )
            return@Scaffold
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(108.dp),
            modifier = Modifier.fillMaxSize().padding(padding).rubberBand(),
            contentPadding = PaddingValues(HdSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                OutlinedButton(onClick = { launcher.launch(null) }, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Change folder") }
            }
            items(items, key = { it.uriString }) { item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .clickable { if (item.isVideo) onPreviewVideo(item) },
                    contentAlignment = Alignment.Center,
                ) {
                    ContainerSizedThumbnail(item.uriString, item.name, Modifier.fillMaxSize())
                    if (item.isVideo) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                    }
                    Text(
                        "Save",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xCC0A84FF))
                            .clickable { onSaveItem(item) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectDownloaderScreen(
    onNotify: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var urlInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }
    var downloading by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf<String?>(null) }
    val cancelFlag = remember { AtomicBoolean(false) }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Direct downloader") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).rubberBand().imePadding().verticalScroll(rememberScrollState()).padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Saves lawful, user-authorized direct HTTPS media URLs into Download/HD Player. Zero DRM bypass, zero third-party site scraping.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(value = urlInput, onValueChange = { urlInput = it }, label = { Text("Direct HTTPS media URL") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("File name (optional)") }, singleLine = true, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
            if (downloading) {
                LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                OutlinedButton(onClick = { cancelFlag.set(true) }, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
            } else {
                Button(
                    onClick = {
                        cancelFlag.set(false)
                        downloading = true
                        statusText = "Starting…"
                        scope.launch {
                            DirectMediaDownloader.downloadToDownloads(
                                context = context,
                                url = urlInput,
                                fileName = nameInput,
                                onProgress = { p ->
                                    progress = if (p.totalBytes > 0) p.downloadedBytes.toFloat() / p.totalBytes else 0f
                                    statusText = if (p.totalBytes > 0) "${Formatters.formatSize(p.downloadedBytes)} / ${Formatters.formatSize(p.totalBytes)}" else Formatters.formatSize(p.downloadedBytes)
                                },
                                isCancelled = { cancelFlag.get() },
                            ).onSuccess {
                                statusText = "Saved to Download/HD Player."
                                onNotify("Download complete.")
                            }.onFailure { err ->
                                statusText = err.message ?: "Download failed."
                            }
                            downloading = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Download") }
            }
            statusText?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpFaqScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text("Help & FAQ") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") }
                },
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).rubberBand().verticalScroll(rememberScrollState()).padding(HdSpacing.md), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FaqCard("Which formats play in v1?", "MP4, WebM, MKV, 3GP, TS, WAV, MP3, OGG, FLAC via Media3 + MediaCodec, plus HTTPS/HLS/DASH/RTSP streams in the direct flavor. WMV/ASF, RMVB, MPEG-2/VC-1, and complex styled ASS/PGS need optional native decoders.")
            FaqCard("How does Private Vault work?", "Files are encrypted in app-private storage using chunked AES-256-GCM with an Android Keystore master key and decrypted strictly in memory. Screenshots are blocked via FLAG_SECURE. On Android 7–10, remove original gallery files manually via SAF/file manager if desired.")
            FaqCard("Why are AI subtitles, OpenSubtitles, and Cast marked blocked?", "Those require external API keys, paid cloud ASR/translation services, Google Cast App IDs, or proprietary licensing (AirPlay). HD Player never fakes unconfigured integrations.")
            FaqCard("How do GitHub Updates work?", "Both Stable (default) and Beta (opt-in) channels require Ed25519 signed metadata, SHA-256 verification, signing-certificate continuity, and Android's user confirmation prompt. Zero tokens are embedded in the APK.")
            FaqCard("Does HD Player work offline?", "Yes. Local video/audio playback, folders, playlists, history, cleaner, Vault, Trash, EQ, and widgets work 100% offline with zero ads or tracking.")
        }
    }
}

@Composable
private fun FaqCard(q: String, a: String) {
    var open by remember { mutableStateOf(false) }
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.clickable { open = !open }.animateContentSize().padding(HdSpacing.md),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(q, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Icon(
                    if (open) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (open) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            if (open) {
                Text(a, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
