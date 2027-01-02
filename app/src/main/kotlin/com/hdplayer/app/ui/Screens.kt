package com.hdplayer.app.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.lazy.grid.itemsIndexed
import com.hdplayer.core.ui.components.IosIconTile
import com.hdplayer.core.ui.components.HdDropdownMenu
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.foundation.verticalScroll
import com.hdplayer.core.ui.components.frostedBackdrop
import com.hdplayer.core.ui.components.glassMenuColor
import com.hdplayer.core.ui.components.rememberCrossWindowBlurEnabled
import com.hdplayer.core.ui.components.withBarInset
import androidx.compose.material.icons.rounded.DeleteForever
import com.hdplayer.core.ui.components.HdAlertDialog
import com.hdplayer.core.ui.components.rubberBand
import com.hdplayer.core.ui.components.rememberEntrance
import com.hdplayer.core.ui.components.iosEntrance
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import com.hdplayer.core.ui.components.HdNavBar
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import kotlin.math.roundToInt
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.hdplayer.app.R
import com.hdplayer.core.common.Formatters
import com.hdplayer.core.database.PlaybackHistoryEntity
import com.hdplayer.core.database.PlaylistEntity
import com.hdplayer.core.database.PlaylistEntryEntity
import com.hdplayer.core.mediaindex.FolderSummary
import com.hdplayer.core.mediaindex.SortField
import com.hdplayer.core.mediaindex.VideoItem
import com.hdplayer.core.ui.components.CinemaFolderIcon
import com.hdplayer.core.ui.components.CompactTag
import com.hdplayer.core.ui.components.EmptyStateView
import com.hdplayer.core.ui.components.HdBottomSheet
import com.hdplayer.core.ui.components.LoadingStateView
import com.hdplayer.core.ui.components.MediaBadgePill
import com.hdplayer.core.ui.components.SectionHeader
import com.hdplayer.core.ui.components.pressScale
import com.hdplayer.core.ui.components.springClickable
import com.hdplayer.core.ui.components.resolutionLabel
import com.hdplayer.core.ui.theme.HdMotion
import com.hdplayer.core.ui.theme.LocalReduceMotion
import com.hdplayer.core.ui.theme.HdSpacing
import com.hdplayer.core.ui.theme.HdTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onGrantCompleted: () -> Unit,
    onAddSafFolder: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val permissions = remember {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { onGrantCompleted() }

    val safLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            // Write access enables "Delete permanently"; some providers refuse it.
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            onAddSafFolder(uri)
            onGrantCompleted()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = HdSpacing.xl, vertical = HdSpacing.xxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            painter = painterResource(R.drawable.ic_brand_hero),
            contentDescription = "HD Player icon",
            modifier = Modifier.size(150.dp),
        )
        Spacer(Modifier.height(HdSpacing.lg))
        Text("HD Player", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(HdSpacing.xs))
        Text(
            "Choose which videos to show in your library.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(HdSpacing.xxl))
        OnboardingPill("Allow video access", Icons.Rounded.Movie, primary = true) { permLauncher.launch(permissions) }
        Spacer(Modifier.height(12.dp))
        OnboardingPill("Choose folder", Icons.Rounded.FolderOpen) { safLauncher.launch(null) }
        Spacer(Modifier.height(12.dp))
        OnboardingPill("Continue for now", null, onClick = onGrantCompleted)
    }
}

@Composable
private fun OnboardingPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    primary: Boolean = false,
    onClick: () -> Unit,
) {
    val content = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(CircleShape)
            .background(if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
            .springClickable(0.97f, onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(label, style = MaterialTheme.typography.titleMedium, color = content)
    }
}

@Composable
private fun rememberVideoThumbRequest(uriStr: String, w: Int = 240, h: Int = 140): ImageRequest {
    val ctx = LocalContext.current
    return remember(uriStr, w, h) {
        ImageRequest.Builder(ctx)
            .data(Uri.parse(uriStr))
            .size(w, h)
            .precision(Precision.INEXACT)
            .crossfade(150)
            .build()
    }
}

private fun isRecentMedia(dateModifiedSec: Long): Boolean {
    if (dateModifiedSec <= 0L) return false
    val nowSec = System.currentTimeMillis() / 1000L
    return (nowSec - dateModifiedSec) in 0L..(48L * 3600L)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoldersTabContent(
    folders: List<FolderSummary>,
    recentHistory: List<PlaybackHistoryEntity> = emptyList(),
    recentAddedCount: Int = 0,
    isLoading: Boolean,
    onResumeRecent: (PlaybackHistoryEntity) -> Unit = {},
    onOpenRecentFolder: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
    onOpenTrash: () -> Unit = {},
    onOpenAllVideos: () -> Unit = {},
    onOpenVault: () -> Unit = {},
    onOpenTools: () -> Unit = {},
    onOpenNetworkStream: () -> Unit = {},
    onOpenDownloader: () -> Unit = {},
    onOpenStatusSaver: () -> Unit = {},
    onOpenCast: () -> Unit = {},
    showNetworkTools: Boolean = true,
    onOpenFolder: (FolderSummary) -> Unit,
    onPlayFolder: (FolderSummary) -> Unit = onOpenFolder,
    onHideFolder: (FolderSummary) -> Unit = {},
    onDeleteFolder: (FolderSummary) -> Unit = {},
    onAddSafFolder: (Uri) -> Unit,
    onRefresh: () -> Unit,
) {
    val context = LocalContext.current
    val safLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            // Write access enables "Delete permanently"; some providers refuse it.
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            }
            onAddSafFolder(uri)
        }
    }

    val entrance = rememberEntrance(folders.isNotEmpty())
    var folderSort by rememberSaveable { mutableStateOf(1) } // 0=Date, 1=Name, 2=Count, 3=Size
    var sortMenuOpen by remember { mutableStateOf(false) }
    var sheetFolder by remember { mutableStateOf<FolderSummary?>(null) }
    var propsFolder by remember { mutableStateOf<FolderSummary?>(null) }
    var deleteFolder by remember { mutableStateOf<FolderSummary?>(null) }

    val sortedFolders = remember(folders, folderSort) {
        when (folderSort) {
            1 -> folders.sortedBy { it.folderName.lowercase() }
            2 -> folders.sortedByDescending { it.videoCount }
            3 -> folders.sortedByDescending { it.totalSizeBytes }
            else -> folders.sortedByDescending { it.latestModifiedSec }
        }
    }

    sheetFolder?.let { f ->
        HdBottomSheet(onDismissRequest = { sheetFolder = null }) {
            Column(modifier = Modifier.padding(horizontal = HdSpacing.md, vertical = 4.dp)) {
                Text(f.folderName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(bottom = 8.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)).padding(horizontal = 8.dp),
                ) {
                    VideoSheetRow(Icons.Rounded.PlayArrow, "Play all (${f.videoCount})") { sheetFolder = null; onPlayFolder(f) }
                    VideoSheetRow(Icons.Rounded.FolderOpen, "Open folder") { sheetFolder = null; onOpenFolder(f) }
                    VideoSheetRow(Icons.Rounded.VisibilityOff, "Remove from list (keep files)") { sheetFolder = null; onHideFolder(f) }
                    VideoSheetRow(Icons.Rounded.DeleteForever, "Delete permanently") { sheetFolder = null; deleteFolder = f }
                    VideoSheetRow(Icons.Rounded.Info, "Properties") { sheetFolder = null; propsFolder = f }
                }
                Spacer(Modifier.height(10.dp))
                TextButton(onClick = { sheetFolder = null }, modifier = Modifier.fillMaxWidth().height(48.dp)) { Text("Cancel") }
                Spacer(Modifier.height(HdSpacing.md))
            }
        }
    }

    deleteFolder?.let { f ->
        HdAlertDialog(
            onDismissRequest = { deleteFolder = null },
            title = { Text("Delete permanently?") },
            text = {
                Text("All videos in \"${f.folderName}\" (${f.videoCount} listed) will be deleted from this device. This cannot be undone. Other file types stay.")
            },
            confirmButton = {
                TextButton(onClick = { deleteFolder = null; onDeleteFolder(f) }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleteFolder = null }) { Text("Cancel") } },
        )
    }

    propsFolder?.let { f ->
        HdAlertDialog(
            onDismissRequest = { propsFolder = null },
            title = { Text("Folder details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PropertyRow("Name", f.folderName)
                    PropertyRow("Videos", "${f.videoCount}")
                    PropertyRow("Total size", Formatters.formatSize(f.totalSizeBytes))
                }
            },
            confirmButton = { TextButton(onClick = { propsFolder = null }) { Text("Done") } },
        )
    }

    if (isLoading && folders.isEmpty()) {
        LoadingStateView()
        return
    }
    if (folders.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.Folder,
            title = "No folders yet",
            subtitle = "Grant video permission, pick a folder via SAF, or refresh MediaStore.",
            primaryLabel = "Choose folder",
            onPrimary = { safLauncher.launch(null) },
            secondaryLabel = "Refresh",
            onSecondary = onRefresh,
        )
        return
    }

    PullToRefreshBox(isRefreshing = isLoading, onRefresh = onRefresh) {
    LazyColumn(
        contentPadding = withBarInset(PaddingValues(horizontal = HdSpacing.xs, vertical = HdSpacing.xs)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // Large "Recent" card for the last watched video.
        recentHistory.firstOrNull()?.let { latest ->
            item(key = "recent_hero", contentType = "recent_hero") {
                RecentHeroCard(latest, onResumeRecent)
            }
        }

        // Grouped library rows.
        item(key = "library_group", contentType = "library_group") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            ) {
                HomeNavRow(Icons.Rounded.VideoLibrary, "All Videos", onOpenAllVideos)
                HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider, modifier = Modifier.padding(start = 52.dp))
                HomeNavRow(Icons.Rounded.History, "History", onOpenHistory)
            }
        }

        item(key = "quick_pills", contentType = "quick_pills") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickActionCapsule(Icons.Rounded.Delete, "Trash", Color(0xFFEF4444), onOpenTrash)
                QuickActionCapsule(Icons.Rounded.Lock, "Vault", Color(0xFF14B8A6), onOpenVault)
                QuickActionCapsule(Icons.Rounded.Build, "Tools", Color(0xFF8B5CF6), onOpenTools)
            }
        }

        // Continue-watching strip right under the chips (big 16:9 thumbs, duration pill, flush progress bar).
        if (recentHistory.size > 1) {
            item(key = "recent_strip", contentType = "recent_strip") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(recentHistory.drop(1), key = { it.contentUri }) { h ->
                        val pct = if (h.durationMs > 0L) (h.positionMs.toFloat() / h.durationMs).coerceIn(0f, 1f) else 0f
                        Box(
                            modifier = Modifier
                                .width(176.dp)
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .springClickable(0.96f) { onResumeRecent(h) },
                        ) {
                            ContainerSizedThumbnail(h.contentUri, h.displayName, Modifier.fillMaxSize())
                            Surface(
                                color = Color(0xCC000000),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(3.dp))
                                    Text(Formatters.formatDuration(h.durationMs), color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                }
                            }
                            if (pct > 0f) {
                                LinearProgressIndicator(
                                    progress = { if (h.completed) 1f else pct },
                                    modifier = Modifier.fillMaxWidth().height(4.dp).align(Alignment.BottomCenter),
                                    color = Color(0xFF22C55E),
                                    trackColor = Color.Black.copy(alpha = 0.5f),
                                    gapSize = 0.dp,
                                    drawStopIndicator = {},
                                )
                            }
                        }
                    }
                }
            }
        }

        // Feature shortcuts as proper icon tiles (no more digging through Settings/Tools).
        item(key = "tool_shortcuts", contentType = "tool_shortcuts") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                if (showNetworkTools) {
                    ToolShortcutTile(Icons.Rounded.Language, "Stream", Color(0xFF3B82F6), Modifier.weight(1f), onOpenNetworkStream)
                    ToolShortcutTile(Icons.Rounded.Download, "Downloader", Color(0xFF22C55E), Modifier.weight(1f), onOpenDownloader)
                }
                ToolShortcutTile(Icons.Rounded.SaveAlt, "Status Saver", Color(0xFF10B981), Modifier.weight(1f), onOpenStatusSaver)
                ToolShortcutTile(Icons.Rounded.Cast, "Cast", Color(0xFFF59E0B), Modifier.weight(1f), onOpenCast)
            }
        }

        // Sleek 1-line "23 FOLDERS" + Sort icon header (compact height for low-end / small screens!)
        item(key = "folder_header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Folders", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                IconButton(onClick = { safLauncher.launch(null) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add folder", tint = MaterialTheme.colorScheme.primary)
                }
                Box {
                    IconButton(onClick = { sortMenuOpen = true }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Rounded.SwapVert, contentDescription = "Sort folders", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }
                    HdDropdownMenu(
                        expanded = sortMenuOpen,
                        onDismissRequest = { sortMenuOpen = false },
                    ) {
                        listOf("Date" to 0, "Name" to 1, "Count" to 2, "Size" to 3).forEach { (lbl, idx) ->
                            DropdownMenuItem(
                                text = { Text(if (folderSort == idx) "● $lbl" else lbl) },
                                onClick = { folderSort = idx; sortMenuOpen = false },
                            )
                        }
                    }
                }
            }
        }

        item(key = "pinned_recent", contentType = "folder") {
            FolderCard(
                icon = Icons.Rounded.History,
                title = "Recent",
                subtitle = if (recentAddedCount > 0) "$recentAddedCount ${if (recentAddedCount == 1) "video" else "videos"} added" else "Latest clips",
                previewUri = null,
                onClick = onOpenRecentFolder,
            )
        }

        itemsIndexed(sortedFolders, key = { _, f -> f.bucketId }, contentType = { _, _ -> "folder" }) { index, folder ->
            val isNew = remember(folder.latestModifiedSec) { isRecentMedia(folder.latestModifiedSec) }
            val name = folder.folderName.lowercase()
            FolderCard(
                icon = when {
                    folder.bucketId.startsWith("saf:") -> Icons.Rounded.SdStorage
                    "camera" in name || "dcim" in name -> Icons.Rounded.Videocam
                    "download" in name -> Icons.Rounded.Download
                    "movie" in name -> Icons.Rounded.Movie
                    else -> Icons.Rounded.Folder
                },
                title = folder.folderName,
                subtitle = "${folder.videoCount} ${if (folder.videoCount == 1) "video" else "videos"}" + if (isNew) " · New" else "",
                previewUri = folder.previewUri,
                onClick = { onOpenFolder(folder) },
                onMenu = { sheetFolder = folder },
                modifier = Modifier.animateItem().iosEntrance(entrance, index + 1),
            )
        }
        item {
            Spacer(Modifier.height(HdSpacing.xs))
            TextButton(
                onClick = { safLauncher.launch(null) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Add folder via SAF")
            }
        }
    }
    }
}

@Composable
private fun FolderCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    previewUri: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMenu: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .springClickable(0.97f, onClick)
            .padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
        if (previewUri != null) {
            // Stacked thumbnail: two cards peeking out behind the preview.
            Box(modifier = Modifier.padding(start = 6.dp).width(88.dp).height(56.dp)) {
                Box(Modifier.align(Alignment.CenterEnd).width(72.dp).height(42.dp).clip(RoundedCornerShape(9.dp)).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
                Box(Modifier.align(Alignment.Center).width(74.dp).height(48.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.outlineVariant))
                ContainerSizedThumbnail(previewUri, null, Modifier.align(Alignment.CenterStart).width(76.dp).height(54.dp).clip(RoundedCornerShape(11.dp)))
            }
        }
        if (onMenu != null) {
            IconButton(onClick = onMenu, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "Folder menu", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.padding(end = 6.dp).size(20.dp),
        )
    }
}

@Composable
private fun HomeNavRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun RecentHeroCard(entry: PlaybackHistoryEntity, onResume: (PlaybackHistoryEntity) -> Unit) {
    val pct = if (entry.durationMs > 0L) (entry.positionMs.toFloat() / entry.durationMs).coerceIn(0f, 1f) else 0f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .springClickable(0.97f) { onResume(entry) },
    ) {
        ContainerSizedThumbnail(entry.contentUri, entry.displayName, Modifier.fillMaxSize())
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color(0xE6000000))))
        Surface(
            color = Color(0x99000000),
            shape = CircleShape,
            modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
        ) {
            Text("Recent", style = MaterialTheme.typography.labelLarge, color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
        }
        Column(modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(entry.displayName, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = Color.White, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { if (entry.completed) 1f else pct },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                trackColor = Color.White.copy(alpha = 0.3f),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
            Text(
                if (entry.completed) "Finished" else "${Formatters.formatDuration(entry.positionMs)} / ${Formatters.formatDuration(entry.durationMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun ToolShortcutTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.clip(RoundedCornerShape(18.dp)).springClickable(0.92f, onClick).padding(vertical = 2.dp),
    ) {
        IosIconTile(icon, tint, size = 56.dp, contentDescription = label)
        Spacer(Modifier.height(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
    }
}

@Composable
private fun QuickActionCapsule(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.clip(RoundedCornerShape(999.dp)).springClickable(0.94f, onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        ) {
            IosIconTile(icon, iconTint, size = 22.dp)
            Spacer(Modifier.width(7.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun VideosTabContent(
    videos: List<VideoItem>,
    isLoading: Boolean = false,
    historyMap: Map<String, PlaybackHistoryEntity>,
    layoutMode: String,
    sortField: SortField,
    sortAscending: Boolean = false,
    playlists: List<PlaylistEntity>,
    selectedUris: Set<String> = emptySet(),
    onSelectionChanged: (Set<String>) -> Unit = {},
    onPlayVideo: (VideoItem) -> Unit,
    onToggleFavorite: (VideoItem) -> Unit,
    onSortSelected: (SortField) -> Unit,
    onAddToPlaylist: (Long, VideoItem) -> Unit,
    onPlayNext: (VideoItem) -> Unit = {},
    onAddToQueue: (VideoItem) -> Unit = {},
    onShareVideo: (VideoItem) -> Unit = {},
    onRenameVideo: (VideoItem, String) -> Unit = { _, _ -> },
    onHideToVault: (VideoItem) -> Unit,
    onMoveToTrash: (VideoItem) -> Unit,
    onRefresh: () -> Unit,
    onLayoutSelected: (String) -> Unit = {},
) {
    val entrance = rememberEntrance(videos.isNotEmpty())
    var propertiesVideo by remember { mutableStateOf<VideoItem?>(null) }
    var playlistPickerVideo by remember { mutableStateOf<VideoItem?>(null) }
    var sheetVideo by remember { mutableStateOf<VideoItem?>(null) }
    var renameTargetVideo by remember { mutableStateOf<VideoItem?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    val selectionMode = selectedUris.isNotEmpty()
    val totalSizeBytes = remember(videos) { videos.sumOf { it.sizeBytes } }

    // XPlayer bottom_sheet_video.xml — real smooth ModalBottomSheet instead of tiny DropdownMenu!
    sheetVideo?.let { v ->
        HdBottomSheet(onDismissRequest = { sheetVideo = null }) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = HdSpacing.md, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 12.dp)) {
                    ContainerSizedThumbnail(v.contentUri, null, Modifier.width(96.dp).height(56.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(12.dp))
                    Text(v.displayName, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                }
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)).padding(horizontal = 8.dp),
                ) {
                    VideoSheetRow(Icons.Rounded.PlayArrow, "Play") { sheetVideo = null; onPlayVideo(v) }
                    VideoSheetRow(Icons.AutoMirrored.Rounded.PlaylistPlay, "Play next") { sheetVideo = null; onPlayNext(v) }
                    VideoSheetRow(Icons.Rounded.Add, "Add to queue") { sheetVideo = null; onAddToQueue(v) }
                    VideoSheetRow(if (v.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (v.isFavorite) "Remove favorite" else "Favorite") { sheetVideo = null; onToggleFavorite(v) }
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)).padding(horizontal = 8.dp),
                ) {
                    VideoSheetRow(Icons.Rounded.Lock, "Lock in Private Vault") { sheetVideo = null; onHideToVault(v) }
                    VideoSheetRow(Icons.AutoMirrored.Rounded.PlaylistPlay, "Add to playlist") { sheetVideo = null; playlistPickerVideo = v }
                    VideoSheetRow(Icons.Rounded.Share, "Share") { sheetVideo = null; onShareVideo(v) }
                    VideoSheetRow(Icons.Rounded.Edit, "Rename") { sheetVideo = null; renameTargetVideo = v; renameDraft = v.displayName }
                    VideoSheetRow(Icons.Rounded.Delete, "Move to Trash", isDestructive = true) { sheetVideo = null; onMoveToTrash(v) }
                    VideoSheetRow(Icons.Rounded.Info, "Properties") { sheetVideo = null; propertiesVideo = v }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = { sheetVideo = null },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ),
                ) { Text("Cancel") }
                Spacer(Modifier.height(HdSpacing.md))
            }
        }
    }

    renameTargetVideo?.let { v ->
        HdAlertDialog(
            onDismissRequest = { renameTargetVideo = null },
            title = { Text("Rename video") },
            text = {
                Column {
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it },
                        label = { Text("File name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                    )
                    com.hdplayer.app.ai.AiNameSuggestion(fileName = v.displayName, onSuggestion = { renameDraft = it })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onRenameVideo(v, renameDraft)
                    renameTargetVideo = null
                }) { Text("Rename") }
            },
            dismissButton = { TextButton(onClick = { renameTargetVideo = null }) { Text("Cancel") } },
        )
    }

    fun toggleSelect(uri: String) {
        onSelectionChanged(if (uri in selectedUris) selectedUris - uri else selectedUris + uri)
    }

    propertiesVideo?.let { v ->
        HdAlertDialog(
            onDismissRequest = { propertiesVideo = null },
            title = { Text("Details") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PropertyRow("Name", v.displayName)
                    PropertyRow("Folder", v.folderName)
                    PropertyRow("Size", Formatters.formatSize(v.sizeBytes))
                    PropertyRow("Duration", Formatters.formatDuration(v.durationMs))
                    PropertyRow("Resolution", if (v.width > 0) "${v.width} × ${v.height}" else "Unknown")
                    PropertyRow("Format", v.mimeType)
                    PropertyRow("Source", if (v.mediaStoreId != null) "MediaStore" else "SAF")
                }
            },
            confirmButton = { TextButton(onClick = { propertiesVideo = null }) { Text("Done") } },
        )
    }

    playlistPickerVideo?.let { v ->
        HdAlertDialog(
            onDismissRequest = { playlistPickerVideo = null },
            title = { Text("Add to playlist") },
            text = {
                if (playlists.isEmpty()) {
                    Text("Create a playlist first from the Playlists tab.")
                } else {
                    Column {
                        playlists.forEach { pl ->
                            TextButton(
                                onClick = { onAddToPlaylist(pl.id, v); playlistPickerVideo = null },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(pl.name, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { playlistPickerVideo = null }) { Text("Close") } },
        )
    }

    var sortMenu by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = HdSpacing.md, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                TextButton(onClick = { sortMenu = true }) {
                    Text("Sort: " + sortField.name.lowercase().replaceFirstChar { it.uppercase() }, color = MaterialTheme.colorScheme.onSurface)
                    Icon(
                        if (sortAscending) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 4.dp).size(16.dp),
                    )
                }
                HdDropdownMenu(expanded = sortMenu, onDismissRequest = { sortMenu = false }) {
                    SortField.entries.forEach { field ->
                        val label = field.name.lowercase().replaceFirstChar { it.uppercase() }
                        DropdownMenuItem(
                            text = { Text(if (field == sortField) "● $label" else label) },
                            onClick = { sortMenu = false; onSortSelected(field) },
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            listOf(
                Triple("GRID", Icons.Rounded.GridView, "Grid view"),
                Triple("LIST", Icons.AutoMirrored.Rounded.ViewList, "List view"),
                Triple("FULL_TITLE", Icons.Rounded.ViewAgenda, "Full title view"),
            ).forEach { (mode, icon, label) ->
                val active = layoutMode == mode || (mode == "LIST" && layoutMode != "GRID" && layoutMode != "FULL_TITLE")
                IconButton(
                    onClick = { onLayoutSelected(mode) },
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        if (isLoading && videos.isEmpty()) {
            LoadingStateView()
            return
        }
        if (videos.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.VideoLibrary,
                title = "No videos found",
                subtitle = "Grant video permission or add a folder via SAF.",
                primaryLabel = "Refresh",
                onPrimary = onRefresh,
            )
            return
        }
        // XPlayer item_total_video_info.xml summary strip
        if (videos.isNotEmpty() && !selectionMode) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = HdSpacing.md, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${videos.size} ${if (videos.size == 1) "video" else "videos"}  ·  ${Formatters.formatSize(totalSizeBytes)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = { onSelectionChanged(setOf(videos.first().contentUri)) }) { Text("Select") }
            }
        }
        PullToRefreshBox(isRefreshing = isLoading, onRefresh = onRefresh, modifier = Modifier.weight(1f)) {
        val reduceMotion = LocalReduceMotion.current
        AnimatedContent(
            targetState = layoutMode,
            transitionSpec = {
                (fadeIn(HdMotion.fadeTween(reduceMotion, HdMotion.ShortMs)) + scaleIn(initialScale = 0.97f, animationSpec = HdMotion.fadeTween(reduceMotion, HdMotion.ShortMs)))
                    .togetherWith(fadeOut(HdMotion.fadeTween(reduceMotion, HdMotion.QuickMs)))
            },
            label = "layoutSwitch",
        ) { activeLayout ->
        when (activeLayout) {
            "GRID" -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 152.dp),
                    contentPadding = withBarInset(PaddingValues(HdSpacing.md)),
                    verticalArrangement = Arrangement.spacedBy(HdSpacing.md),
                    horizontalArrangement = Arrangement.spacedBy(HdSpacing.sm),
                ) {
                    itemsIndexed(videos, key = { _, v -> v.contentUri }, contentType = { _, _ -> "grid_video" }) { index, video ->
                        VideoGridCard(
                            video = video,
                            history = historyMap[video.contentUri],
                            selectionMode = selectionMode,
                            selected = video.contentUri in selectedUris,
                            onClick = { if (selectionMode) toggleSelect(video.contentUri) else onPlayVideo(video) },
                            onLongClick = { toggleSelect(video.contentUri) },
                            onMoreClick = { sheetVideo = video },
                            modifier = Modifier.animateItem().iosEntrance(entrance, index),
                        )
                    }
                }
            }
            "FULL_TITLE" -> {
                LazyColumn(
                    contentPadding = withBarInset(PaddingValues(horizontal = HdSpacing.md, vertical = HdSpacing.xs)),
                    verticalArrangement = Arrangement.spacedBy(HdSpacing.md),
                ) {
                    itemsIndexed(videos, key = { _, v -> v.contentUri }, contentType = { _, _ -> "full_video" }) { index, video ->
                        VideoFullTitleCard(
                            video = video,
                            history = historyMap[video.contentUri],
                            selectionMode = selectionMode,
                            selected = video.contentUri in selectedUris,
                            onClick = { if (selectionMode) toggleSelect(video.contentUri) else onPlayVideo(video) },
                            onLongClick = { toggleSelect(video.contentUri) },
                            onMoreClick = { sheetVideo = video },
                            modifier = Modifier.animateItem().iosEntrance(entrance, index),
                        )
                    }
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = withBarInset(PaddingValues(horizontal = HdSpacing.sm, vertical = 4.dp)),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(videos, key = { _, v -> v.contentUri }, contentType = { _, _ -> "list_video" }) { index, video ->
                        VideoListRow(
                            video = video,
                            history = historyMap[video.contentUri],
                            selectionMode = selectionMode,
                            selected = video.contentUri in selectedUris,
                            onClick = { if (selectionMode) toggleSelect(video.contentUri) else onPlayVideo(video) },
                            onLongClick = { toggleSelect(video.contentUri) },
                            onMoreClick = { sheetVideo = video },
                            modifier = Modifier.animateItem().iosEntrance(entrance, index),
                        )
                    }
                }
            }
        }
        }
        }
    }
}

@Composable
private fun PropertyRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun VideoSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isDestructive: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.fillMaxWidth().pressScale(0.97f).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 13.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.width(16.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoListRow(
    video: VideoItem,
    history: PlaybackHistoryEntity?,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = if (history != null && history.durationMs > 0L) {
        (history.positionMs.toFloat() / history.durationMs).coerceIn(0f, 1f)
    } else 0f
    val resTag = remember(video.width, video.height) { resolutionLabel(video.width, video.height) }
    val isNew = remember(video.dateModifiedSec) { isRecentMedia(video.dateModifiedSec) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(0.97f)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainer)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 8.dp, end = 2.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selectionMode) {
            Icon(
                if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 8.dp).size(22.dp),
            )
        }
        Box(
            modifier = Modifier
                .width(118.dp)
                .height(72.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            ContainerSizedThumbnail(video.contentUri, null, Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xA6000000)))),
            )
            if (resTag != null) {
                MediaBadgePill(
                    text = resTag,
                    containerColor = if (resTag == "4K" || resTag == "2K") MaterialTheme.colorScheme.primary else HdTheme.colors.overlayPillBg,
                    modifier = Modifier.align(Alignment.TopStart).padding(3.dp),
                )
            }
            MediaBadgePill(
                text = Formatters.formatDuration(video.durationMs),
                modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp),
            )
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).align(Alignment.BottomCenter),
                    color = Color(0xFF22C55E),
                    trackColor = Color.Black.copy(alpha = 0.45f),
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                video.displayName,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (isNew) {
                    MediaBadgePill("NEW", containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text(
                    "${Formatters.formatSize(video.sizeBytes)} · ${video.folderName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (video.isFavorite) {
                    Icon(Icons.Rounded.Favorite, contentDescription = "Favorite", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(12.dp))
                }
            }
        }
        if (!selectionMode) {
            IconButton(onClick = onMoreClick) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoFullTitleCard(
    video: VideoItem,
    history: PlaybackHistoryEntity?,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = if (history != null && history.durationMs > 0L) {
        (history.positionMs.toFloat() / history.durationMs).coerceIn(0f, 1f)
    } else 0f
    val resTag = remember(video.width, video.height) { resolutionLabel(video.width, video.height) }

    Surface(
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.fillMaxWidth().pressScale(0.97f).clip(RoundedCornerShape(14.dp)).combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
                ContainerSizedThumbnail(video.contentUri, null, Modifier.fillMaxSize())
                if (selectionMode) {
                    Icon(
                        if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp),
                    )
                }
                if (resTag != null) {
                    MediaBadgePill(resTag, containerColor = if (resTag == "4K" || resTag == "2K") MaterialTheme.colorScheme.primary else HdTheme.colors.overlayPillBg, modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
                }
                MediaBadgePill(Formatters.formatDuration(video.durationMs), modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp))
                if (progress > 0f) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(3.dp).align(Alignment.BottomCenter),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.25f),
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(video.displayName, style = MaterialTheme.typography.titleMedium)
                    Text("${Formatters.formatSize(video.sizeBytes)} · ${video.folderName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!selectionMode) {
                    IconButton(onClick = onMoreClick) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VideoGridCard(
    video: VideoItem,
    history: PlaybackHistoryEntity?,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = if (history != null && history.durationMs > 0L) {
        (history.positionMs.toFloat() / history.durationMs).coerceIn(0f, 1f)
    } else 0f
    val resTag = remember(video.width, video.height) { resolutionLabel(video.width, video.height) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(0.96f)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            ContainerSizedThumbnail(video.contentUri, null, Modifier.fillMaxSize())
            if (selectionMode) {
                Icon(
                    if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(20.dp),
                )
            } else if (video.isFavorite) {
                Icon(Icons.Rounded.Favorite, contentDescription = "Favorite", tint = Color(0xFFF87171), modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(14.dp))
            }
            if (resTag != null) {
                MediaBadgePill(
                    text = resTag,
                    containerColor = if (resTag == "4K" || resTag == "2K") MaterialTheme.colorScheme.primary else HdTheme.colors.overlayPillBg,
                    modifier = Modifier.align(Alignment.TopStart).padding(5.dp),
                )
            }
            MediaBadgePill(
                text = Formatters.formatDuration(video.durationMs),
                modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp),
            )
            if (progress > 0f) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(4.dp).align(Alignment.BottomCenter),
                    color = Color(0xFF22C55E),
                    trackColor = Color.Black.copy(alpha = 0.45f),
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 2.dp, top = 5.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(video.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val meta = remember(video.sizeBytes, video.dateModifiedSec, resTag) {
                    listOfNotNull(
                        Formatters.formatSize(video.sizeBytes),
                        resTag,
                        if (video.dateModifiedSec > 0L) {
                            java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM).format(java.util.Date(video.dateModifiedSec * 1000L))
                        } else null,
                    ).joinToString(" · ")
                }
                Text(meta, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (!selectionMode) {
                IconButton(onClick = onMoreClick, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "More", modifier = Modifier.size(19.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun PlaylistsTabContent(
    playlists: List<PlaylistEntity>,
    favoritesCount: Int,
    onCreatePlaylist: (String) -> Unit,
    onOpenPlaylist: (PlaylistEntity) -> Unit,
    onOpenFavorites: () -> Unit,
    covers: Map<Long, List<String>>,
    favoriteCovers: List<String>,
    showCreate: Boolean,
    onShowCreateChange: (Boolean) -> Unit,
) {
    var nameInput by remember { mutableStateOf("") }

    if (showCreate) {
        HdAlertDialog(
            onDismissRequest = { onShowCreateChange(false) },
            title = { Text("New playlist") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
            },
            confirmButton = {
                Button(onClick = {
                    onCreatePlaylist(nameInput)
                    nameInput = ""
                    onShowCreateChange(false)
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { onShowCreateChange(false) }) { Text("Cancel") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = withBarInset(PaddingValues(horizontal = HdSpacing.sm, vertical = HdSpacing.xs)),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            PlaylistCardRow(
                icon = Icons.Rounded.Favorite,
                tint = MaterialTheme.colorScheme.error,
                title = "Favorites",
                subtitle = "$favoritesCount ${if (favoritesCount == 1) "video" else "videos"}",
                covers = favoriteCovers,
                onClick = onOpenFavorites,
            )
        }
        items(playlists, key = { it.id }) { pl ->
            val uris = covers[pl.id].orEmpty()
            PlaylistCardRow(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                tint = MaterialTheme.colorScheme.primary,
                title = pl.name,
                subtitle = "${uris.size} ${if (uris.size == 1) "video" else "videos"}",
                covers = uris,
                onClick = { onOpenPlaylist(pl) },
                modifier = Modifier.animateItem(),
            )
        }
    }
}

@Composable
private fun PlaylistCardRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    covers: List<String> = emptyList(),
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(0.97f)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(76.dp).clip(RoundedCornerShape(16.dp)).background(tint.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            if (covers.isEmpty()) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(32.dp))
            } else {
                // 2x2 collage; repeats covers when there are fewer than four.
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    repeat(2) { row ->
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(2) { col ->
                                ContainerSizedThumbnail(covers[(row * 2 + col) % covers.size], null, Modifier.weight(1f).fillMaxSize())
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f))
    }
}

/** Dedicated Playlist Detail screen with Play All, Reorder (Move Up/Down), Rename, Delete, Remove entry. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    title: String,
    entries: List<PlaylistEntryEntity>,
    onBack: () -> Unit,
    onPlayEntry: (PlaylistEntryEntity) -> Unit,
    onRenamePlaylist: (String) -> Unit,
    onDeletePlaylist: () -> Unit,
    onRemoveEntry: (String) -> Unit,
    onMoveEntry: (Int, Int) -> Unit = { _, _ -> },
    videoInfo: Map<String, VideoItem> = emptyMap(),
    isAudio: Boolean = false,
) {
    var navMenu by remember { mutableStateOf(false) }
    var rowMenu by remember { mutableStateOf<String?>(null) }
    var dragFrom by remember { mutableStateOf(-1) }
    var dragDy by remember { mutableStateOf(0f) }
    var rowPx by remember { mutableStateOf(0) }
    var showRename by remember { mutableStateOf(false) }
    var renameText by remember(title) { mutableStateOf(title) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showRename) {
        HdAlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename playlist") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                )
            },
            confirmButton = {
                Button(onClick = { onRenamePlaylist(renameText); showRename = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Cancel") } },
        )
    }
    if (showDeleteConfirm) {
        HdAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete '$title'?") },
            text = { Text("Your original video files will not be deleted.") },
            confirmButton = {
                Button(onClick = { showDeleteConfirm = false; onDeletePlaylist() }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }

    Scaffold(
        topBar = {
            HdNavBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        IconButton(onClick = { navMenu = true }) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Playlist options")
                        }
                        HdDropdownMenu(expanded = navMenu, onDismissRequest = { navMenu = false }) {
                            DropdownMenuItem(
                                text = { Text("Rename") },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = { navMenu = false; renameText = title; showRename = true },
                            )
                            DropdownMenuItem(
                                text = { Text("Delete playlist") },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                                onClick = { navMenu = false; showDeleteConfirm = true },
                            )
                        }
                    }
                },
            )
        }
    ) { padding ->
        if (entries.isEmpty()) {
            EmptyStateView(
                icon = Icons.AutoMirrored.Rounded.PlaylistPlay,
                title = "Playlist is empty",
                subtitle = "Add videos from the Library using the menu icon → 'Add to playlist'.",
                modifier = Modifier.padding(padding).rubberBand(),
            )
            return@Scaffold
        }
        val totalMin = entries.sumOf { videoInfo[it.contentUri]?.durationMs ?: 0L } / 60_000L
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).rubberBand(),
            contentPadding = PaddingValues(horizontal = HdSpacing.sm, vertical = HdSpacing.xs),
        ) {
            item {
                Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
                    ContainerSizedThumbnail(
                        entries.first().contentUri,
                        null,
                        Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(24.dp)),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val noun = if (isAudio) "track" else "video"
                    val count = "${entries.size} $noun${if (entries.size == 1) "" else "s"}"
                    val length = when {
                        totalMin >= 60 -> " • ${totalMin / 60} h ${totalMin % 60} min"
                        totalMin > 0 -> " • $totalMin min"
                        else -> ""
                    }
                    Text(count + length, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onPlayEntry(entries.first()) },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Play all")
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            itemsIndexed(entries, key = { _, e -> e.contentUri }) { idx, entry ->
                val info = videoInfo[entry.contentUri]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem()
                        .zIndex(if (dragFrom == idx) 1f else 0f)
                        .graphicsLayer { translationY = if (dragFrom == idx) dragDy else 0f }
                        .onSizeChanged { rowPx = it.height }
                        .clip(groupedShape(idx, entries.size))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable { onPlayEntry(entry) }
                        .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier.width(104.dp).height(60.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        ContainerSizedThumbnail(entry.contentUri, null, Modifier.fillMaxSize())
                        if (info != null && info.durationMs > 0L) {
                            Text(
                                Formatters.formatDuration(info.durationMs),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(4.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xB3000000)).padding(horizontal = 4.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        if (info != null) {
                            val res = when {
                                minOf(info.width, info.height) >= 2160 -> "4K • "
                                info.width > 0 -> "${minOf(info.width, info.height)}p • "
                                else -> ""
                            }
                            Text(res + Formatters.formatSize(info.sizeBytes), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Box {
                        IconButton(onClick = { rowMenu = entry.contentUri }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Options", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                        }
                        HdDropdownMenu(expanded = rowMenu == entry.contentUri, onDismissRequest = { rowMenu = null }) {
                            if (idx > 0) DropdownMenuItem(
                                text = { Text("Move up") },
                                leadingIcon = { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null) },
                                onClick = { rowMenu = null; onMoveEntry(idx, idx - 1) },
                            )
                            if (idx < entries.lastIndex) DropdownMenuItem(
                                text = { Text("Move down") },
                                leadingIcon = { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null) },
                                onClick = { rowMenu = null; onMoveEntry(idx, idx + 1) },
                            )
                            DropdownMenuItem(
                                text = { Text("Remove from playlist") },
                                leadingIcon = { Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = null) },
                                onClick = { rowMenu = null; onRemoveEntry(entry.contentUri) },
                            )
                        }
                    }
                    Icon(
                        Icons.Rounded.DragHandle,
                        contentDescription = "Drag to reorder",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .size(36.dp)
                            .pointerInput(entries, idx) {
                                detectDragGestures(
                                    onDragStart = { dragFrom = idx; dragDy = 0f },
                                    onDragEnd = {
                                        if (rowPx > 0) {
                                            val to = (idx + (dragDy / rowPx).roundToInt()).coerceIn(0, entries.lastIndex)
                                            onMoveEntry(idx, to)
                                        }
                                        dragFrom = -1
                                        dragDy = 0f
                                    },
                                    onDragCancel = { dragFrom = -1; dragDy = 0f },
                                ) { change, amount ->
                                    change.consume()
                                    dragDy += amount.y
                                }
                            }
                            .padding(8.dp),
                    )
                }
                if (idx < entries.lastIndex) {
                    HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider)
                }
            }
        }
    }
}

/** Corners for one row of an iOS-style grouped card. */
private fun groupedShape(index: Int, count: Int) = RoundedCornerShape(
    topStart = if (index == 0) 18.dp else 0.dp,
    topEnd = if (index == 0) 18.dp else 0.dp,
    bottomStart = if (index == count - 1) 18.dp else 0.dp,
    bottomEnd = if (index == count - 1) 18.dp else 0.dp,
)

@Composable
fun HistoryTabContent(
    history: List<PlaybackHistoryEntity>,
    onResume: (PlaybackHistoryEntity) -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    confirmClear: Boolean,
    onConfirmClearChange: (Boolean) -> Unit,
) {
    if (confirmClear) {
        HdAlertDialog(
            onDismissRequest = { onConfirmClearChange(false) },
            title = { Text("Clear history?") },
            text = { Text("Saved resume positions will be cleared. Video files are untouched.") },
            confirmButton = {
                Button(onClick = { onConfirmClearChange(false); onClearAll() }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { onConfirmClearChange(false) }) { Text("Cancel") } },
        )
    }

    if (history.isEmpty()) {
        EmptyStateView(
            icon = Icons.Rounded.History,
            title = "Nothing watched yet",
            subtitle = "Played videos appear here so you can pick up where you left off.",
        )
        return
    }

    var filterMode by rememberSaveable { mutableStateOf(0) } // 0=All, 1=In progress, 2=Finished
    val shown = remember(history, filterMode) {
        when (filterMode) {
            1 -> history.filter { !it.completed }
            2 -> history.filter { it.completed }
            else -> history
        }
    }

    val groups = remember(shown) { shown.groupBy { historyDayLabel(it.lastPlayedAtMs) } }

    LazyColumn(
        contentPadding = withBarInset(PaddingValues(horizontal = HdSpacing.sm, vertical = HdSpacing.xs)),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf("All" to 0, "In progress" to 1, "Finished" to 2).forEach { (lbl, idx) ->
                    FilterChip(
                        selected = filterMode == idx,
                        onClick = { filterMode = idx },
                        border = null,
                        shape = RoundedCornerShape(999.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        label = { Text(lbl, style = MaterialTheme.typography.labelMedium) },
                    )
                }
            }
        }
        groups.forEach { (label, entries) ->
            item(key = "day_$label", contentType = "day") {
                Text(label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 8.dp))
            }
            itemsIndexed(entries, key = { _, e -> e.contentUri }, contentType = { _, _ -> "history_row" }) { idx, entry ->
                HistoryCard(entry = entry, shape = groupedShape(idx, entries.size), onResume = onResume, onRemove = onRemove, modifier = Modifier.animateItem())
                if (idx < entries.lastIndex) HorizontalDivider(thickness = 0.5.dp, color = HdTheme.colors.subtleDivider)
            }
        }
    }
}

private fun historyDayLabel(ms: Long): String {
    val day = java.util.Calendar.getInstance().apply {
        set(java.util.Calendar.HOUR_OF_DAY, 0)
        set(java.util.Calendar.MINUTE, 0)
        set(java.util.Calendar.SECOND, 0)
        set(java.util.Calendar.MILLISECOND, 0)
    }
    if (ms >= day.timeInMillis) return "Today"
    day.add(java.util.Calendar.DAY_OF_YEAR, -1)
    return if (ms >= day.timeInMillis) "Yesterday" else "Earlier"
}


/** One row of a day's grouped history card. */
@Composable
private fun HistoryCard(
    entry: PlaybackHistoryEntity,
    shape: RoundedCornerShape,
    onResume: (PlaybackHistoryEntity) -> Unit,
    onRemove: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pct = if (entry.durationMs > 0L) (entry.positionMs.toFloat() / entry.durationMs).coerceIn(0f, 1f) else 0f
    val shownPct = if (entry.completed) 1f else pct
    var menu by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable { onResume(entry) }
            .padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.width(104.dp).height(60.dp).clip(RoundedCornerShape(10.dp))) {
            ContainerSizedThumbnail(entry.contentUri, entry.displayName, Modifier.fillMaxSize())
            LinearProgressIndicator(
                progress = { shownPct },
                modifier = Modifier.fillMaxWidth().height(3.dp).align(Alignment.BottomCenter),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(entry.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                "${Formatters.formatDuration(entry.durationMs)} • ${(shownPct * 100).toInt()}% watched",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(Modifier.size(34.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        }
        Box {
            IconButton(onClick = { menu = true }, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "Options", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            }
            HdDropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text("Remove from history") },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                    onClick = { menu = false; onRemove(entry.contentUri) },
                )
            }
        }
    }
}
