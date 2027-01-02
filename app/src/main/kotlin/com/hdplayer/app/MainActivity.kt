package com.hdplayer.app

import com.hdplayer.app.ui.AudioArtwork
import com.hdplayer.app.widgets.WIDGET_ACTION_PLAYLIST
import com.hdplayer.app.widgets.WIDGET_ACTION_MUSIC
import androidx.compose.material.icons.rounded.Widgets
import com.hdplayer.app.ui.WidgetsScreen
import com.hdplayer.app.ui.CastIntroDialog
import androidx.compose.material.icons.rounded.Add
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.RowScope
import androidx.media3.session.SessionToken
import androidx.media3.session.MediaController
import androidx.core.content.ContextCompat
import androidx.activity.SystemBarStyle
import com.hdplayer.core.ui.components.HdDropdownMenu
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import com.hdplayer.core.ui.components.frostedBackdrop
import com.hdplayer.core.ui.components.glassMenuColor
import com.hdplayer.core.ui.components.rememberCrossWindowBlurEnabled
import com.hdplayer.core.ui.components.ContentBackdropSampler
import com.hdplayer.core.ui.components.glassContainerColor
import com.hdplayer.core.ui.components.GlassWindowEffect
import com.hdplayer.core.ui.components.rememberGlassSource
import com.hdplayer.core.ui.components.glassSource
import com.hdplayer.core.ui.components.GlassInsets
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import com.hdplayer.core.ui.components.HdAlertDialog
import com.hdplayer.core.ui.components.rubberBand
import com.hdplayer.core.ui.components.pagerDepth
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import com.hdplayer.core.ui.components.HdNavBar
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material3.DropdownMenuItem
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.app.ActivityOptions
import android.view.animation.DecelerateInterpolator
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.activity.viewModels
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import coil.compose.AsyncImage
import com.hdplayer.app.network.DirectMediaDownloader
import com.hdplayer.app.ui.AboutScreen
import com.hdplayer.app.ui.AudioPlayerScreen
import com.hdplayer.app.ui.DirectDownloaderScreen
import com.hdplayer.app.ui.DuplicateCleanerScreen
import com.hdplayer.app.ui.EqualizerScreen
import com.hdplayer.app.ui.FlavorUpdatesHost
import com.hdplayer.app.ui.FoldersTabContent
import com.hdplayer.app.ui.HelpFaqScreen
import com.hdplayer.app.ui.HistoryTabContent
import com.hdplayer.app.ui.MusicTabContent
import com.hdplayer.app.ui.NetworkStreamScreen
import com.hdplayer.app.ui.OnboardingScreen
import com.hdplayer.app.ui.PlaybackSettingsScreen
import com.hdplayer.app.ui.PlaylistDetailScreen
import com.hdplayer.app.ui.PlaylistsTabContent
import com.hdplayer.app.ui.PrivateVaultScreen
import com.hdplayer.app.ui.SettingsScreen
import com.hdplayer.app.ui.StatusSaverScreen
import com.hdplayer.app.ui.SubtitleSettingsScreen
import com.hdplayer.app.ui.ToolsHubScreen
import com.hdplayer.app.ui.TrashScreen
import com.hdplayer.app.ui.VideosTabContent
import com.hdplayer.app.widgets.EXTRA_WIDGET_ACTION
import com.hdplayer.app.widgets.RecentVideoWidgetProvider
import com.hdplayer.app.widgets.WIDGET_ACTION_RESUME
import com.hdplayer.app.widgets.WIDGET_ACTION_SEARCH
import com.hdplayer.core.mediaindex.SortField
import com.hdplayer.core.mediaindex.VideoItem
import com.hdplayer.core.player.PlaybackQueue
import com.hdplayer.core.player.PlaybackService
import com.hdplayer.core.player.QueueEntry
import com.hdplayer.core.ui.components.BrandSplashOverlay
import com.hdplayer.core.ui.components.ColorfulActionTile
import com.hdplayer.core.ui.components.HdBottomSheet
import com.hdplayer.core.ui.components.PlaybackMiniBar
import com.hdplayer.core.ui.components.SleekBottomTabBar
import com.hdplayer.core.ui.components.SleekTabItem
import com.hdplayer.core.ui.theme.AdaptiveGraphicsEngine
import com.hdplayer.core.ui.theme.AppearanceMode
import com.hdplayer.core.ui.theme.GraphicsSetting
import com.hdplayer.core.ui.theme.HdMotion
import com.hdplayer.core.ui.theme.HdPlayerTheme
import com.hdplayer.core.ui.theme.LocalReduceMotion
import com.hdplayer.core.ui.theme.LocalGraphicsProfile
import com.hdplayer.core.ui.theme.isReduceMotionEnabled
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@AndroidEntryPoint
class MainActivity : FragmentActivity() {
    private val mainVm: MainViewModel by viewModels()
    private var leavingForVaultPlayer: Boolean = false
    private val launchingPlayer = mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        launchingPlayer.value = false
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !leavingForVaultPlayer) {
            mainVm.lockVault()
        }
        leavingForVaultPlayer = false
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        if (!isReduceMotionEnabled(this)) {
            splashScreen.setOnExitAnimationListener { splashViewProvider ->
                splashViewProvider.view.animate()
                    .alpha(0f)
                    .scaleX(1.04f)
                    .scaleY(1.04f)
                    .setDuration(220L)
                    .setInterpolator(DecelerateInterpolator())
                    .withEndAction { splashViewProvider.remove() }
                    .start()
            }
        }
        enableEdgeToEdge()
        val widgetAction = intent?.getStringExtra(EXTRA_WIDGET_ACTION)
        val isColdStart = savedInstanceState == null
        setContent {
            val vm: MainViewModel = mainVm
            val prefs by vm.prefs.collectAsState()
            val appearance = AppearanceMode.from(prefs.themeMode)
            val graphics = GraphicsSetting.from(prefs.graphicsMode)
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = appearance == AppearanceMode.DARK ||
                (appearance == AppearanceMode.SYSTEM && systemDark)
            DisposableEffect(graphics) {
                val stop = if (graphics == GraphicsSetting.AUTO) {
                    AdaptiveGraphicsEngine.monitor(this@MainActivity)
                } else {
                    null
                }
                onDispose { stop?.invoke() }
            }
            val hostView = LocalView.current
            DisposableEffect(effectiveDark) {
                val clear = android.graphics.Color.TRANSPARENT
                val style = if (effectiveDark) SystemBarStyle.dark(clear) else SystemBarStyle.light(clear, clear)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            SideEffect {
                val controller = WindowInsetsControllerCompat(window, hostView)
                controller.isAppearanceLightStatusBars = !effectiveDark
                controller.isAppearanceLightNavigationBars = !effectiveDark
            }
            HdPlayerTheme(appearance = appearance, graphics = graphics) {
                Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    val customBgFile = remember(prefs.customBgPath) {
                        val allowedDir = File(filesDir, "theme").canonicalFile
                        prefs.customBgPath.takeIf { it.isNotBlank() }?.let { File(it).canonicalFile }
                            ?.takeIf { it.parentFile == allowedDir && it.exists() }
                    }
                    if (customBgFile != null) {
                        AsyncImage(
                            model = customBgFile,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().then(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && prefs.customBgBlurDp > 0f &&
                                    LocalGraphicsProfile.current.backgroundBlur
                                ) {
                                    Modifier.blur(prefs.customBgBlurDp.dp)
                                } else Modifier
                            ),
                        )
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                MaterialTheme.colorScheme.background.copy(alpha = prefs.customBgDim)
                            )
                        )
                    }
                    val homeDimmed = launchingPlayer.value
                    val reduceMotion = LocalReduceMotion.current
                    val homeScaleState = animateFloatAsState(
                        targetValue = if (homeDimmed) 0.94f else 1f,
                        animationSpec = if (reduceMotion) snap() else HdMotion.criticalSpring(),
                        label = "homeScale",
                    )
                    val homeAlphaState = animateFloatAsState(
                        targetValue = if (homeDimmed) 0.72f else 1f,
                        animationSpec = HdMotion.fadeTween(reduceMotion, HdMotion.QuickMs),
                        label = "homeAlpha",
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = homeScaleState.value
                                scaleX = s
                                scaleY = s
                                alpha = homeAlphaState.value
                            },
                    ) {
                        HdPlayerNavRoot(
                            vm = vm,
                            initialWidgetAction = widgetAction,
                            hasCustomBg = customBgFile != null,
                            onLaunchingPlayer = { launchingPlayer.value = true },
                            onLaunchingVaultPlayer = { leavingForVaultPlayer = true },
                        )
                    }
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                        var showSplash by remember { mutableStateOf(isColdStart && !reduceMotion) }
                        BrandSplashOverlay(
                            visible = showSplash,
                            accentColor = MaterialTheme.colorScheme.primary,
                            isDark = effectiveDark,
                            brandIcon = {
                                Image(
                                    painter = painterResource(R.drawable.ic_brand_hero),
                                    contentDescription = "HD Player",
                                    modifier = Modifier.size(84.dp),
                                )
                            },
                            onFinished = { showSplash = false },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HdPlayerNavRoot(
    vm: MainViewModel,
    initialWidgetAction: String? = null,
    hasCustomBg: Boolean = false,
    onLaunchingPlayer: () -> Unit = {},
    onLaunchingVaultPlayer: () -> Unit = {},
) {
    val nav = rememberNavController()
    val context = LocalContext.current
    val hostView = LocalView.current
    val pagerScope = rememberCoroutineScope()
    val reduceMotion = LocalReduceMotion.current
    val prefs by vm.prefs.collectAsState()
    val isRefreshing by vm.isRefreshing.collectAsState()
    val isAudioRefreshing by vm.isAudioRefreshing.collectAsState()
    val videos by vm.filteredVideos.collectAsState()
    val audioTracks by vm.audioTracks.collectAsState()
    val audioFolders by vm.audioFolders.collectAsState()
    val folders by vm.folders.collectAsState()
    val favorites by vm.favorites.collectAsState()
    val history by vm.history.collectAsState()
    val playlists by vm.playlists.collectAsState()
    val videoPlaylists = remember(playlists) { playlists.filter { it.mediaType != "AUDIO" } }
    val audioPlaylists = remember(playlists) { playlists.filter { it.mediaType == "AUDIO" } }
    val vaultEntries by vm.vaultEntries.collectAsState()
    val trashFallback by vm.trashFallbackEntries.collectAsState()
    val trashedApi30 by vm.trashedApi30.collectAsState()
    val duplicateGroups by vm.duplicateGroups.collectAsState()
    val cleanerScanning by vm.cleanerScanning.collectAsState()
    val statusItems by vm.statusItems.collectAsState()
    val eqSnapshot by vm.eqSnapshot.collectAsState()
    val eqPresets by vm.eqPresets.collectAsState()
    val vaultUnlocked by vm.vaultUnlocked.collectAsState()
    val searchQuery by vm.searchQuery.collectAsState()
    val banner by vm.statusBanner.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        banner?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearBanner()
        }
    }

    var selectedVideoUris by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchPlaylistPicker by remember { mutableStateOf(false) }
    var pendingRename by remember { mutableStateOf<Pair<VideoItem, String>?>(null) }

    val intentSenderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) {
        pendingRename?.let { (v, newName) ->
            pendingRename = null
            vm.renameVideoFile(v, newName)
            return@rememberLauncherForActivityResult
        }
        vm.refreshLibrary()
        vm.scanDuplicates()
    }

    val usbSafLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            vm.addSafFolder(uri)
            vm.notifyUser("USB/SAF folder added to library.")
        }
    }

    fun launchPlayerQueue(entries: List<QueueEntry>, startIndex: Int = 0) {
        val target = entries.getOrNull(startIndex) ?: return
        PlaybackQueue.setQueue(entries, startIndex)
        context.getSharedPreferences("hdplayer_widget_state", 0).edit().putString("last_title", target.title).apply()
        runCatching {
            val awm = AppWidgetManager.getInstance(context)
            val ids = awm.getAppWidgetIds(ComponentName(context, RecentVideoWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val upd = Intent(context, RecentVideoWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(upd)
            }
        }
        if (target.isVault) onLaunchingVaultPlayer()
        onLaunchingPlayer()
        val intent = Intent(context, PlayerActivity::class.java).apply {
            data = Uri.parse(target.uri)
            putExtra(PlayerActivity.EXTRA_TITLE, target.title)
            putExtra(PlayerActivity.EXTRA_IS_VAULT, target.isVault)
        }
        val opts = if (reduceMotion) {
            null
        } else {
            runCatching {
                val cx = (hostView.width / 2).coerceAtLeast(1)
                val cy = (hostView.height / 2).coerceAtLeast(1)
                ActivityOptions.makeScaleUpAnimation(hostView, cx - 80, cy - 45, 160, 90).toBundle()
            }.getOrElse {
                ActivityOptions.makeCustomAnimation(context, R.anim.player_enter, 0).toBundle()
            }
        }
        runCatching {
            if (opts != null) context.startActivity(intent, opts) else context.startActivity(intent)
        }.onFailure {
            runCatching { context.startActivity(intent) }
        }
    }

    fun launchSingleVideo(uri: String, title: String, isVault: Boolean = false) {
        launchPlayerQueue(listOf(QueueEntry(uri, title, isVault = isVault)), 0)
    }

    // With "Manage media" access Android shows no popup, so the app has to ask before deleting for good.
    var confirmDelete by remember { mutableStateOf<(() -> Unit)?>(null) }
    val deleteContext = LocalContext.current
    fun askThenDelete(delete: () -> Unit) {
        if (Build.VERSION.SDK_INT >= 31 && android.provider.MediaStore.canManageMedia(deleteContext)) {
            confirmDelete = delete
        } else {
            delete()
        }
    }
    confirmDelete?.let { delete ->
        HdAlertDialog(
            onDismissRequest = { confirmDelete = null },
            title = { Text("Delete permanently?") },
            text = { Text("This video cannot be recovered.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = null; delete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = null }) { Text("Cancel") } },
        )
    }

    fun requestDeleteVideo(video: VideoItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pi = vm.mediaIndex.buildDeleteRequest(listOf(Uri.parse(video.contentUri)))
            if (pi != null) {
                askThenDelete { intentSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build()) }
                return
            }
        }
        vm.notifyUser("On Android 7–10, delete original files via your file manager/SAF.")
    }

    fun requestDeleteFolder(bucketId: String) {
        if (bucketId.startsWith("saf:")) {
            vm.deleteSafFolderVideos(bucketId)
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            vm.notifyUser("On Android 7–10, delete original files via your file manager.")
            return
        }
        pagerScope.launch {
            val uris = vm.mediaIndex.folderVideoUris(bucketId)
            runCatching {
                vm.mediaIndex.buildDeleteRequest(uris)?.let {
                    intentSenderLauncher.launch(IntentSenderRequest.Builder(it.intentSender).build())
                }
            }.onFailure { vm.notifyUser("Could not delete this folder. It may have too many files.") }
        }
    }

    fun requestRenameVideo(video: VideoItem, newName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pi = vm.mediaIndex.buildWriteRequest(listOf(Uri.parse(video.contentUri)))
            if (pi != null) {
                pendingRename = video to newName
                intentSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                return
            }
        }
        vm.renameVideoFile(video, newName)
    }

    fun requestTrash(video: VideoItem) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pi = vm.mediaIndex.buildTrashRequest(listOf(Uri.parse(video.contentUri)), trashed = true)
            if (pi != null) {
                intentSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                return
            }
        }
        vm.stageFallbackTrash(video)
    }

    fun requestBatchTrash(items: List<VideoItem>) {
        if (items.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pi = vm.mediaIndex.buildTrashRequest(items.map { Uri.parse(it.contentUri) }, trashed = true)
            if (pi != null) {
                intentSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                selectedVideoUris = emptySet()
                return
            }
        }
        items.forEach { vm.stageFallbackTrash(it) }
        selectedVideoUris = emptySet()
    }

    fun hideToVault(video: VideoItem) {
        vm.importToVault(video) { originalUri ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val pi = vm.mediaIndex.buildDeleteRequest(listOf(originalUri))
                if (pi != null) intentSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            } else {
                vm.notifyUser("Encrypted copy saved in Vault. On Android 7–10, remove the original manually via your file manager/SAF if desired.")
            }
        }
    }

    fun shareVideo(video: VideoItem) {
        runCatching {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = video.mimeType.ifBlank { "video/*" }
                putExtra(Intent.EXTRA_STREAM, Uri.parse(video.contentUri))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(send, "Share video"))
        }
    }

    // Music binds its own controller so it never has to go through the video player.
    var audioController by remember { mutableStateOf<MediaController?>(null) }
    DisposableEffect(Unit) { onDispose { audioController?.release() } }

    fun playAudioQueue(entries: List<QueueEntry>, startIndex: Int) {
        if (entries.getOrNull(startIndex) == null) return
        PlaybackQueue.setQueue(entries, startIndex)

        fun start() {
            val p = PlaybackService.activePlayer
            if (p == null) {
                vm.notifyUser("Could not start the music player. Try again.")
                return
            }
            val artByUri = audioTracks.associate { it.contentUri to Uri.parse(it.albumArtUri) }
            val mediaItems = entries.map { e ->
                MediaItem.Builder().setUri(Uri.parse(e.uri)).setMediaMetadata(MediaMetadata.Builder().setTitle(e.title).setArtist(e.artist).setArtworkUri(artByUri[e.uri]).build()).build()
            }
            p.setMediaItems(mediaItems, startIndex, 0L)
            p.prepare()
            p.play()
            nav.navigate("audio_player") { launchSingleTop = true }
        }

        if (audioController != null && PlaybackService.activePlayer != null) {
            start()
            return
        }
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            audioController?.release()
            audioController = runCatching { future.get() }.getOrNull()
            start()
        }, ContextCompat.getMainExecutor(context))
    }

    if (showBatchPlaylistPicker) {
        val chosenVideos = videos.filter { it.contentUri in selectedVideoUris }
        HdAlertDialog(
            onDismissRequest = { showBatchPlaylistPicker = false },
            title = { Text("Add ${chosenVideos.size} to playlist") },
            text = {
                if (videoPlaylists.isEmpty()) {
                    Text("Create a video playlist first in Lists.")
                } else {
                    Column {
                        videoPlaylists.forEach { pl ->
                            TextButton(
                                onClick = {
                                    vm.addVideosToPlaylist(pl.id, chosenVideos)
                                    selectedVideoUris = emptySet()
                                    showBatchPlaylistPicker = false
                                },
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
            confirmButton = { TextButton(onClick = { showBatchPlaylistPicker = false }) { Text("Close") } },
        )
    }

    var showCastIntro by remember { mutableStateOf(false) }
    val openCast: () -> Unit = { showCastIntro = true }
    if (showCastIntro) CastIntroDialog { showCastIntro = false }
    val startDest = if (prefs.onboardingCompleted) "home" else "onboarding"
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchVisible by remember { mutableStateOf(initialWidgetAction == WIDGET_ACTION_SEARCH) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var musicSubTab by remember { mutableIntStateOf(0) }
    var confirmClearHistory by remember { mutableStateOf(false) }
    // The All Videos search box is always shown; drop its query on leaving that tab.
    LaunchedEffect(selectedTab) { if (selectedTab != 1 && !searchVisible) vm.setSearchQuery("") }
    var activeFolderBucket by remember { mutableStateOf<Pair<String, String>?>(null) }
    val scaffoldContainer = if (hasCustomBg) Color.Transparent else MaterialTheme.colorScheme.background
    val topBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = if (hasCustomBg) MaterialTheme.colorScheme.surface.copy(alpha = 0.72f) else MaterialTheme.colorScheme.background,
    )

    LaunchedEffect(prefs.onboardingCompleted) {
        if (prefs.onboardingCompleted) {
            vm.refreshLibrary()
            vm.refreshAudioLibrary()
        }
    }
    // Re-check the library when the app comes back, e.g. after deleting files elsewhere.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refreshIfReady()
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(initialWidgetAction, history) {
        if (initialWidgetAction == WIDGET_ACTION_RESUME && history.isNotEmpty()) {
            val h = history.first()
            launchSingleVideo(h.contentUri, h.displayName)
        }
    }

    val pagerState = rememberPagerState(initialPage = selectedTab) { 5 }
    // targetPage, not currentPage: a jump across tabs must not select every tab it passes.
    LaunchedEffect(pagerState.targetPage) {
        if (selectedTab != pagerState.targetPage) {
            selectedTab = pagerState.targetPage
            if (selectedTab != 1) selectedVideoUris = emptySet()
        }
    }
    fun selectTab(idx: Int) {
        selectedTab = idx
        if (idx != 1) selectedVideoUris = emptySet()
        pagerScope.launch {
            if (reduceMotion) pagerState.scrollToPage(idx)
            else pagerState.animateScrollToPage(idx, animationSpec = tween(260, easing = HdMotion.iosEasing))
        }
    }
    LaunchedEffect(initialWidgetAction) {
        if (initialWidgetAction == WIDGET_ACTION_MUSIC) selectTab(2)
        if (initialWidgetAction == WIDGET_ACTION_PLAYLIST) selectTab(3)
    }

    // iOS-style opaque full-width push/pop with -30% parallax and NO fade ghosting.
    // Predictive back is off in the manifest so every back press or swipe plays the full pop.
    NavHost(
        navController = nav,
        startDestination = startDest,
        modifier = if (hasCustomBg) Modifier else Modifier.background(MaterialTheme.colorScheme.background),
        enterTransition = {
            slideInHorizontally(HdMotion.navTween(reduceMotion, HdMotion.PushMs)) { it }
        },
        exitTransition = {
            slideOutHorizontally(HdMotion.navTween(reduceMotion, HdMotion.PushMs)) { (-it * 0.30f).toInt() } +
                fadeOut(HdMotion.fadeTween(reduceMotion, HdMotion.PushMs), targetAlpha = 0.78f)
        },
        popEnterTransition = {
            slideInHorizontally(HdMotion.navTween(reduceMotion, HdMotion.PushMs)) { (-it * 0.30f).toInt() } +
                fadeIn(HdMotion.fadeTween(reduceMotion, HdMotion.PushMs), initialAlpha = 0.78f)
        },
        popExitTransition = {
            slideOutHorizontally(HdMotion.navTween(reduceMotion, HdMotion.PushMs)) { it }
        },
    ) {
        composable("onboarding") {
            OnboardingScreen(
                onGrantCompleted = {
                    vm.completeOnboarding()
                    nav.navigate("home") { popUpTo("onboarding") { inclusive = true } }
                },
                onAddSafFolder = { vm.addSafFolder(it) },
            )
        }

        composable("home") {
            var overflowOpen by remember { mutableStateOf(false) }
            var menuOpen by remember { mutableStateOf(false) }
            val historyMap = remember(history) { history.associateBy { it.contentUri } }
            val sortField = runCatching { SortField.valueOf(prefs.sortField) }.getOrDefault(SortField.DATE)
            val inSelection = selectedTab == 1 && selectedVideoUris.isNotEmpty()
            BackHandler(enabled = searchVisible || inSelection || selectedTab != 0) {
                when {
                    searchVisible -> { searchVisible = false; vm.setSearchQuery("") }
                    inSelection -> selectedVideoUris = emptySet()
                    selectedTab != 0 -> selectTab(0)
                }
            }

            val glassSource = rememberGlassSource()
            ContentBackdropSampler(glassSource, MaterialTheme.colorScheme.background)
            Scaffold(
                containerColor = scaffoldContainer,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        if (inSelection) {
                            TopAppBar(
                                colors = topBarColors,
                                navigationIcon = {
                                    TextButton(onClick = { selectedVideoUris = emptySet() }) { Text("Cancel") }
                                },
                                title = { Text("${selectedVideoUris.size} Selected", fontWeight = FontWeight.Bold) },
                                actions = {
                                    TextButton(onClick = {
                                        selectedVideoUris = if (selectedVideoUris.size == videos.size) emptySet()
                                        else videos.map { it.contentUri }.toSet()
                                    }) { Text("Select all") }
                                },
                            )
                        } else {
                            val tabActions: @Composable RowScope.() -> Unit = {
                                    when (selectedTab) {
                                        0 -> CircleAction(Icons.Rounded.Search, "Search") { searchVisible = !searchVisible }
                                        1 -> if (videos.isNotEmpty()) {
                                            PillAction("Select") { selectedVideoUris = setOf(videos.first().contentUri) }
                                        }
                                        2 -> CircleAction(Icons.Rounded.Search, "Search") { searchVisible = !searchVisible }
                                        3 -> CircleAction(Icons.Rounded.Add, "Create playlist") { showCreatePlaylist = true }
                                        else -> if (history.isNotEmpty()) PillAction("Clear") { confirmClearHistory = true }
                                    }
                                    Box {
                                        if (selectedTab == 0) {
                                            CircleAction(Icons.Rounded.Settings, "Menu") { menuOpen = true }
                                        } else if (selectedTab == 2) {
                                            CircleAction(Icons.Rounded.MoreHoriz, "Menu") { menuOpen = true }
                                        } else {
                                            IconButton(onClick = { menuOpen = true }) { Icon(Icons.Rounded.MoreHoriz, contentDescription = "Menu") }
                                        }
                                        HdDropdownMenu(
                                            expanded = menuOpen,
                                            onDismissRequest = { menuOpen = false },
                                        ) {
                                            if (selectedTab == 2) {
                                                DropdownMenuItem(
                                                    text = { Text("Play all") },
                                                    leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                                                    onClick = {
                                                        menuOpen = false
                                                        if (audioTracks.isNotEmpty()) playAudioQueue(audioTracks.map { QueueEntry(it.contentUri, it.title, it.artist, isAudio = true) }, 0)
                                                    },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Folders") },
                                                    leadingIcon = { Icon(Icons.Rounded.Folder, contentDescription = null) },
                                                    onClick = { menuOpen = false; musicSubTab = 1 },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Music playlists") },
                                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, contentDescription = null) },
                                                    onClick = { menuOpen = false; musicSubTab = 4 },
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Cast") },
                                                    leadingIcon = { Icon(Icons.Rounded.Cast, contentDescription = null) },
                                                    onClick = { menuOpen = false; openCast() },
                                                )
                                            }
                                            if (selectedTab == 1 && videos.isNotEmpty()) {
                                                DropdownMenuItem(
                                                    text = { Text("Select") },
                                                    leadingIcon = { Icon(Icons.Rounded.SelectAll, contentDescription = null) },
                                                    onClick = { menuOpen = false; selectedVideoUris = setOf(videos.first().contentUri) },
                                                )
                                            }
                                            if (DirectMediaDownloader.isSupported) {
                                                DropdownMenuItem(
                                                    text = { Text("Network Stream") },
                                                    leadingIcon = { Icon(Icons.Rounded.Language, contentDescription = null) },
                                                    onClick = { menuOpen = false; nav.navigate("network_stream") },
                                                )
                                            }
                                            DropdownMenuItem(
                                                text = { Text("Theme") },
                                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                                onClick = { menuOpen = false; nav.navigate("settings") },
                                            )
                                            DropdownMenuItem(
                                                text = { Text(when (prefs.layoutMode) { "GRID" -> "Full title view"; "FULL_TITLE" -> "List view"; else -> "Grid view" }) },
                                                leadingIcon = {
                                                    Icon(
                                                        when (prefs.layoutMode) {
                                                            "GRID" -> Icons.Rounded.ViewAgenda
                                                            "FULL_TITLE" -> Icons.AutoMirrored.Rounded.ViewList
                                                            else -> Icons.Rounded.GridView
                                                        },
                                                        contentDescription = null,
                                                    )
                                                },
                                                onClick = {
                                                    menuOpen = false
                                                    val next = when (prefs.layoutMode) { "LIST" -> "GRID"; "GRID" -> "FULL_TITLE"; else -> "LIST" }
                                                    vm.setLayout(next)
                                                    vm.notifyUser(when (next) { "GRID" -> "Grid View"; "FULL_TITLE" -> "Full Title View"; else -> "List View" })
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Refresh") },
                                                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                                                onClick = { menuOpen = false; vm.refreshLibrary(); vm.refreshAudioLibrary() },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Equalizer") },
                                                leadingIcon = { Icon(Icons.Rounded.Equalizer, contentDescription = null) },
                                                onClick = { menuOpen = false; nav.navigate("equalizer") },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Tools") },
                                                leadingIcon = { Icon(Icons.Rounded.Build, contentDescription = null) },
                                                onClick = { menuOpen = false; nav.navigate("tools") },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Vault") },
                                                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                                                onClick = { menuOpen = false; nav.navigate("vault") },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Widgets") },
                                                leadingIcon = { Icon(Icons.Rounded.Widgets, contentDescription = null) },
                                                onClick = { menuOpen = false; nav.navigate("widgets") },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Settings") },
                                                leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                                onClick = { menuOpen = false; nav.navigate("settings") },
                                            )
                                        }
                                    }
                            }
                            if (selectedTab == 1) {
                                HdNavBar(
                                    colors = topBarColors,
                                    title = { Text("All Videos") },
                                    navigationIcon = { CircleAction(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back") { selectTab(0) } },
                                    actions = tabActions,
                                )
                            } else {
                                TopAppBar(
                                    colors = topBarColors,
                                    title = {
                                        Text(
                                            when (selectedTab) { 0 -> "Video"; 2 -> "Music"; 3 -> "Playlist"; else -> "History" },
                                            style = MaterialTheme.typography.displaySmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    },
                                    actions = tabActions,
                                )
                            }
                            if (overflowOpen) {
                                HdBottomSheet(
                                    onDismissRequest = { overflowOpen = false },
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp).padding(bottom = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                                            Image(painter = painterResource(R.drawable.ic_brand_hero), contentDescription = "HD Player", modifier = Modifier.size(34.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("HD Player", style = MaterialTheme.typography.titleMedium)
                                                Text("Ad-free · Offline-first cinema hub", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            TextButton(onClick = { overflowOpen = false; nav.navigate("about") }) {
                                                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("About")
                                            }
                                        }
                                        HorizontalDivider(thickness = 0.6.dp, color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 4.dp))
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            ColorfulActionTile(Icons.Rounded.Palette, "Themes", Color(0xFFA855F7), Modifier.weight(1f)) { overflowOpen = false; nav.navigate("settings") }
                                            ColorfulActionTile(Icons.Rounded.Build, "Tools", Color(0xFF3B82F6), Modifier.weight(1f)) { overflowOpen = false; nav.navigate("tools") }
                                            ColorfulActionTile(Icons.Rounded.Lock, "Vault", Color(0xFF14B8A6), Modifier.weight(1f)) { overflowOpen = false; nav.navigate("vault") }
                                            ColorfulActionTile(Icons.Rounded.Delete, "Trash", Color(0xFFEF4444), Modifier.weight(1f)) { overflowOpen = false; nav.navigate("trash") }
                                        }
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            ColorfulActionTile(Icons.Rounded.Equalizer, "Equalizer", Color(0xFFEC4899), Modifier.weight(1f)) { overflowOpen = false; nav.navigate("equalizer") }
                                            ColorfulActionTile(Icons.Rounded.Refresh, "Refresh", Color(0xFF10B981), Modifier.weight(1f)) { overflowOpen = false; vm.refreshLibrary(); vm.refreshAudioLibrary() }
                                            ColorfulActionTile(Icons.Rounded.Settings, "Settings", Color(0xFF6366F1), Modifier.weight(1f)) { overflowOpen = false; nav.navigate("settings") }
                                            if (selectedTab == 1 && videos.isNotEmpty()) {
                                                ColorfulActionTile(Icons.Rounded.SelectAll, "Select", Color(0xFF06B6D4), Modifier.weight(1f)) { overflowOpen = false; selectedVideoUris = setOf(videos.first().contentUri) }
                                            } else {
                                                ColorfulActionTile(Icons.AutoMirrored.Rounded.HelpOutline, "Help", Color(0xFFF59E0B), Modifier.weight(1f)) { overflowOpen = false; nav.navigate("help") }
                                            }
                                        }
                                        if (selectedTab == 1 && videos.isNotEmpty()) {
                                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                                            TextButton(
                                                onClick = { overflowOpen = false; nav.navigate("help") },
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Help & FAQ")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(visible = (searchVisible || selectedTab == 1) && !inSelection) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { vm.setSearchQuery(it) },
                                placeholder = { Text(if (selectedTab == 1) "Search videos" else "Search videos, music or folders") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty() || selectedTab != 1) {
                                        IconButton(onClick = { if (searchQuery.isNotEmpty()) vm.setSearchQuery("") else searchVisible = false }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                    }
                },
                bottomBar = {
                    Column {
                        MiniBarHost(
                            onOpenAudio = { nav.navigate("audio_player") },
                            onOpenVideo = { uri, title -> launchSingleVideo(uri, title) },
                        )
                        if (inSelection) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                                    .clip(RoundedCornerShape(28.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                SelectionAction(Icons.Rounded.PlayArrow, "Play") {
                                    val chosen = videos.filter { it.contentUri in selectedVideoUris }
                                    if (chosen.isNotEmpty()) {
                                        launchPlayerQueue(chosen.map { QueueEntry(it.contentUri, it.displayName) }, 0)
                                    }
                                    selectedVideoUris = emptySet()
                                }
                                SelectionAction(Icons.AutoMirrored.Rounded.PlaylistPlay, "Playlist") { showBatchPlaylistPicker = true }
                                SelectionAction(Icons.Rounded.Lock, "Vault") {
                                    videos.filter { it.contentUri in selectedVideoUris }.forEach { hideToVault(it) }
                                    selectedVideoUris = emptySet()
                                }
                                SelectionAction(Icons.Rounded.Delete, "Trash", MaterialTheme.colorScheme.error) {
                                    requestBatchTrash(videos.filter { it.contentUri in selectedVideoUris })
                                }
                            }
                        } else {
                            SleekBottomTabBar(
                                items = listOf(
                                    SleekTabItem("Video", Icons.Rounded.VideoLibrary),
                                    SleekTabItem("Music", Icons.Rounded.MusicNote),
                                    SleekTabItem("Playlist", Icons.AutoMirrored.Rounded.PlaylistPlay),
                                ),
                                selectedIndex = when (selectedTab) { 0, 1, 4 -> 0; 2 -> 1; else -> 2 },
                                onSelect = { idx -> selectTab(when (idx) { 0 -> 0; 1 -> 2; else -> 3 }) },
                                containerColor = if (hasCustomBg) MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f) else MaterialTheme.colorScheme.surfaceContainer,
                                accentColor = MaterialTheme.colorScheme.primary,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                hapticsEnabled = prefs.hapticFeedback,
                                glassSource = glassSource,
                            )
                        }
                    }
                },
            ) { padding ->
                // Lists scroll behind the glass bar; each tab reserves this much space at its end.
                SideEffect { GlassInsets.bottom = padding.calculateBottomPadding() }
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.padding(top = padding.calculateTopPadding()).fillMaxSize().glassSource(glassSource),
                ) { tabIdx ->
                    Box(Modifier.fillMaxSize().pagerDepth(pagerState, tabIdx).rubberBand()) {
                    when (tabIdx) {
                        0 -> {
                            val recentAddedCount = remember(videos) {
                                val cutoff = (System.currentTimeMillis() / 1000L) - (7L * 86_400L)
                                videos.count { it.dateModifiedSec >= cutoff }
                            }
                            val recentHistory = remember(history) { history.take(10) }
                            FoldersTabContent(
                                folders = folders,
                                recentHistory = recentHistory,
                                recentAddedCount = recentAddedCount,
                                isLoading = isRefreshing,
                                onResumeRecent = { h -> launchSingleVideo(h.contentUri, h.displayName) },
                                onOpenRecentFolder = { activeFolderBucket = "__RECENT__" to "Recent"; nav.navigate("folder") },
                                onOpenHistory = { selectTab(4) },
                                onOpenTrash = { nav.navigate("trash") },
                                onOpenAllVideos = { selectTab(1) },
                                onOpenVault = { nav.navigate("vault") },
                                onOpenTools = { nav.navigate("tools") },
                                onOpenNetworkStream = { nav.navigate("network_stream") },
                                onOpenDownloader = { nav.navigate("downloader") },
                                onOpenStatusSaver = { nav.navigate("status_saver") },
                                onOpenCast = openCast,
                                showNetworkTools = DirectMediaDownloader.isSupported,
                                onOpenFolder = { f -> activeFolderBucket = f.bucketId to f.folderName; nav.navigate("folder") },
                                onPlayFolder = { f ->
                                    val scoped = videos.filter { it.bucketId == f.bucketId }
                                    if (scoped.isNotEmpty()) {
                                        launchPlayerQueue(scoped.map { QueueEntry(it.contentUri, it.displayName) }, 0)
                                    }
                                },
                                onHideFolder = { f -> vm.hideFolder(f.bucketId, f.folderName) },
                                onDeleteFolder = { f -> requestDeleteFolder(f.bucketId) },
                                onAddSafFolder = { vm.addSafFolder(it) },
                                onRefresh = { vm.refreshLibrary() },
                            )
                        }
                        1 -> VideosTabContent(
                            onLayoutSelected = { vm.setLayout(it) },
                            videos = videos,
                            isLoading = isRefreshing,
                            historyMap = historyMap,
                            layoutMode = prefs.layoutMode,
                            sortField = sortField,
                            sortAscending = prefs.sortAscending,
                            playlists = videoPlaylists,
                            selectedUris = selectedVideoUris,
                            onSelectionChanged = { selectedVideoUris = it },
                            onPlayVideo = { v ->
                                val queue = videos.map { QueueEntry(it.contentUri, it.displayName) }
                                launchPlayerQueue(queue, videos.indexOfFirst { it.contentUri == v.contentUri }.coerceAtLeast(0))
                            },
                            onToggleFavorite = { vm.toggleFavorite(it) },
                            onSortSelected = { f -> vm.setSort(f, if (f == sortField) !prefs.sortAscending else true) },
                            onAddToPlaylist = { id, v -> vm.addToPlaylist(id, v) },
                            onPlayNext = { v ->
                                PlaybackQueue.enqueueNext(QueueEntry(v.contentUri, v.displayName))
                                vm.notifyUser("Queued '${v.displayName}' to play next.")
                            },
                            onAddToQueue = { v ->
                                PlaybackQueue.enqueueEnd(QueueEntry(v.contentUri, v.displayName))
                                vm.notifyUser("Added '${v.displayName}' to queue.")
                            },
                            onShareVideo = { shareVideo(it) },
                            onRenameVideo = { v, newName -> requestRenameVideo(v, newName) },
                            onHideToVault = { hideToVault(it) },
                            onMoveToTrash = { requestTrash(it) },
                            onRefresh = { vm.refreshLibrary() },
                        )
                        2 -> MusicTabContent(
                            subTab = musicSubTab,
                            onSubTabChange = { musicSubTab = it },
                            tracks = audioTracks,
                            isRefreshing = isAudioRefreshing,
                            folderMap = audioFolders,
                            audioPlaylists = audioPlaylists,
                            onPlayTrack = { track, all ->
                                val queue = all.map { QueueEntry(it.contentUri, it.title, it.artist, isAudio = true) }
                                playAudioQueue(queue, all.indexOfFirst { it.contentUri == track.contentUri }.coerceAtLeast(0))
                            },
                            onCreateAudioPlaylist = { vm.createPlaylist(it, mediaType = "AUDIO") },
                            onAddTrackToPlaylist = { plId, track -> vm.addAudioToPlaylist(plId, track) },
                            onOpenPlaylist = { nav.navigate("playlist/${it.id}") },
                            onDeletePlaylist = { vm.deletePlaylist(it) },
                            onRefreshAudio = { vm.refreshAudioLibrary() },
                        )
                        3 -> PlaylistsTabContent(
                            covers = remember(vm) { vm.observeAllPlaylistEntries() }
                                .collectAsState(initial = emptyList()).value
                                .let { entries -> remember(entries) { entries.groupBy({ it.playlistId }, { it.contentUri }) } },
                            favoriteCovers = remember(favorites) { favorites.map { it.contentUri } },
                            showCreate = showCreatePlaylist,
                            onShowCreateChange = { showCreatePlaylist = it },
                            playlists = videoPlaylists,
                            favoritesCount = favorites.size,
                            onCreatePlaylist = { vm.createPlaylist(it, mediaType = "VIDEO") },
                            onOpenPlaylist = { nav.navigate("playlist/${it.id}") },
                            onOpenFavorites = { activeFolderBucket = "__FAV__" to "Favorites"; nav.navigate("folder") },
                        )
                        4 -> HistoryTabContent(
                            history = history,
                            onResume = { h -> launchSingleVideo(h.contentUri, h.displayName) },
                            onRemove = { vm.removeHistoryEntry(it) },
                            onClearAll = { vm.clearHistory() },
                            confirmClear = confirmClearHistory,
                            onConfirmClearChange = { confirmClearHistory = it },
                        )
                    }
                    }
                }
            }
        }

        composable("folder") {
            val (bucketId, folderName) = activeFolderBucket ?: ("" to "Folder")
            val scopedVideos = when (bucketId) {
                "__FAV__" -> favorites
                "__RECENT__" -> {
                    val cutoff = (System.currentTimeMillis() / 1000L) - (7L * 86_400L)
                    videos.filter { it.dateModifiedSec >= cutoff }.ifEmpty { videos.take(20) }
                }
                else -> videos.filter { it.bucketId == bucketId }
            }
            val historyMap = remember(history) { history.associateBy { it.contentUri } }
            val sortField = runCatching { SortField.valueOf(prefs.sortField) }.getOrDefault(SortField.DATE)
            Scaffold(
                containerColor = scaffoldContainer,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    HdNavBar(
                        colors = topBarColors,
                        title = { Text(folderName) },
                        navigationIcon = { IconButton(onClick = { nav.popBackStack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back") } },
                    )
                }
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    VideosTabContent(
                        videos = scopedVideos,
                        historyMap = historyMap,
                        layoutMode = prefs.layoutMode,
                        sortField = sortField,
                        sortAscending = prefs.sortAscending,
                        playlists = videoPlaylists,
                        onPlayVideo = { v ->
                            val queue = scopedVideos.map { QueueEntry(it.contentUri, it.displayName) }
                            launchPlayerQueue(queue, scopedVideos.indexOfFirst { it.contentUri == v.contentUri }.coerceAtLeast(0))
                        },
                        onToggleFavorite = { vm.toggleFavorite(it) },
                        onSortSelected = { f -> vm.setSort(f, if (f == sortField) !prefs.sortAscending else true) },
                        onAddToPlaylist = { id, v -> vm.addToPlaylist(id, v) },
                        onShareVideo = { shareVideo(it) },
                        onRenameVideo = { v, newName -> requestRenameVideo(v, newName) },
                        onHideToVault = { hideToVault(it) },
                        onMoveToTrash = { requestTrash(it) },
                        onRefresh = { vm.refreshLibrary() },
                        onLayoutSelected = { vm.setLayout(it) },
                    )
                }
            }
        }

        composable("playlist/{id}") { backStack ->
            val id = backStack.arguments?.getString("id")?.toLongOrNull() ?: return@composable
            val plEntries by vm.observePlaylistEntries(id).collectAsState(initial = emptyList())
            val plObj = playlists.firstOrNull { it.id == id }
            val title = plObj?.name ?: "Playlist"
            val isAudioPlaylist = plObj?.mediaType == "AUDIO"
            val indexed by vm.rawVideos.collectAsState()
            PlaylistDetailScreen(
                videoInfo = remember(indexed) { indexed.associateBy { it.contentUri } },
                isAudio = isAudioPlaylist,
                title = title,
                entries = plEntries,
                onBack = { nav.popBackStack() },
                onPlayEntry = { entry ->
                    val queue = plEntries.map { QueueEntry(it.contentUri, it.displayName, isAudio = isAudioPlaylist) }
                    val idx = plEntries.indexOfFirst { it.contentUri == entry.contentUri }.coerceAtLeast(0)
                    if (isAudioPlaylist) playAudioQueue(queue, idx) else launchPlayerQueue(queue, idx)
                },
                onRenamePlaylist = { vm.renamePlaylist(id, it) },
                onDeletePlaylist = { vm.deletePlaylist(id); nav.popBackStack() },
                onRemoveEntry = { vm.removeFromPlaylist(id, it) },
                onMoveEntry = { from, to -> vm.movePlaylistEntry(id, plEntries, from, to) },
            )
        }

        composable("audio_player") {
            AudioPlayerScreen(
                durations = remember(audioTracks) { audioTracks.associate { it.contentUri to it.durationMs } },
                onBack = { nav.popBackStack() },
                onOpenEqualizer = { nav.navigate("equalizer") },
                onSwitchTrack = { newIdx ->
                    PlaybackQueue.moveTo(newIdx) ?: return@AudioPlayerScreen
                    PlaybackService.activePlayer?.let { p ->
                        p.seekTo(newIdx.coerceIn(0, (p.mediaItemCount - 1).coerceAtLeast(0)), 0L)
                        p.play()
                    }
                },
            )
        }

        composable("tools") {
            ToolsHubScreen(
                networkEnabled = DirectMediaDownloader.isSupported,
                onOpenCleaner = { nav.navigate("cleaner") },
                onOpenStatusSaver = { nav.navigate("status_saver") },
                onOpenNetworkStream = { nav.navigate("network_stream") },
                onOpenDownloader = { nav.navigate("downloader") },
                onPickUsbSaf = { usbSafLauncher.launch(null) },
                onOpenHelp = { nav.navigate("help") },
                onOpenCast = openCast,
                onBack = { nav.popBackStack() },
            )
        }

        composable("cleaner") {
            val historyMap = remember(history) { history.associateBy { it.contentUri } }
            DuplicateCleanerScreen(
                videos = videos,
                historyMap = historyMap,
                duplicateGroups = duplicateGroups,
                isScanning = cleanerScanning,
                onScan = { vm.scanDuplicates() },
                onDeleteVideo = { requestDeleteVideo(it) },
                onPlayVideo = { launchSingleVideo(it.contentUri, it.displayName) },
                onBack = { nav.popBackStack() },
            )
        }

        composable("status_saver") {
            StatusSaverScreen(
                items = statusItems,
                onPickFolder = { vm.loadStatusFolder(it) },
                onSaveItem = { vm.saveStatusItem(it) },
                onPreviewVideo = { launchSingleVideo(it.uriString, it.name) },
                onBack = { nav.popBackStack() },
            )
        }

        composable("network_stream") {
            val streamHistory = remember(prefs.streamHistoryRaw) {
                prefs.streamHistoryRaw.lines().filter { it.isNotBlank() }
            }
            NetworkStreamScreen(
                history = streamHistory,
                onClearHistory = { vm.clearStreamHistory() },
                onPlayUrl = { url ->
                    vm.recordStreamHistory(url)
                    launchSingleVideo(url, url.substringAfterLast('/').ifBlank { "Network stream" })
                },
                onBack = { nav.popBackStack() },
            )
        }

        composable("downloader") {
            DirectDownloaderScreen(
                onNotify = { vm.notifyUser(it) },
                onBack = { nav.popBackStack() },
            )
        }

        composable("widgets") { WidgetsScreen(onBack = { nav.popBackStack() }) }
        composable("help") { HelpFaqScreen(onBack = { nav.popBackStack() }) }

        composable("equalizer") {
            EqualizerScreen(
                snapshot = eqSnapshot,
                presets = eqPresets,
                activePresetId = prefs.eqActivePresetId,
                onBack = { nav.popBackStack() },
                onRefresh = { vm.refreshEqSnapshot() },
                onToggleEnabled = { vm.setEqEnabled(it) },
                onSelectPreset = { vm.applyEqPreset(it) },
                onCreatePreset = { vm.createCustomEqPreset(it) },
                onRenamePreset = { id, newName -> vm.renameCustomEqPreset(id, newName) },
                onDeletePreset = { vm.deleteCustomEqPreset(it) },
                onBandChanged = { idx, lvl -> vm.setEqBand(idx, lvl) },
                onBassChanged = { vm.setBassBoost(it) },
                onLoudnessChanged = { vm.setLoudness(it) },
                onVirtualizerChanged = { vm.setVirtualizer(it) },
                onReverbChanged = { vm.setReverbPreset(it) },
            )
        }

        composable("vault") {
            PrivateVaultScreen(
                unlocked = vaultUnlocked,
                pinStore = vm.vaultPinStore,
                entries = vaultEntries,
                onUnlocked = { vm.unlockVault() },
                onLock = { vm.lockVault() },
                onPlayVaultEntry = { entry ->
                    launchSingleVideo(vm.vaultStorage.buildVaultUri(entry.id).toString(), entry.originalDisplayName, isVault = true)
                },
                onRestoreVaultEntry = { vm.restoreVaultEntry(it) },
                onDeleteVaultEntry = { vm.deleteVaultEntry(it) },
                onBack = { nav.popBackStack() },
            )
        }

        composable("trash") {
            TrashScreen(
                api30Items = trashedApi30,
                fallbackItems = trashFallback,
                onRestoreApi30 = { uri ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val pi = vm.mediaIndex.buildTrashRequest(listOf(uri), trashed = false)
                        if (pi != null) intentSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                    }
                },
                onDeleteApi30 = { uri ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val pi = vm.mediaIndex.buildDeleteRequest(listOf(uri))
                        if (pi != null) askThenDelete { intentSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build()) }
                    }
                },
                onRestoreFallback = { vm.restoreFallbackTrash(it) },
                onDeleteFallback = { vm.deleteFallbackTrash(it) },
                onEmptyAllTrash = {
                    vm.emptyFallbackTrash()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && trashedApi30.isNotEmpty()) {
                        val pi = vm.mediaIndex.buildDeleteRequest(trashedApi30.map { Uri.parse(it.contentUri) })
                        if (pi != null) intentSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
                    }
                },
                onBack = { nav.popBackStack() },
            )
        }

        composable("settings") {
            SettingsScreen(
                prefs = prefs,
                updaterAvailable = vm.updateChecker.isSupported,
                onThemeChanged = { vm.setTheme(it) },
                onGraphicsChanged = { vm.setGraphicsMode(it) },
                onPickCustomBg = { vm.setCustomBackgroundFromUri(it) },
                onCustomBgDimChanged = { vm.setCustomBgDim(it) },
                onCustomBgBlurChanged = { vm.setCustomBgBlur(it) },
                onClearCustomBg = { vm.clearCustomBackground() },
                onShowNomediaChanged = { vm.setShowHiddenNomedia(it) },
                onMinDurationChanged = { vm.setMinVideoDurationMs(it) },
                onUnhideFolder = { vm.unhideFolder(it) },
                onOpenPlaybackSettings = { nav.navigate("settings/playback") },
                onOpenSubtitleSettings = { nav.navigate("settings/subtitles") },
                onOpenEqualizer = { nav.navigate("equalizer") },
                onOpenAi = { nav.navigate("settings/ai") },
                onOpenVault = { nav.navigate("vault") },
                onOpenTrash = { nav.navigate("trash") },
                onOpenUpdates = { nav.navigate("updates") },
                onOpenAbout = { nav.navigate("about") },
                onBack = { nav.popBackStack() },
            )
        }

        composable("settings/playback") {
            PlaybackSettingsScreen(
                prefs = prefs,
                onBack = { nav.popBackStack() },
                onAutoplayChanged = { vm.setAutoplayNext(it) },
                onMatchFrameRateChanged = { vm.setMatchFrameRate(it) },
                onHapticChanged = { vm.setHapticFeedback(it) },
                onGlassControlsChanged = { vm.setGlassControls(it) },
                onPauseHistoryChanged = { vm.setPauseHistory(it) },
                onResumeModeChanged = { vm.setResumeMode(it) },
                onRememberRatioChanged = { vm.setRememberRatio(it) },
                onRememberBrightnessChanged = { vm.setRememberBrightness(it) },
                onGestureFlagsChanged = { b, v, s, dt, lp, pz -> vm.setGestureFlags(b, v, s, dt, lp, pz) },
                onDoubleTapSeekChanged = { vm.setDoubleTapSeekSec(it) },
                onLongPressSpeedChanged = { vm.setLongPressSpeed(it) },
                onDecoderModeChanged = { vm.setDecoderMode(it) },
                onDefaultSpeedChanged = { vm.setDefaultSpeed(it) },
                onDefaultRatioChanged = { vm.setDefaultRatio(it) },
                onQuickButtonsChanged = { vm.setPlayerQuickButtons(it) },
            )
        }

        composable("settings/subtitles") {
            SubtitleSettingsScreen(
                prefs = prefs,
                onBack = { nav.popBackStack() },
                onSave = { sizeSp, bgAlpha, encoding, fgColor, marginDp ->
                    vm.saveSubtitleDefaults(sizeSp, bgAlpha, encoding, fgColor, marginDp)
                },
            )
        }

        composable("settings/ai") { com.hdplayer.app.ai.AiSettingsScreen(onBack = { nav.popBackStack() }) }

        composable("about") { AboutScreen(onBack = { nav.popBackStack() }) }

        composable("updates") {
            FlavorUpdatesHost(updateChecker = vm.updateChecker, onBack = { nav.popBackStack() })
        }
    }
}

/** Isolated leaf composable: polls activePlayer every 500ms WITHOUT recomposing NavHost or video lists! */
@Composable
private fun MiniBarHost(
    onOpenAudio: () -> Unit,
    onOpenVideo: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf<String?>(null) }
    var uri by remember { mutableStateOf<String?>(null) }
    var isAudio by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        while (true) {
            val p = PlaybackService.activePlayer
            val item = p?.currentMediaItem
            if (p != null && item != null && p.playbackState != Player.STATE_IDLE) {
                uri = item.localConfiguration?.uri?.toString()
                title = item.mediaMetadata.title?.toString()
                    ?: uri?.substringAfterLast('/')?.ifBlank { "Playing" }
                    ?: "Playing"
                isAudio = PlaybackQueue.current()?.isAudio == true
                playing = p.isPlaying
                val dur = p.duration.coerceAtLeast(0L)
                progress = if (dur > 0L) (p.currentPosition.toFloat() / dur).coerceIn(0f, 1f) else 0f
            } else {
                title = null
                uri = null
            }
            delay(500L)
        }
    }

    val reduceMotion = LocalReduceMotion.current
    AnimatedVisibility(
        visible = title != null && uri != null,
        enter = slideInVertically(HdMotion.navTween(reduceMotion, HdMotion.ExitMs)) { it } + fadeIn(HdMotion.fadeTween(reduceMotion, HdMotion.ShortMs)),
        exit = slideOutVertically(HdMotion.navTween(reduceMotion, HdMotion.ShortMs)) { it } + fadeOut(HdMotion.fadeTween(reduceMotion, HdMotion.QuickMs)),
    ) {
        val art = PlaybackService.activePlayer?.currentMediaItem?.mediaMetadata?.artworkUri
        PlaybackMiniBar(
            artwork = if (isAudio) {
                { AudioArtwork(art, Modifier.fillMaxSize(), iconSize = 20.dp) }
            } else {
                null
            },
            onNext = if (isAudio) {
                { PlaybackService.activePlayer?.seekToNextMediaItem() }
            } else {
                null
            },
            title = title.orEmpty(),
            isPlaying = playing,
            progress = progress,
            onOpen = {
                if (isAudio) onOpenAudio() else uri?.let { onOpenVideo(it, title.orEmpty()) }
            },
            onTogglePlay = {
                PlaybackService.activePlayer?.let { p ->
                    if (p.isPlaying) p.pause() else p.play()
                    playing = p.isPlaying
                }
            },
            onStop = {
                PlaybackService.activePlayer?.stop()
                title = null
            },
        )
    }
}

@Composable
private fun SelectionAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 6.dp),
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}

/** Round header button, as in the design mocks. */
@Composable
private fun CircleAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 4.dp).size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PillAction(label: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.padding(end = 4.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) { Text(label) }
}
