package com.hdplayer.app

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.runtime.saveable.rememberSaveable
import com.hdplayer.app.ui.CastIntroDialog
import kotlin.math.roundToInt
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.FastForward
import com.hdplayer.core.ui.components.smokeGlass
import androidx.compose.runtime.SideEffect
import com.hdplayer.core.ui.components.rememberGlassSource
import com.hdplayer.core.ui.components.VideoBackdropSampler
import com.hdplayer.core.ui.components.PlayerGlass
import com.hdplayer.core.ui.components.HdAlertDialog
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import com.hdplayer.core.ui.components.PlayerSidePanel
import com.hdplayer.core.ui.components.PlayerPanelAction
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.ui.draw.rotate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.HighQuality
import com.hdplayer.core.ui.components.PlayerToolCircle
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Mutex
import android.util.LruCache
import android.media.MediaMetadataRetriever
import android.Manifest
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.drawable.Icon as AndroidIcon
import android.media.AudioManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.provider.MediaStore
import android.util.Rational
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistPlay
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.google.common.util.concurrent.MoreExecutors
import com.hdplayer.core.common.Formatters
import com.hdplayer.core.database.BookmarkDao
import com.hdplayer.core.database.PlaybackHistoryDao
import com.hdplayer.core.database.PlaybackHistoryEntity
import com.hdplayer.core.database.SubtitleAssociationDao
import com.hdplayer.core.database.SubtitleAssociationEntity
import com.hdplayer.core.database.VideoBookmarkEntity
import com.hdplayer.core.database.VideoCacheDao
import com.hdplayer.core.mediaindex.MediaIndexRepository
import com.hdplayer.core.player.AbRepeatBounds
import com.hdplayer.core.player.AspectRatioMode
import com.hdplayer.core.player.ContainerReport
import com.hdplayer.core.player.ContainerSeekInspector
import com.hdplayer.core.player.EqualizerController
import com.hdplayer.core.player.FileChannelSource
import com.hdplayer.core.player.FrameRateMatcher
import com.hdplayer.core.player.PlaybackDiagnostics
import com.hdplayer.core.player.PlaybackQueue
import com.hdplayer.core.player.PlaybackService
import com.hdplayer.core.player.ThumbnailExtractor
import com.hdplayer.core.player.VisualFilterMode
import com.hdplayer.core.security.VaultSessionGate
import com.hdplayer.core.preferences.PlayerPreferences
import com.hdplayer.core.preferences.PreferencesRepository
import com.hdplayer.app.ai.AiPlayerDialog
import com.hdplayer.core.subtitles.SubtitleCue
import com.hdplayer.core.subtitles.SubtitleParser
import com.hdplayer.core.ui.components.AnimatedBrightnessSunIcon
import com.hdplayer.core.ui.components.AnimatedPlayPauseIcon
import com.hdplayer.core.ui.components.AnimatedVolumeWaveIcon
import com.hdplayer.core.ui.components.CinemaBufferingArc
import com.hdplayer.core.ui.components.HdBottomSheet
import com.hdplayer.core.ui.components.MediaBadgePill
import com.hdplayer.core.ui.components.PlayerGlassChip
import com.hdplayer.core.ui.components.PlayerGlassDeck
import com.hdplayer.core.ui.components.PlayerHeroPlayButton
import com.hdplayer.core.ui.components.PlayerTopActionPill
import com.hdplayer.core.ui.components.PlayerTransportButton
import com.hdplayer.core.ui.components.SeekBarMarker
import com.hdplayer.core.ui.components.SeekRippleOverlay
import com.hdplayer.core.ui.components.SmoothSeekBar
import com.hdplayer.core.ui.components.VisualBoostSweepOverlay
import com.hdplayer.core.ui.components.pressScale
import com.hdplayer.core.ui.components.HdSwitch
import com.hdplayer.core.ui.theme.AdaptiveGraphicsEngine
import com.hdplayer.core.ui.theme.AppearanceMode
import com.hdplayer.core.ui.theme.GraphicsSetting
import com.hdplayer.core.ui.theme.HdMotion
import com.hdplayer.core.ui.theme.HdPlayerTheme
import com.hdplayer.core.ui.theme.HdSpacing
import com.hdplayer.core.ui.theme.HdTheme
import com.hdplayer.core.ui.theme.LocalReduceMotion
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * XPlayer 2.8.2 parity video player window with lag-free isolated ticker state:
 * - Exact topbar: Back, Title, Audio Track, Subtitle, Queue Drawer, 3-Dot Grid Menu
 * - Exact scrollable quick-tools pill row: Night Mode, Speed, Pop-up, BG Play, AB Repeat,
 *   Mirror, Mute, Screenshot, Rotate, Equalizer, Bookmark, Timer, Filter, Repeat
 * - Exact bottom controlbar (video center stays clear!):
 *   Bookmark-dot SeekBar + toggleable Total/-Remaining + [Lock | Prev -10 Play +10 Next | Ratio Rotate]
 * - Smooth drag seeking (preview only during drag; seeks ONCE on drag release)
 * - Side vertical Brightness/Volume bars + Center FF delta pill + Start-Over / AB-Repeat floating pills
 * - Structured 4-col grid 3-Dot Player Menu with live Brightness/Volume sliders + Play Options
 */
@AndroidEntryPoint
@OptIn(UnstableApi::class)
class PlayerActivity : ComponentActivity() {
    // Survives activity destruction so watch-progress is never lost on back/exit.
    private val historyScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)

    private val trashLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == RESULT_OK) finish()
    }

    /** Moves the playing video to the system Trash (Android 11+), then closes the player. */
    private fun requestTrashCurrent(uriString: String) {
        val uri = android.net.Uri.parse(uriString)
        if (android.os.Build.VERSION.SDK_INT >= 30 && uriString.startsWith("content://")) {
            runCatching {
                val pi = android.provider.MediaStore.createTrashRequest(contentResolver, listOf(uri), true)
                trashLauncher.launch(androidx.activity.result.IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure {
                android.widget.Toast.makeText(this, "Could not move to Trash", android.widget.Toast.LENGTH_SHORT).show()
            }
        } else {
            android.widget.Toast.makeText(this, "Delete needs Android 11+ and a library video", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    @Inject lateinit var historyDao: PlaybackHistoryDao
    @Inject lateinit var bookmarkDao: BookmarkDao
    @Inject lateinit var subtitleAssocDao: SubtitleAssociationDao
    @Inject lateinit var videoCacheDao: VideoCacheDao
    @Inject lateinit var equalizerController: EqualizerController
    @Inject lateinit var mediaIndex: MediaIndexRepository
    @Inject lateinit var preferences: PreferencesRepository

    private var mediaController: MediaController? = null
    private var inPipMode = mutableStateOf(false)
    private var pendingResumeMs = mutableStateOf<Long?>(null)
    private var autoResumedFromMs = mutableStateOf<Long?>(null)
    private var isVaultSession = false
    private var currentUriStr = mutableStateOf("")
    private var currentTitle = mutableStateOf("Video")
    private lateinit var thumbnailExtractor: ThumbnailExtractor

    private val pipReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val p = PlaybackService.activePlayer ?: return
            when (intent?.action) {
                ACTION_PIP_TOGGLE_PLAY -> {
                    if (p.isPlaying) p.pause() else p.play()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && isInPictureInPictureMode) {
                        runCatching { setPictureInPictureParams(buildPipParams()) }
                    }
                }
                ACTION_PIP_PREV -> p.seekToPreviousMediaItem()
                ACTION_PIP_NEXT -> p.seekToNextMediaItem()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()
        thumbnailExtractor = ThumbnailExtractor(applicationContext)
        if (!handleIncomingIntent(intent)) {
            finish()
            return
        }

        if (isVaultSession) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val filter = IntentFilter().apply {
                addAction(ACTION_PIP_TOGGLE_PLAY)
                addAction(ACTION_PIP_PREV)
                addAction(ACTION_PIP_NEXT)
            }
            ContextCompat.registerReceiver(this, pipReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }

        val sessionToken = SessionToken(this, ComponentName(this, PlaybackService::class.java))
        val controllerFuture = MediaController.Builder(this, sessionToken).buildAsync()
        controllerFuture.addListener({
            val controller = runCatching { controllerFuture.get() }.getOrNull() ?: return@addListener
            mediaController = controller
            startPlayback(controller)
        }, MoreExecutors.directExecutor())

        setContent {
            val prefs by preferences.preferences.collectAsState(initial = PlayerPreferences())
            val activeUri = currentUriStr.value
            val bookmarks by bookmarkDao.observeForVideo(activeUri).collectAsState(initial = emptyList())
            val isFavorite = remember(activeUri) { mutableStateOf(false) }
            LaunchedEffect(activeUri) {
                if (!isVaultSession && activeUri.isNotBlank()) {
                    isFavorite.value = videoCacheDao.getByUri(activeUri)?.isFavorite == true
                }
            }

            val graphics = GraphicsSetting.from(prefs.graphicsMode)
            // No frame monitoring here: playback keeps the level measured on the library screens.
            LaunchedEffect(Unit) { AdaptiveGraphicsEngine.init(this@PlayerActivity) }
            HdPlayerTheme(appearance = AppearanceMode.DARK, graphics = graphics) {
                PlayerScreen(
                    uriString = activeUri,
                    onDeleteCurrent = { requestTrashCurrent(activeUri) },
                    title = currentTitle.value,
                    isVault = isVaultSession,
                    isFavorite = isFavorite.value,
                    inPipMode = inPipMode.value,
                    prefs = prefs,
                    bookmarks = bookmarks,
                    pendingResumeMs = pendingResumeMs.value,
                    autoResumedFromMs = autoResumedFromMs.value,
                    equalizerController = equalizerController,
                    thumbnailExtractor = thumbnailExtractor,
                    subtitleAssocDao = subtitleAssocDao,
                    onSaveBrightness = { b ->
                        if (prefs.rememberBrightness) lifecycleScope.launch { preferences.setSavedBrightness(b) }
                    },
                    onDismissAutoResumePill = { autoResumedFromMs.value = null },
                    onStartOver = {
                        autoResumedFromMs.value = null
                        PlaybackService.activePlayer?.seekTo(0L)
                        PlaybackService.activePlayer?.play()
                    },
                    onConsumeResumePrompt = { seekToSaved ->
                        val target = pendingResumeMs.value
                        pendingResumeMs.value = null
                        if (seekToSaved && target != null) {
                            PlaybackService.activePlayer?.seekTo(target)
                        }
                        PlaybackService.activePlayer?.playWhenReady = true
                    },
                    onToggleFavorite = {
                        if (!isVaultSession && activeUri.isNotBlank()) {
                            val next = !isFavorite.value
                            isFavorite.value = next
                            lifecycleScope.launch { videoCacheDao.setFavorite(activeUri, next) }
                        }
                    },
                    onSaveSubStyle = { sizeSp, bgAlpha, fgColor, bottomMarginDp ->
                        lifecycleScope.launch {
                            preferences.setSubtitlePrefs(fontSizeSp = sizeSp, bgAlpha = bgAlpha, fgColor = fgColor, bottomMarginDp = bottomMarginDp)
                        }
                    },
                    onSaveRatioPref = { ratioName ->
                        if (prefs.rememberRatio) lifecycleScope.launch { preferences.setDefaultRatio(ratioName) }
                    },
                    onSaveFilterPref = { filterName ->
                        if (prefs.visualBoostApplyAll) lifecycleScope.launch { preferences.setColorFilterMode(filterName) }
                    },
                    onSaveSpeedPrefs = { rememberSpd, lpSpd ->
                        lifecycleScope.launch {
                            preferences.setRememberSpeed(rememberSpd)
                            preferences.setGestureFlags(longPressSpeed = lpSpd)
                        }
                    },
                    onMediaItemChanged = { newUri, newTitle ->
                        if (newUri.isNotBlank()) {
                            currentUriStr.value = newUri
                            if (newUri.startsWith("vault://")) {
                                isVaultSession = true
                                window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                            }
                            currentTitle.value = newTitle.ifBlank { mediaIndex.resolveDisplayName(Uri.parse(newUri)) }
                        }
                    },
                    onBack = { finish() },
                    onEnterBackgroundPlay = { moveTaskToBack(true) },
                    onToggleOrientation = {
                        requestedOrientation = if (requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
                            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }
                    },
                    onEnterPip = { enterPipIfSupported() },
                    onShareCurrent = {
                        if (!isVaultSession && activeUri.isNotBlank()) {
                            runCatching {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/*"
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(activeUri))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                startActivity(Intent.createChooser(send, "Share video"))
                            }
                        }
                    },
                    onSaveScreenshot = { posMs, onDone ->
                        if (isVaultSession || activeUri.isBlank()) {
                            onDone("Screenshots disabled in Private Vault.")
                            return@PlayerScreen
                        }
                        lifecycleScope.launch(Dispatchers.IO) {
                            val bmp = thumbnailExtractor.extractFrame(Uri.parse(activeUri), posMs)
                            val ok = if (bmp != null) saveBitmapToGallery(bmp, currentTitle.value) else false
                            withContext(Dispatchers.Main) {
                                onDone(if (ok) "Screenshot saved to Pictures/HD Player" else "Could not capture frame")
                            }
                        }
                    },
                    onAddBookmark = { posMs, onResult ->
                        if (!isVaultSession && activeUri.isNotBlank()) {
                            lifecycleScope.launch {
                                val count = bookmarkDao.countForVideo(activeUri)
                                if (count >= 50) {
                                    onResult("Bookmark limit reached (50 per video).")
                                } else {
                                    bookmarkDao.insert(
                                        VideoBookmarkEntity(
                                            contentUri = activeUri,
                                            positionMs = posMs,
                                            label = "Bookmark ${Formatters.formatDuration(posMs)}",
                                            createdAtMs = System.currentTimeMillis(),
                                        )
                                    )
                                    onResult("Bookmark saved.")
                                }
                            }
                        }
                    },
                    onRenameBookmark = { id, newLabel ->
                        lifecycleScope.launch { bookmarkDao.updateLabel(id, newLabel.trim().ifBlank { "Bookmark" }) }
                    },
                    onDeleteBookmark = { id ->
                        lifecycleScope.launch { bookmarkDao.deleteById(id) }
                    },
                    onClearAllBookmarks = {
                        lifecycleScope.launch { bookmarkDao.deleteAllForVideo(activeUri) }
                    },
                    onSaveHistory = { posMs, durMs, speed, ratio ->
                        if (!isVaultSession && activeUri.isNotBlank() && durMs > 0L && !prefs.pauseHistory) {
                            historyScope.launch {
                                historyDao.upsert(
                                    PlaybackHistoryEntity(
                                        contentUri = activeUri,
                                        displayName = currentTitle.value,
                                        lastPlayedAtMs = System.currentTimeMillis(),
                                        positionMs = posMs,
                                        durationMs = durMs,
                                        completed = posMs >= durMs - 3_000L,
                                        playbackSpeed = speed,
                                        aspectRatioMode = ratio,
                                    )
                                )
                            }
                        }
                    },
                )
            }
        }
    }

    private fun saveBitmapToGallery(bmp: Bitmap, baseTitle: String): Boolean = runCatching {
        val clean = baseTitle.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9_-]"), "_").take(32)
        val fileName = "HD_${clean}_${System.currentTimeMillis()}.jpg"
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/HD Player")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }
        val outUri = contentResolver.insert(collection, values) ?: return false
        contentResolver.openOutputStream(outUri)?.use { out ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
        } ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            contentResolver.update(outUri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        }
        true
    }.getOrDefault(false)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (!handleIncomingIntent(intent)) {
            finish()
            return
        }
        if (isVaultSession) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        mediaController?.let { startPlayback(it) }
    }

    private fun handleIncomingIntent(intent: Intent): Boolean {
        val uri = intent.data ?: if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        } ?: return false

        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        // Fail closed on vault:// intents unless unlocked in-process by Vault authentication!
        // Never trust EXTRA_IS_VAULT alone from an exported Activity Intent.
        if (scheme == "vault") {
            if (!VaultSessionGate.isUnlocked()) return false
            isVaultSession = true
        } else {
            isVaultSession = false
        }

        // Block external/crafted file:// URIs pointing inside HD Player's private app storage.
        if (scheme == "file") {
            val rawPath = uri.path ?: return false
            val targetCanonical = runCatching { java.io.File(rawPath).canonicalPath }.getOrNull() ?: return false
            val privateRoot = runCatching { java.io.File(applicationInfo.dataDir).canonicalPath }.getOrNull()
            if (privateRoot != null && (targetCanonical == privateRoot || targetCanonical.startsWith("$privateRoot/"))) {
                return false
            }
        }

        // Block external Intents trying to read back HD Player's own FileProvider (e.g. downloaded APK / share cache).
        if (scheme == "content" && uri.authority.equals("${packageName}.fileprovider", ignoreCase = true)) {
            return false
        }

        // Validate network stream schemes strictly (and disallow network playback in offline play flavor).
        if (scheme == "https" || scheme == "http" || scheme == "rtsp" || scheme == "rtmp" || scheme == "ftp" || scheme == "smb") {
            if (!com.hdplayer.app.network.DirectMediaDownloader.isSupported) return false
            if (PlaybackQueue.validateStreamUrl(uri.toString()).isFailure) return false
        }

        currentUriStr.value = uri.toString()
        currentTitle.value = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() }
            ?: mediaIndex.resolveDisplayName(uri)
        return true
    }

    private fun startPlayback(controller: MediaController) {
        val uriStr = currentUriStr.value
        if (uriStr.isBlank()) return
        val queue = PlaybackQueue.items
        val items = if (queue.size > 1 && queue.any { it.uri == uriStr }) {
            queue.map { q ->
                MediaItem.Builder().setUri(Uri.parse(q.uri)).setMediaMetadata(MediaMetadata.Builder().setTitle(q.title).build()).build()
            }
        } else {
            listOf(MediaItem.Builder().setUri(Uri.parse(uriStr)).setMediaMetadata(MediaMetadata.Builder().setTitle(currentTitle.value).build()).build())
        }
        val startIdx = if (items.size > 1) queue.indexOfFirst { it.uri == uriStr }.coerceAtLeast(0) else 0
        PlaybackDiagnostics.resetSession()
        controller.setMediaItems(items, startIdx, 0L)
        lifecycleScope.launch {
            val prefs = preferences.preferences.first()
            var targetSpeed = prefs.defaultSpeed.coerceIn(0.25f, 8.0f)
            var shouldAutoPlay = true
            if (!isVaultSession) {
                val saved = historyDao.getByUri(uriStr)
                if (saved != null && !saved.completed && saved.positionMs > 2_000L) {
                    if (prefs.rememberSpeed) targetSpeed = saved.playbackSpeed.coerceIn(0.25f, 8.0f)
                    when (prefs.resumeMode) {
                        "ASK" -> {
                            pendingResumeMs.value = saved.positionMs
                            shouldAutoPlay = false
                        }
                        "START_OVER" -> Unit
                        else -> {
                            controller.seekTo(startIdx, saved.positionMs)
                            autoResumedFromMs.value = saved.positionMs
                        }
                    }
                }
            }
            controller.playbackParameters = PlaybackParameters(targetSpeed)
            controller.prepare()
            controller.playWhenReady = shouldAutoPlay
        }
    }

    private fun buildPipParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val playing = PlaybackService.activePlayer?.isPlaying == true
            val prevPi = PendingIntent.getBroadcast(this, 400, Intent(ACTION_PIP_PREV).setPackage(packageName), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val togglePi = PendingIntent.getBroadcast(this, 401, Intent(ACTION_PIP_TOGGLE_PLAY).setPackage(packageName), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val nextPi = PendingIntent.getBroadcast(this, 402, Intent(ACTION_PIP_NEXT).setPackage(packageName), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val iconRes = if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
            val label = if (playing) "Pause" else "Play"
            builder.setActions(
                listOf(
                    RemoteAction(AndroidIcon.createWithResource(this, android.R.drawable.ic_media_previous), "Previous", "Previous", prevPi),
                    RemoteAction(AndroidIcon.createWithResource(this, iconRes), label, label, togglePi),
                    RemoteAction(AndroidIcon.createWithResource(this, android.R.drawable.ic_media_next), "Next", "Next", nextPi),
                )
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) builder.setAutoEnterEnabled(true)
        return builder.build()
    }

    private fun enterPipIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) runCatching { enterPictureInPictureMode(buildPipParams()) }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: android.content.res.Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipMode.value = isInPictureInPictureMode
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    override fun finish() {
        super.finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, R.anim.player_exit)
    }

    override fun onDestroy() {
        equalizerController.setVolumeBoostGain(0)
        runCatching { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) unregisterReceiver(pipReceiver) }
        thumbnailExtractor.clearCache()
        mediaController?.release()
        mediaController = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_IS_VAULT = "extra_is_vault"
        const val ACTION_PIP_PREV = "com.hdplayer.video.PIP_PREV"
        const val ACTION_PIP_TOGGLE_PLAY = "com.hdplayer.video.PIP_TOGGLE_PLAY"
        const val ACTION_PIP_NEXT = "com.hdplayer.video.PIP_NEXT"
    }
}

private data class HudToast(val icon: ImageVector?, val label: String)

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
private fun PlayerScreen(
    uriString: String,
    title: String,
    isVault: Boolean,
    isFavorite: Boolean,
    inPipMode: Boolean,
    prefs: PlayerPreferences,
    bookmarks: List<VideoBookmarkEntity>,
    pendingResumeMs: Long?,
    autoResumedFromMs: Long?,
    equalizerController: EqualizerController,
    thumbnailExtractor: ThumbnailExtractor,
    subtitleAssocDao: SubtitleAssociationDao,
    onSaveBrightness: (Float) -> Unit = {},
    onDismissAutoResumePill: () -> Unit,
    onStartOver: () -> Unit,
    onConsumeResumePrompt: (Boolean) -> Unit,
    onToggleFavorite: () -> Unit,
    onSaveSubStyle: (Float, Float, Long, Int) -> Unit,
    onSaveRatioPref: (String) -> Unit,
    onSaveFilterPref: (String) -> Unit,
    onSaveSpeedPrefs: (Boolean, Float) -> Unit = { _, _ -> },
    onMediaItemChanged: (String, String) -> Unit,
    onBack: () -> Unit,
    onEnterBackgroundPlay: () -> Unit,
    onToggleOrientation: () -> Unit,
    onEnterPip: () -> Unit,
    onShareCurrent: () -> Unit,
    onDeleteCurrent: () -> Unit = {},
    onSaveScreenshot: (Long, (String) -> Unit) -> Unit,
    onAddBookmark: (Long, (String) -> Unit) -> Unit,
    onRenameBookmark: (Long, String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onClearAllBookmarks: () -> Unit,
    onSaveHistory: (Long, Long, Float, String) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val reduceMotion = LocalReduceMotion.current
    val scope = rememberCoroutineScope()
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val player = PlaybackService.activePlayer

    fun tapHaptic() {
        if (prefs.hapticFeedback) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val notifPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onEnterBackgroundPlay()
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var touchLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(player?.isPlaying == true) }
    var isBuffering by remember { mutableStateOf(player?.playbackState == Player.STATE_BUFFERING) }
    var durationMs by remember { mutableLongStateOf(player?.duration?.coerceAtLeast(0L) ?: 0L) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var nightMode by remember { mutableStateOf(false) }
    var mirrorVideo by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }

    // Smooth drag-seek preview state (seeks decoder ONCE on drag end -> zero stutter!)
    var dragActive by remember { mutableStateOf(false) }
    var dragTargetMs by remember { mutableLongStateOf(0L) }
    var dragDeltaMs by remember { mutableLongStateOf(0L) }
    var sideBrightness by remember { mutableStateOf<Float?>(null) }
    var sideVolume by remember { mutableStateOf<Float?>(null) }
    var longPressBoosted by remember { mutableStateOf(false) }
    var scrubThumb by remember { mutableStateOf<Bitmap?>(null) }
    var manualOrientationLocked by remember { mutableStateOf(false) }
    var seekRippleId by remember { mutableIntStateOf(0) }
    var seekRippleForward by remember { mutableStateOf(true) }
    var boostSweepId by remember { mutableIntStateOf(0) }
    var boostSweepLabel by remember { mutableStateOf("") }
    var sleepTimerChipLabel by remember { mutableStateOf("Timer") }
    var savedSubUri by remember { mutableStateOf<String?>(null) }
    var shotFlashVisible by remember { mutableStateOf(false) }

    var subtitleCues by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var subtitleDelayMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(shotFlashVisible) {
        if (shotFlashVisible) {
            delay(170L)
            shotFlashVisible = false
        }
    }

    // CRITICAL FIX: Keep screen awake while video is playing!
    DisposableEffect(isPlaying) {
        val act = context as? ComponentActivity
        if (isPlaying) act?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        else act?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { act?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // Apply Remembered Brightness if enabled.
    LaunchedEffect(prefs.rememberBrightness, prefs.savedBrightness) {
        if (prefs.rememberBrightness && prefs.savedBrightness in 0.05f..1.0f) {
            val act = context as? ComponentActivity
            act?.window?.attributes = act?.window?.attributes?.apply { screenBrightness = prefs.savedBrightness }
        }
    }

    // Restore persisted subtitle URI + delay per video from Room SubtitleAssociationDao.
    LaunchedEffect(uriString, isVault) {
        if (!isVault && uriString.isNotBlank()) {
            val assoc = runCatching { subtitleAssocDao.getForVideo(uriString) }.getOrNull()
            if (assoc != null) {
                subtitleDelayMs = assoc.delayMs
                subtitlesEnabled = assoc.enabled
                val sUri = assoc.subtitleUri
                if (!sUri.isNullOrBlank()) {
                    savedSubUri = sUri
                    withContext(Dispatchers.IO) {
                        val bytes = runCatching {
                            context.contentResolver.openInputStream(Uri.parse(sUri))?.use { readBoundedBytes(it, 5 * 1024 * 1024) }
                        }.getOrNull() ?: return@withContext
                        val text = SubtitleParser.decodeBytes(bytes, assoc.encoding ?: prefs.subEncoding.takeUnless { it == "AUTO" })
                        val parsed = SubtitleParser.parse(text, SubtitleParser.detectFormat(sUri, text))
                        withContext(Dispatchers.Main) { subtitleCues = parsed }
                    }
                }
            } else if (prefs.safFolders.isNotEmpty() && title.isNotBlank()) {
                // Lawful auto-load of matching sibling .srt/.vtt/.ass strictly inside user-granted SAF trees!
                val baseName = title.substringBeforeLast('.')
                val wantedNames = setOf("$baseName.srt", "$baseName.vtt", "$baseName.ass").map { it.lowercase(Locale.ROOT) }.toSet()
                withContext(Dispatchers.IO) {
                    for (treeStr in prefs.safFolders) {
                        val root = runCatching { androidx.documentfile.provider.DocumentFile.fromTreeUri(context, Uri.parse(treeStr)) }.getOrNull() ?: continue
                        val hit = runCatching {
                            root.listFiles().firstOrNull { f ->
                                f.isFile && (f.name?.lowercase(Locale.ROOT) in wantedNames)
                            }
                        }.getOrNull() ?: continue
                        val bytes = runCatching {
                            context.contentResolver.openInputStream(hit.uri)?.use { readBoundedBytes(it, 5 * 1024 * 1024) }
                        }.getOrNull() ?: continue
                        val text = SubtitleParser.decodeBytes(bytes, prefs.subEncoding.takeUnless { it == "AUTO" })
                        val parsed = SubtitleParser.parse(text, SubtitleParser.detectFormat(hit.name, text))
                        if (parsed.isNotEmpty()) {
                            withContext(Dispatchers.Main) {
                                savedSubUri = hit.uri.toString()
                                subtitleCues = parsed
                                subtitlesEnabled = true
                            }
                            break
                        }
                    }
                }
            }
        }
    }

    var speed by remember(prefs.defaultSpeed) { mutableFloatStateOf(prefs.defaultSpeed) }
    var ratioMode by remember(prefs.defaultRatio) {
        mutableStateOf(runCatching { AspectRatioMode.valueOf(prefs.defaultRatio) }.getOrDefault(AspectRatioMode.FIT))
    }
    var filterMode by remember(prefs.colorFilterMode) {
        mutableStateOf(runCatching { VisualFilterMode.valueOf(prefs.colorFilterMode) }.getOrDefault(VisualFilterMode.OFF))
    }
    var showCastIntro by remember { mutableStateOf(false) }
    var filterForAll by rememberSaveable { mutableStateOf(true) }
    var pendingFilterSwitch by remember { mutableStateOf<VisualFilterMode?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var activeVideoSurface by remember { mutableStateOf<android.view.Surface?>(null) }
    var activeVideoFps by remember { mutableFloatStateOf(0f) }
    val isZoomed by remember { derivedStateOf { zoomScale > 1.05f } }
    val animatedZoomState = animateFloatAsState(
        targetValue = zoomScale,
        animationSpec = if (reduceMotion) snap() else HdMotion.tactileSpring(Spring.StiffnessMediumLow),
        label = "pinchZoom",
    )
    var hudToast by remember { mutableStateOf<HudToast?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var abRepeat by remember { mutableStateOf(AbRepeatBounds()) }
    var sleepDeadlineMs by remember { mutableLongStateOf(0L) }
    var sleepAfterVideo by remember { mutableStateOf(false) }
    var customTimerInput by remember { mutableStateOf("") }

    var subFontSizeSp by remember(prefs.subFontSizeSp) { mutableFloatStateOf(prefs.subFontSizeSp) }
    var subBgAlpha by remember(prefs.subBgAlpha) { mutableFloatStateOf(prefs.subBgAlpha) }
    var subFgColor by remember(prefs.subFgColor) { mutableStateOf(prefs.subFgColor) }
    var subBottomMarginDp by remember(prefs.subBottomMarginDp) { mutableIntStateOf(prefs.subBottomMarginDp) }

    var showMenuSheet by remember { mutableStateOf(false) }
    var showToolsSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }
    var showEqSheet by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showRatioDialog by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showSubDialog by remember { mutableStateOf(false) }
    var showAiDialog by remember { mutableStateOf(false) }
    var showAudioTrackDialog by remember { mutableStateOf(false) }
    var showEmbeddedSubDialog by remember { mutableStateOf(false) }
    var showBookmarksDialog by remember { mutableStateOf(false) }
    var showPropertiesDialog by remember { mutableStateOf(false) }
    var showDiagnosticsDialog by remember { mutableStateOf(false) }
    var diagnosticReportText by remember { mutableStateOf("Scanning container index…") }
    var seekParamsLabel by remember { mutableStateOf("CLOSEST_SYNC") }
    var diagRefreshToken by remember { mutableIntStateOf(0) }
    var editingBookmark by remember { mutableStateOf<VideoBookmarkEntity?>(null) }
    var bookmarkLabelDraft by remember { mutableStateOf("") }
    var repeatMode by remember { mutableIntStateOf(player?.repeatMode ?: Player.REPEAT_MODE_OFF) }
    var shuffleEnabled by remember { mutableStateOf(player?.shuffleModeEnabled == true) }

    val queueItems = PlaybackQueue.items
    val hasQueue = queueItems.size > 1
    val seekStepMs = prefs.doubleTapSeekSec.coerceIn(5, 30) * 1000L
    val appearance = AppearanceMode.from(prefs.themeMode)
    val lightControls = prefs.glassControls && (appearance == AppearanceMode.LIGHT ||
        (appearance == AppearanceMode.SYSTEM && !androidx.compose.foundation.isSystemInDarkTheme()))
    SideEffect { PlayerGlass.light = lightControls }
    val videoGlass = rememberGlassSource().apply { fallback = if (lightControls) Color(0xE6F2F2F7) else Color(0xCC1C1C1C) }
    // Glass controls blur snapshots of the video, so they work with any decoder and surface type.
    val glassControlsOn = prefs.glassControls
    val useTextureSurface = filterMode != VisualFilterMode.OFF
    var videoView by remember { mutableStateOf<View?>(null) }
    // Dialogs and sheets blur this snapshot too, so keep sampling while one is open.
    val overlayOpen = showMenuSheet || showToolsSheet || showQueueSheet || showEqSheet || showSpeedDialog ||
        showRatioDialog || showFilterDialog || showDeleteConfirm || showSleepDialog || showSubDialog ||
        showAudioTrackDialog || showEmbeddedSubDialog || showBookmarksDialog || showPropertiesDialog || showDiagnosticsDialog
    VideoBackdropSampler(videoView, videoGlass, glassControlsOn && (controlsVisible || overlayOpen) && !inPipMode && !touchLocked)
    SideEffect { PlayerGlass.source = if (glassControlsOn) videoGlass else null }
    DisposableEffect(Unit) { onDispose { PlayerGlass.source = null } }

    // Cache Paint once per filterMode so AndroidView.update never allocates per recomposition.
    val cachedFilterPaint = remember(filterMode) {
        filterMode.colorMatrixArray()?.let { arr ->
            Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix(arr)) }
        }
    }

    // Auto-hide controls smoothly after 4s while playing.
    LaunchedEffect(controlsVisible, isPlaying, touchLocked, showMenuSheet, showToolsSheet, showQueueSheet, showEqSheet) {
        if (controlsVisible && isPlaying && !touchLocked && !showMenuSheet && !showToolsSheet && !showQueueSheet && !showEqSheet && !dragActive) {
            delay(4_000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(autoResumedFromMs) {
        if (autoResumedFromMs != null) {
            delay(5_000L)
            onDismissAutoResumePill()
        }
    }

    LaunchedEffect(hudToast) {
        if (hudToast != null) {
            delay(1_200L)
            hudToast = null
        }
    }

    LaunchedEffect(seekRippleId) {
        if (seekRippleId > 0) {
            delay(560L)
            seekRippleId = 0
        }
    }

    // Fetch live scrub thumbnail off main thread while dragging seekbar or swiping horizontally.
    LaunchedEffect(dragActive, dragTargetMs, uriString, isVault) {
        if (dragActive && !isVault && uriString.isNotBlank()) {
            delay(90L)
            scrubThumb = thumbnailExtractor.extractFrame(Uri.parse(uriString), dragTargetMs)
        } else if (!dragActive) {
            scrubThumb = null
        }
    }

    // Sleep timer + AB-repeat check + live countdown chip label!
    LaunchedEffect(player, sleepDeadlineMs, sleepAfterVideo, abRepeat) {
        if (sleepDeadlineMs == 0L && !sleepAfterVideo && !abRepeat.isActive) {
            sleepTimerChipLabel = "Timer"
            return@LaunchedEffect
        }
        while (true) {
            val p = player
            if (p != null && abRepeat.shouldLoop(p.currentPosition)) {
                abRepeat.startMs?.let { p.seekTo(it) }
            }
            if (sleepDeadlineMs > 0L) {
                val remMs = (sleepDeadlineMs - System.currentTimeMillis()).coerceAtLeast(0L)
                if (remMs == 0L) {
                    p?.pause()
                    sleepDeadlineMs = 0L
                    sleepTimerChipLabel = "Timer"
                    hudToast = HudToast(Icons.Rounded.Timer, "Sleep timer paused")
                } else {
                    val mins = ((remMs + 59_999L) / 60_000L)
                    sleepTimerChipLabel = if (mins > 1) "${mins}m" else "${(remMs / 1000L)}s"
                }
            } else if (sleepAfterVideo) {
                sleepTimerChipLabel = "End"
            }
            delay(500L)
        }
    }

    val subPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            savedSubUri = uri.toString()
            scope.launch(Dispatchers.IO) {
                val bytes = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { readBoundedBytes(it, 5 * 1024 * 1024) }
                }.getOrNull() ?: run {
                    withContext(Dispatchers.Main) {
                        hudToast = HudToast(Icons.Rounded.ClosedCaption, "Subtitle unreadable or > 5 MB")
                    }
                    return@launch
                }
                val text = SubtitleParser.decodeBytes(bytes, prefs.subEncoding.takeUnless { it == "AUTO" })
                val fmt = SubtitleParser.detectFormat(uri.lastPathSegment, text)
                val parsed = SubtitleParser.parse(text, fmt)
                if (!isVault && uriString.isNotBlank()) {
                    runCatching {
                        subtitleAssocDao.upsert(
                            SubtitleAssociationEntity(
                                contentUri = uriString,
                                subtitleUri = uri.toString(),
                                enabled = true,
                                delayMs = subtitleDelayMs,
                                encoding = prefs.subEncoding.takeUnless { it == "AUTO" },
                            )
                        )
                    }
                }
                withContext(Dispatchers.Main) {
                    subtitleCues = parsed
                    subtitlesEnabled = true
                    hudToast = HudToast(Icons.Rounded.ClosedCaption, "${parsed.size} cues loaded")
                }
            }
        }
    }

    fun triggerBackgroundPlay() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onEnterBackgroundPlay()
        }
    }

    fun applyFilterSelection(target: VisualFilterMode) {
        if (filterMode.conflictsWith(target)) {
            pendingFilterSwitch = target
        } else {
            filterMode = target
            if (filterForAll) onSaveFilterPref(target.name)
            if (target.isEnhancer) {
                boostSweepLabel = target.label
                boostSweepId++
            } else {
                hudToast = HudToast(Icons.Rounded.Tune, target.label)
            }
        }
    }

    val latestSpeed by rememberUpdatedState(speed)
    val latestRatioMode by rememberUpdatedState(ratioMode)
    val latestSleepAfterVideo by rememberUpdatedState(sleepAfterVideo)
    val latestOnSaveHistory by rememberUpdatedState(onSaveHistory)
    val latestOnMediaItemChanged by rememberUpdatedState(onMediaItemChanged)
    val latestMatchFrameRate by rememberUpdatedState(prefs.matchFrameRate)

    LaunchedEffect(activeVideoSurface, activeVideoFps, prefs.matchFrameRate) {
        val act = context as? ComponentActivity ?: return@LaunchedEffect
        FrameRateMatcher.apply(act.window, activeVideoSurface, activeVideoFps, prefs.matchFrameRate)
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) { isPlaying = playing }
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = player?.duration?.coerceAtLeast(0L) ?: 0L
                    val fps = player?.videoFormat?.frameRate ?: 0f
                    if (fps > 1f) activeVideoFps = fps
                }
                if (playbackState == Player.STATE_ENDED && latestSleepAfterVideo) {
                    player?.pause()
                    sleepAfterVideo = false
                    hudToast = HudToast(Icons.Rounded.Timer, "Stopped at end of video")
                }
            }
            override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
                val fps = player?.videoFormat?.frameRate ?: 0f
                if (fps > 1f && latestMatchFrameRate) activeVideoFps = fps
            }
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                val fps = player?.videoFormat?.frameRate ?: 0f
                if (fps > 1f) activeVideoFps = fps
                if (!manualOrientationLocked && videoSize.width > 0 && videoSize.height > 0) {
                    val act = context as? ComponentActivity ?: return
                    act.requestedOrientation = if (videoSize.width > videoSize.height) {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    } else {
                        ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    }
                }
            }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val nextUri = mediaItem?.localConfiguration?.uri?.toString().orEmpty()
                val nextTitle = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
                if (nextUri.isNotBlank()) latestOnMediaItemChanged(nextUri, nextTitle)
                durationMs = player?.duration?.coerceAtLeast(0L) ?: 0L
                if (latestSleepAfterVideo && reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                    player?.pause()
                    sleepAfterVideo = false
                    hudToast = HudToast(Icons.Rounded.Timer, "Stopped at end of video")
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                errorMessage = "Playback failed (${error.errorCodeName}). Codec may not be supported in v1."
            }
        }
        player?.addListener(listener)
        val hostActivity = context as? ComponentActivity
        val historyObserver = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE || event == androidx.lifecycle.Lifecycle.Event.ON_STOP) {
                val savePos = player?.currentPosition ?: 0L
                val saveDur = player?.duration?.coerceAtLeast(0L) ?: durationMs
                latestOnSaveHistory(savePos, saveDur, latestSpeed, latestRatioMode.name)
            }
        }
        hostActivity?.lifecycle?.addObserver(historyObserver)
        onDispose {
            hostActivity?.lifecycle?.removeObserver(historyObserver)
            val pos = player?.currentPosition ?: 0L
            val dur = player?.duration?.coerceAtLeast(0L) ?: durationMs
            latestOnSaveHistory(pos, dur, latestSpeed, latestRatioMode.name)
            FrameRateMatcher.clear((context as? ComponentActivity)?.window, activeVideoSurface)
            player?.removeListener(listener)
        }
    }

    // Periodic progress save while playing (covers crashes, process death, swipe-away).
    LaunchedEffect(player) {
        while (true) {
            kotlinx.coroutines.delay(8_000L)
            val p = player ?: continue
            if (p.isPlaying) {
                latestOnSaveHistory(p.currentPosition, p.duration.coerceAtLeast(0L), latestSpeed, latestRatioMode.name)
            }
        }
    }

    // The video overlay stays dark, but popups and panels follow the app's light/dark choice.
    val lightPopups = appearance == AppearanceMode.LIGHT ||
        (appearance == AppearanceMode.SYSTEM && !androidx.compose.foundation.isSystemInDarkTheme())
    PopupTheme(light = lightPopups, graphics = GraphicsSetting.from(prefs.graphicsMode)) {
    // ---- Modals & Structured XPlayer Sheets ----
    if (pendingResumeMs != null) {
        HdAlertDialog(
            onDismissRequest = { onConsumeResumePrompt(false) },
            title = { Text("Resume playback?") },
            text = { Text("Continue from ${Formatters.formatDuration(pendingResumeMs)}?") },
            confirmButton = { Button(onClick = { onConsumeResumePrompt(true) }) { Text("Resume") } },
            dismissButton = { TextButton(onClick = { onConsumeResumePrompt(false) }) { Text("Start over") } },
        )
    }

    if (showCastIntro) CastIntroDialog { showCastIntro = false }

    pendingFilterSwitch?.let { target ->
        HdAlertDialog(
            onDismissRequest = { pendingFilterSwitch = null },
            title = { Text("Switch mode?") },
            text = {
                Text(
                    if (target.isColorBlind) "Visual enhancer is on. It can't work with color filter. Switch?"
                    else "Color filter is on. It can't work with visual enhancer. Switch?"
                )
            },
            confirmButton = {
                Button(onClick = {
                    filterMode = target
                    if (filterForAll) onSaveFilterPref(target.name)
                    hudToast = HudToast(Icons.Rounded.Tune, target.label)
                    pendingFilterSwitch = null
                }) { Text("Switch") }
            },
            dismissButton = { TextButton(onClick = { pendingFilterSwitch = null }) { Text("Cancel") } },
        )
    }

    editingBookmark?.let { bm ->
        HdAlertDialog(
            onDismissRequest = { editingBookmark = null },
            title = { Text("Edit bookmark") },
            text = {
                OutlinedTextField(value = bookmarkLabelDraft, onValueChange = { bookmarkLabelDraft = it }, label = { Text("Label") }, singleLine = true)
            },
            confirmButton = { Button(onClick = { onRenameBookmark(bm.id, bookmarkLabelDraft); editingBookmark = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editingBookmark = null }) { Text("Cancel") } },
        )
    }

    if (showPropertiesDialog) {
        val vf = player?.videoFormat
        val af = player?.audioFormat
        val vs = player?.videoSize
        HdAlertDialog(
            onDismissRequest = { showPropertiesDialog = false },
            title = { Text("Properties") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Title: $title", style = MaterialTheme.typography.bodySmall)
                    Text("Duration: ${Formatters.formatDuration(durationMs)}", style = MaterialTheme.typography.bodySmall)
                    Text("Resolution: ${if (vs != null && vs.width > 0) "${vs.width} × ${vs.height}" else "Unknown"}", style = MaterialTheme.typography.bodySmall)
                    if (vf != null) {
                        Text("Video codec: ${vf.sampleMimeType ?: "Unknown"} ${vf.codecs?.let { "($it)" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                        if (vf.frameRate > 0f) Text("Frame rate: ${"%.2f".format(vf.frameRate)} fps", style = MaterialTheme.typography.bodySmall)
                        if (vf.bitrate > 0) Text("Video bitrate: ${vf.bitrate / 1000} kbps", style = MaterialTheme.typography.bodySmall)
                    }
                    if (af != null) {
                        Text("Audio codec: ${af.sampleMimeType ?: "Unknown"} · ${af.channelCount}ch · ${af.sampleRate} Hz", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("Aspect mode: ${ratioMode.label} · Speed: ${"%.2f".format(speed)}×", style = MaterialTheme.typography.bodySmall)
                    Text("Surface: ${if (useTextureSurface) "TextureView (Filter ON)" else "SurfaceView (Direct)"}", style = MaterialTheme.typography.bodySmall)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPropertiesDialog = false; showDiagnosticsDialog = true }) { Text("Diagnostics") }
            },
            confirmButton = { TextButton(onClick = { showPropertiesDialog = false }) { Text("Done") } },
        )
    }

    LaunchedEffect(showDiagnosticsDialog, diagRefreshToken, uriString, isVault, seekParamsLabel) {
        if (!showDiagnosticsDialog) return@LaunchedEffect
        diagnosticReportText = "Scanning container seek index…"
        // Run ONLY blocking file/MediaStore I/O on Dispatchers.IO; keep ExoPlayer strictly on Main thread!
        val fileMeta = withContext(Dispatchers.IO) {
            var filePath = uriString
            var sizeBytes = 0L
            var mimeType = "unknown"
            var msDuration = 0L
            var msW = 0
            var msH = 0
            var container: ContainerReport? = null
            if (!isVault && uriString.isNotBlank()) {
                val parsed = Uri.parse(uriString)
                if (parsed.scheme == "content") {
                    runCatching {
                        val proj = arrayOf(
                            MediaStore.MediaColumns.SIZE,
                            MediaStore.MediaColumns.MIME_TYPE,
                            MediaStore.Video.Media.DURATION,
                            MediaStore.Video.Media.WIDTH,
                            MediaStore.Video.Media.HEIGHT,
                            MediaStore.MediaColumns.DATA,
                        )
                        context.contentResolver.query(parsed, proj, null, null, null)?.use { c ->
                            if (c.moveToFirst()) {
                                sizeBytes = c.getLong(0).coerceAtLeast(0L)
                                mimeType = c.getString(1) ?: "unknown"
                                msDuration = c.getLong(2).coerceAtLeast(0L)
                                msW = c.getInt(3).coerceAtLeast(0)
                                msH = c.getInt(4).coerceAtLeast(0)
                                c.getString(5)?.takeIf { it.isNotBlank() }?.let { filePath = it }
                            }
                        }
                    }
                    runCatching {
                        context.contentResolver.openFileDescriptor(parsed, "r")?.let { pfd ->
                            if (sizeBytes <= 0L && pfd.statSize > 0L) sizeBytes = pfd.statSize
                            android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).use { fis ->
                                val ch = fis.channel
                                val source = object : com.hdplayer.core.player.RandomAccessSource {
                                    override val size: Long get() = ch.size()
                                    override fun readAt(offset: Long, buffer: ByteArray, length: Int): Int {
                                        if (offset < 0L || offset >= size || length <= 0) return -1
                                        val bb = java.nio.ByteBuffer.wrap(buffer, 0, minOf(length, buffer.size))
                                        return ch.read(bb, offset)
                                    }
                                }
                                container = ContainerSeekInspector.inspect(source)
                            }
                        }
                    }
                } else if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) {
                    val fPath = parsed.path ?: ""
                    val f = java.io.File(fPath)
                    filePath = f.absolutePath
                    sizeBytes = f.length().coerceAtLeast(0L)
                    runCatching {
                        FileChannelSource(java.io.RandomAccessFile(f, "r")).use { src ->
                            container = ContainerSeekInspector.inspect(src)
                        }
                    }
                }
            }
            Triple(Triple(filePath, sizeBytes, mimeType), Triple(msDuration, msW, msH), container)
        }
        val (basics, dims, container) = fileMeta
        if (container != null) {
            PlaybackDiagnostics.seekWorkaroundStatus = if (container.needsMkvSeekFallback) {
                "needed — try CLOSEST_SYNC or report file"
            } else {
                "not needed"
            }
        }
        diagnosticReportText = runCatching {
            PlaybackDiagnostics.formatReport(
                appVersionName = BuildConfig.VERSION_NAME,
                appVersionCode = BuildConfig.VERSION_CODE,
                flavor = BuildConfig.FLAVOR,
                title = title,
                pathOrUri = basics.first,
                sizeBytes = basics.second,
                mimeType = basics.third,
                mediaStoreDurationMs = dims.first,
                width = dims.second,
                height = dims.third,
                isVault = isVault,
                container = container,
                player = PlaybackService.activePlayer,
                seekParamsLabel = seekParamsLabel,
            )
        }.getOrElse { err ->
            "Unable to generate diagnostics: ${err.javaClass.simpleName}: ${err.message ?: ""}"
        }
    }

    if (showDiagnosticsDialog) {
        HdAlertDialog(
            onDismissRequest = { showDiagnosticsDialog = false },
            title = { Text("Playback diagnostics") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf("CLOSEST_SYNC" to SeekParameters.CLOSEST_SYNC, "PREVIOUS_SYNC" to SeekParameters.PREVIOUS_SYNC, "EXACT" to SeekParameters.EXACT).forEach { (label, param) ->
                            TextButton(onClick = {
                                seekParamsLabel = label
                                PlaybackService.activePlayer?.setSeekParameters(param)
                                PlaybackDiagnostics.record("seekParams set=$label")
                                diagRefreshToken++
                            }) {
                                Text(
                                    if (seekParamsLabel == label) "● $label" else label,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(260.dp),
                    ) {
                        Text(
                            text = diagnosticReportText,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            modifier = Modifier.verticalScroll(rememberScrollState()).horizontalScroll(rememberScrollState()).padding(10.dp),
                        )
                    }
                    Text(
                        if (isVault) "Vault titles & paths are redacted for privacy. Export is disabled."
                        else "Offline report — shared only when you tap Copy or Share.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { diagRefreshToken++ }) { Text("Refresh") }
                    if (!isVault) {
                        TextButton(onClick = {
                            runCatching {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("HD Player Diagnostics", diagnosticReportText))
                                hudToast = HudToast(Icons.Rounded.BugReport, "Report copied")
                            }.onFailure {
                                hudToast = HudToast(Icons.Rounded.BugReport, "Unable to copy report")
                            }
                        }) { Text("Copy") }
                        TextButton(onClick = {
                            runCatching {
                                val send = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "HD Player diagnostic report")
                                    putExtra(Intent.EXTRA_TEXT, diagnosticReportText)
                                }
                                context.startActivity(Intent.createChooser(send, "Share diagnostic report"))
                            }
                        }) { Text("Share") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showDiagnosticsDialog = false }) { Text("Close") } },
        )
    }

    // 3-dot menu: transparent side panel that slides in over the video.
    if (showMenuSheet) {
        val activity = context as? ComponentActivity
        var sheetBrightness by remember {
            val b = activity?.window?.attributes?.screenBrightness ?: -1f
            mutableFloatStateOf(if (b < 0f) 0.5f else b)
        }
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        var sheetVolume by remember {
            mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol)
        }
        val green = Color(0xFF22C55E)

        PlayerSidePanel(onDismissRequest = { showMenuSheet = false }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Text("Playback", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { showMenuSheet = false }) { Icon(Icons.Rounded.Close, "Close", tint = MaterialTheme.colorScheme.onSurface) }
            }
            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f))) {
                val speedLabel = (if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()) + "×"
                PlaybackPanelRow(Icons.Rounded.Speed, "Speed", speedLabel) { showMenuSheet = false; showSpeedDialog = true }
                PlaybackPanelRow(Icons.Rounded.Audiotrack, "Audio", "Choose") { showMenuSheet = false; showAudioTrackDialog = true }
                PlaybackPanelRow(Icons.Rounded.ClosedCaption, "Subtitles", "Choose") { showMenuSheet = false; showSubDialog = true }
                // Vault videos are never sent anywhere.
                if (!isVault) PlaybackPanelRow(Icons.Rounded.AutoAwesome, "AI features", "Open") { showMenuSheet = false; showAiDialog = true }
                PlaybackPanelRow(Icons.Rounded.AspectRatio, "Aspect ratio", ratioMode.name.removePrefix("RATIO_").replace('_', ':').lowercase().replaceFirstChar { it.uppercase() }) { showMenuSheet = false; showRatioDialog = true }
                PlaybackPanelRow(Icons.Rounded.Equalizer, "Equalizer", "Open") { showMenuSheet = false; showEqSheet = true }
                PlaybackPanelRow(Icons.Rounded.Timer, "Sleep timer", if (sleepDeadlineMs > 0L || sleepAfterVideo) "On" else "Off", divider = false) { showMenuSheet = false; showSleepDialog = true }
            }
            Spacer(Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                PlayerPanelAction(Icons.Rounded.Headphones, "Background Play", Modifier.weight(1f)) { showMenuSheet = false; triggerBackgroundPlay() }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    PlayerPanelAction(Icons.Rounded.PictureInPictureAlt, "Pop-up Play", Modifier.weight(1f)) { showMenuSheet = false; onEnterPip() }
                }
                PlayerPanelAction(Icons.Rounded.ScreenRotation, "Rotate", Modifier.weight(1f)) { showMenuSheet = false; manualOrientationLocked = true; onToggleOrientation() }
                PlayerPanelAction(Icons.Rounded.Cast, "Cast", Modifier.weight(1f)) {
                    showMenuSheet = false
                    showCastIntro = true
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                PlayerPanelAction(Icons.Rounded.Delete, "Delete", Modifier.weight(1f), enabled = !isVault) { showMenuSheet = false; showDeleteConfirm = true }
                PlayerPanelAction(Icons.Rounded.Bookmark, "Bookmark", Modifier.weight(1f), enabled = !isVault) { showMenuSheet = false; showBookmarksDialog = true }
                PlayerPanelAction(
                    if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    "Favorites", Modifier.weight(1f), active = isFavorite, enabled = !isVault, activeColor = Color(0xFFF87171),
                ) { onToggleFavorite(); hudToast = HudToast(Icons.Rounded.Favorite, if (!isFavorite) "Added to Favorites" else "Removed") }
                PlayerPanelAction(Icons.Rounded.Share, "Share", Modifier.weight(1f), enabled = !isVault) { showMenuSheet = false; onShareCurrent() }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                PlayerPanelAction(Icons.Rounded.Info, "Details", Modifier.weight(1f)) { showMenuSheet = false; showPropertiesDialog = true }
                PlayerPanelAction(Icons.AutoMirrored.Rounded.PlaylistPlay, "Playlist", Modifier.weight(1f), enabled = hasQueue) { showMenuSheet = false; showQueueSheet = true }
                PlayerPanelAction(Icons.Rounded.DarkMode, "Night Mode", Modifier.weight(1f), active = nightMode, activeColor = green) {
                    nightMode = !nightMode
                }
                PlayerPanelAction(Icons.Rounded.Flip, "Mirror", Modifier.weight(1f), active = mirrorVideo, activeColor = green) {
                    mirrorVideo = !mirrorVideo
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                PlayerPanelAction(
                    if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    "Mute", Modifier.weight(1f), active = isMuted, activeColor = green,
                ) {
                    isMuted = !isMuted
                    player?.volume = if (isMuted) 0f else 1f
                }
                PlayerPanelAction(Icons.Rounded.Build, "More Tools", Modifier.weight(1f)) { showMenuSheet = false; showToolsSheet = true }
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.weight(1f))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 8.dp))
            Text("Play option", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 6.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                PlayerPanelAction(Icons.Rounded.Repeat, "AB Repeat", Modifier.weight(1f), active = abRepeat.isActive || abRepeat.startMs != null, activeColor = green) {
                    showMenuSheet = false
                    val pos = player?.currentPosition ?: 0L
                    val startMs = abRepeat.startMs
                    abRepeat = when {
                        startMs == null -> AbRepeatBounds(startMs = pos).also { hudToast = HudToast(Icons.Rounded.Repeat, "Point A set") }
                        abRepeat.endMs == null && pos > startMs -> abRepeat.copy(endMs = pos).also { hudToast = HudToast(Icons.Rounded.Repeat, "A-B loop ON") }
                        else -> AbRepeatBounds().also { hudToast = HudToast(Icons.Rounded.Repeat, "A-B cleared") }
                    }
                }
                PlayerPanelAction(Icons.Rounded.HighQuality, "Visual Enhancer", Modifier.weight(1f), active = filterMode != VisualFilterMode.OFF, activeColor = green) {
                    showMenuSheet = false; showFilterDialog = true
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                PlayerPanelAction(
                    when (repeatMode) { Player.REPEAT_MODE_ONE -> Icons.Rounded.RepeatOne; else -> Icons.Rounded.Repeat },
                    when (repeatMode) { Player.REPEAT_MODE_ONE -> "Repeat 1"; Player.REPEAT_MODE_ALL -> "Repeat All"; else -> "Order" },
                    Modifier.weight(1f), active = repeatMode != Player.REPEAT_MODE_OFF, activeColor = green,
                ) {
                    val next = (repeatMode + 1) % 3
                    repeatMode = next
                    player?.repeatMode = next
                }
                PlayerPanelAction(Icons.Rounded.Shuffle, "Shuffle", Modifier.weight(1f), active = shuffleEnabled, activeColor = green) {
                    val next = !shuffleEnabled
                    shuffleEnabled = next
                    player?.shuffleModeEnabled = next
                }
                PlayerPanelAction(Icons.Rounded.BugReport, "Diagnostics", Modifier.weight(1f)) { showMenuSheet = false; showDiagnosticsDialog = true }
                Spacer(Modifier.weight(1f))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f), modifier = Modifier.padding(vertical = 8.dp))

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.BrightnessHigh, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                Slider(
                    value = sheetBrightness,
                    onValueChange = { next ->
                        sheetBrightness = next
                        activity?.window?.attributes = activity?.window?.attributes?.apply { screenBrightness = next.coerceIn(0.05f, 1f) }
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                Text("${(sheetBrightness * 100).toInt()}%", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(40.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
                Slider(
                    value = sheetVolume,
                    onValueChange = { next ->
                        sheetVolume = next
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (next * maxVol).toInt().coerceIn(0, maxVol), 0)
                    },
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                Text("${(sheetVolume * 100).toInt()}%", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(40.dp))
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    // Dedicated Tools Bottom Sheet (reuses GridSheetAction style for secondary player controls).
    if (showToolsSheet) {
        HdBottomSheet(onDismissRequest = { showToolsSheet = false }) {
            Column(
                modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Tools", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(horizontal = 4.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    GridSheetAction(Icons.Rounded.Headphones, "BG Play", Modifier.weight(1f)) {
                        tapHaptic(); showToolsSheet = false; triggerBackgroundPlay()
                    }
                    GridSheetAction(
                        Icons.Rounded.Flip,
                        "Mirror",
                        Modifier.weight(1f),
                        tint = if (mirrorVideo) HdTheme.colors.accent else MaterialTheme.colorScheme.onSurface,
                    ) {
                        tapHaptic(); mirrorVideo = !mirrorVideo
                        hudToast = HudToast(Icons.Rounded.Flip, if (mirrorVideo) "Mirror ON" else "Mirror OFF")
                    }
                    GridSheetAction(
                        if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        if (isMuted) "Muted" else "Mute",
                        Modifier.weight(1f),
                        tint = if (isMuted) HdTheme.colors.accent else MaterialTheme.colorScheme.onSurface,
                    ) {
                        tapHaptic(); isMuted = !isMuted
                        player?.volume = if (isMuted) 0f else 1f
                        hudToast = HudToast(if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp, if (isMuted) "Muted" else "Unmuted")
                    }
                    if (!isVault) {
                        GridSheetAction(Icons.Rounded.CameraAlt, "Shot", Modifier.weight(1f)) {
                            tapHaptic(); showToolsSheet = false; shotFlashVisible = true
                            val pos = player?.currentPosition ?: 0L
                            onSaveScreenshot(pos) { msg -> hudToast = HudToast(Icons.Rounded.CameraAlt, msg) }
                        }
                    } else {
                        GridSheetAction(Icons.Rounded.Equalizer, "EQ", Modifier.weight(1f)) {
                            tapHaptic(); showToolsSheet = false; showEqSheet = true
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    if (!isVault) {
                        GridSheetAction(Icons.Rounded.Equalizer, "EQ", Modifier.weight(1f)) {
                            tapHaptic(); showToolsSheet = false; showEqSheet = true
                        }
                        GridSheetAction(Icons.Rounded.BookmarkAdd, "Mark", Modifier.weight(1f)) {
                            tapHaptic(); showToolsSheet = false; showBookmarksDialog = true
                        }
                    }
                    GridSheetAction(
                        Icons.Rounded.Tune,
                        "Filter",
                        Modifier.weight(1f),
                        tint = if (filterMode != VisualFilterMode.OFF) HdTheme.colors.accent else MaterialTheme.colorScheme.onSurface,
                    ) {
                        tapHaptic(); showToolsSheet = false; showFilterDialog = true
                    }
                    GridSheetAction(
                        Icons.Rounded.Timer,
                        sleepTimerChipLabel,
                        Modifier.weight(1f),
                        tint = if (sleepDeadlineMs > 0L || sleepAfterVideo) HdTheme.colors.accent else MaterialTheme.colorScheme.onSurface,
                    ) {
                        tapHaptic(); showToolsSheet = false; showSleepDialog = true
                    }
                    if (isVault) {
                        Spacer(Modifier.weight(2f))
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // In-player Playlist Queue Sheet
    if (showQueueSheet) {
        HdBottomSheet(onDismissRequest = { showQueueSheet = false }) {
            Column(modifier = Modifier.navigationBarsPadding().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("Playing queue (${queueItems.size})", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 8.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    itemsIndexed(queueItems, key = { idx, e -> "${idx}_${e.uri}" }) { idx, item ->
                        val active = item.uri == uriString
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) HdTheme.colors.accent.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable {
                                    player?.seekToDefaultPosition(idx)
                                    player?.play()
                                    showQueueSheet = false
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(if (active) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Rounded.PlaylistPlay, null, tint = if (active) HdTheme.colors.accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(item.title, color = if (active) HdTheme.colors.accent else MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    // In-player Quick Equalizer Sheet
    if (showEqSheet) {
        var eqSnap by remember { mutableStateOf(equalizerController.snapshot()) }
        HdBottomSheet(onDismissRequest = { showEqSheet = false }) {
            Column(modifier = Modifier.navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Equalizer", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
                        Text(eqSnap.statusNote, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall)
                    }
                    HdSwitch(checked = eqSnap.enabled, onCheckedChange = { equalizerController.setEnabled(it); eqSnap = equalizerController.snapshot() })
                }
                eqSnap.bands.forEach { band ->
                    val lbl = if (band.centerFreqHz >= 1000) "${band.centerFreqHz / 1000} kHz" else "${band.centerFreqHz} Hz"
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(lbl, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(50.dp))
                        Slider(
                            value = band.levelMb.toFloat(),
                            onValueChange = { equalizerController.setBandLevel(band.index, it.toInt().toShort()); eqSnap = equalizerController.snapshot() },
                            valueRange = band.minMb.toFloat()..band.maxMb.toFloat(),
                            enabled = eqSnap.enabled && eqSnap.supported,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Text("Bass boost (${eqSnap.bassBoostStrength / 10}%)", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = eqSnap.bassBoostStrength.toFloat(),
                    onValueChange = { equalizerController.setBassBoost(it.toInt()); eqSnap = equalizerController.snapshot() },
                    valueRange = 0f..1000f,
                    enabled = eqSnap.enabled,
                )
                Text("Loudness (+${eqSnap.loudnessGainMb} mB)", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = eqSnap.loudnessGainMb.toFloat(),
                    onValueChange = { equalizerController.setLoudnessGain(it.toInt()); eqSnap = equalizerController.snapshot() },
                    valueRange = 0f..1500f,
                    enabled = eqSnap.enabled,
                )
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (showRatioDialog) {
        HdAlertDialog(
            onDismissRequest = { showRatioDialog = false },
            title = { Text("Aspect ratio") },
            text = {
                Column {
                    AspectRatioMode.entries.forEach { mode ->
                        TextButton(
                            onClick = {
                                ratioMode = mode
                                onSaveRatioPref(mode.name)
                                hudToast = HudToast(Icons.Rounded.AspectRatio, mode.label)
                                showRatioDialog = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (ratioMode == mode) "● ${mode.label}" else mode.label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRatioDialog = false }) { Text("Close") } },
        )
    }

    if (showFilterDialog) {
        // Preview each look on the frame being watched.
        var preview by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
        LaunchedEffect(Unit) {
            val atMs = player?.currentPosition ?: 0L
            preview = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = android.media.MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, android.net.Uri.parse(uriString))
                        retriever.getFrameAtTime(atMs * 1000L, android.media.MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            ?.let { android.graphics.Bitmap.createScaledBitmap(it, 320, (320 * it.height / it.width).coerceAtLeast(1), true) }
                    } finally {
                        retriever.release()
                    }
                }.getOrNull()
            }
        }
        PlayerSidePanel(onDismissRequest = { showFilterDialog = false }) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
                IconButton(onClick = { showFilterDialog = false }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, contentDescription = "Back", tint = MaterialTheme.colorScheme.onSurface)
                }
                Text("Visual Enhancer", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleLarge)
            }
            VisualFilterMode.entries.chunked(2).forEach { pair ->
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { mode ->
                        EnhancerCard(mode = mode, selected = filterMode == mode, preview = preview, modifier = Modifier.weight(1f)) {
                            applyFilterSelection(mode)
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Apply to all", color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                HdSwitch(
                    checked = filterForAll,
                    onCheckedChange = {
                        filterForAll = it
                        if (it) onSaveFilterPref(filterMode.name)
                    },
                )
            }
        }
    }

    if (showDeleteConfirm) {
        HdAlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Move to Trash?") },
            text = { Text("This video will be moved to Trash. You can restore it from the Trash later.") },
            confirmButton = { TextButton(onClick = { showDeleteConfirm = false; onDeleteCurrent() }) { Text("Move to Trash") } },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }

    if (showBookmarksDialog) {
        HdAlertDialog(
            onDismissRequest = { showBookmarksDialog = false },
            title = { Text("Bookmarks (${bookmarks.size}/50)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Button(
                        onClick = {
                            val now = player?.currentPosition ?: 0L
                            onAddBookmark(now) { msg -> hudToast = HudToast(Icons.Rounded.BookmarkAdd, msg) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Add at ${Formatters.formatDuration(player?.currentPosition ?: 0L)}") }
                    bookmarks.forEach { bm ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { player?.seekTo(bm.positionMs); showBookmarksDialog = false }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bm.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(Formatters.formatDuration(bm.positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { editingBookmark = bm; bookmarkLabelDraft = bm.label }, modifier = Modifier.size(40.dp)) { Icon(Icons.Rounded.Edit, "Rename bookmark", modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { onDeleteBookmark(bm.id) }, modifier = Modifier.size(40.dp)) { Icon(Icons.Rounded.Delete, "Delete bookmark", modifier = Modifier.size(18.dp)) }
                        }
                    }
                    if (bookmarks.isNotEmpty()) {
                        TextButton(onClick = onClearAllBookmarks, modifier = Modifier.align(Alignment.End)) { Text("Delete all", color = MaterialTheme.colorScheme.error) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBookmarksDialog = false }) { Text("Done") } },
        )
    }

    if (showSpeedDialog) {
        val presets = listOf(0.25f, 0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f, 4.0f, 6.0f, 8.0f)
        var showAdv by remember { mutableStateOf(false) }
        var remSpeed by remember(prefs.rememberSpeed) { mutableStateOf(prefs.rememberSpeed) }
        var lpSpeed by remember(prefs.longPressSpeed) { mutableFloatStateOf(prefs.longPressSpeed) }
        HdAlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text(if (showAdv) "Speed · Advanced" else "Speed · ${"%.2f".format(speed)}×") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (!showAdv) {
                        var lastDetent by remember { mutableIntStateOf((speed * 4f).toInt()) }
                        Slider(
                            value = speed.coerceIn(0.25f, 8.0f),
                            onValueChange = {
                                speed = it
                                player?.playbackParameters = PlaybackParameters(it)
                                val detent = (it * 4f).toInt()
                                if (detent != lastDetent) {
                                    lastDetent = detent
                                    tapHaptic()
                                }
                            },
                            valueRange = 0.25f..8.0f,
                        )
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            presets.forEach { p ->
                                TextButton(onClick = { tapHaptic(); speed = p; lastDetent = (p * 4f).toInt(); player?.playbackParameters = PlaybackParameters(p) }) {
                                    Text("${p.toString().removeSuffix(".0")}×", fontWeight = if (speed == p) FontWeight.Bold else FontWeight.Normal)
                                }
                            }
                        }
                        TextButton(onClick = { showAdv = true }, modifier = Modifier.fillMaxWidth()) { Text("Advanced settings ›") }
                    } else {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Remember speed", style = MaterialTheme.typography.bodyMedium)
                            HdSwitch(checked = remSpeed, onCheckedChange = { remSpeed = it; onSaveSpeedPrefs(remSpeed, lpSpeed) })
                        }
                        Text("Long-press boost speed: ${lpSpeed}×", style = MaterialTheme.typography.labelMedium)
                        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1.5f, 2.0f, 2.5f, 3.0f, 4.0f).forEach { s ->
                                TextButton(onClick = { lpSpeed = s; onSaveSpeedPrefs(remSpeed, lpSpeed) }) {
                                    Text(if (lpSpeed == s) "● ${s}×" else "${s}×")
                                }
                            }
                        }
                        TextButton(onClick = { showAdv = false }) { Text("‹ Back to speed") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Done") } },
        )
    }

    if (showAudioTrackDialog && player != null) {
        val audioGroups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        var audioDelayMs by remember { mutableIntStateOf(PlaybackService.audioDelayProcessor?.delayMs ?: 0) }
        HdAlertDialog(
            onDismissRequest = { showAudioTrackDialog = false },
            title = { Text("Audio track & delay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (audioGroups.isEmpty()) Text("No alternate audio tracks detected.", style = MaterialTheme.typography.bodySmall)
                    else {
                        audioGroups.forEachIndexed { gIdx, grp ->
                            val fmt = grp.getTrackFormat(0)
                            val label = listOfNotNull(fmt.label, fmt.language?.uppercase(), fmt.sampleMimeType?.substringAfter('/')).joinToString(" · ").ifBlank { "Track ${gIdx + 1}" }
                            TextButton(onClick = {
                                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setOverrideForType(TrackSelectionOverride(grp.mediaTrackGroup, 0)).build()
                                hudToast = HudToast(Icons.Rounded.Audiotrack, label)
                                showAudioTrackDialog = false
                            }, modifier = Modifier.fillMaxWidth()) { Text(if (grp.isSelected) "● $label" else label) }
                        }
                    }
                    HorizontalDivider()
                    Text("Audio delay: +${audioDelayMs} ms", style = MaterialTheme.typography.labelLarge)
                    Text("Delays PCM audio (0..+2000 ms) to match late video frames.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0, 100, 250, 500, 1000).forEach { ms ->
                            TextButton(onClick = {
                                audioDelayMs = ms
                                PlaybackService.audioDelayProcessor?.delayMs = ms
                                PlaybackDiagnostics.record("audioDelay set=+${ms}ms")
                            }) { Text(if (audioDelayMs == ms) "● +$ms" else "+$ms") }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAudioTrackDialog = false }) { Text("Close") } },
        )
    }

    if (showEmbeddedSubDialog && player != null) {
        val subGroups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT }
        HdAlertDialog(
            onDismissRequest = { showEmbeddedSubDialog = false },
            title = { Text("Embedded subtitles") },
            text = {
                Column {
                    TextButton(onClick = {
                        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
                        showEmbeddedSubDialog = false
                    }, modifier = Modifier.fillMaxWidth()) { Text("Disable embedded subtitles") }
                    subGroups.forEachIndexed { idx, grp ->
                        val fmt = grp.getTrackFormat(0)
                        val label = listOfNotNull(fmt.label, fmt.language?.uppercase()).joinToString(" · ").ifBlank { "Subtitle ${idx + 1}" }
                        TextButton(onClick = {
                            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setOverrideForType(TrackSelectionOverride(grp.mediaTrackGroup, 0)).build()
                            showEmbeddedSubDialog = false
                        }, modifier = Modifier.fillMaxWidth()) { Text(if (grp.isSelected) "● $label" else label) }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showEmbeddedSubDialog = false }) { Text("Close") } },
        )
    }

    if (showSleepDialog) {
        HdAlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep timer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("Off" to 0L, "15 min" to 15L, "30 min" to 30L, "60 min" to 60L).forEach { (label, mins) ->
                        TextButton(onClick = {
                            sleepAfterVideo = false
                            sleepDeadlineMs = if (mins == 0L) 0L else System.currentTimeMillis() + mins * 60_000L
                            hudToast = HudToast(Icons.Rounded.Timer, if (mins == 0L) "Timer off" else "Sleep in $label")
                            showSleepDialog = false
                        }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                    }
                    TextButton(onClick = { sleepDeadlineMs = 0L; sleepAfterVideo = true; showSleepDialog = false }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (sleepAfterVideo) "● Stop when video ends" else "Stop when current video ends")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customTimerInput,
                            onValueChange = { s -> customTimerInput = s.filter { it.isDigit() }.take(3) },
                            label = { Text("Custom min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = {
                            val mins = customTimerInput.toLongOrNull() ?: 0L
                            if (mins > 0L) {
                                sleepAfterVideo = false
                                sleepDeadlineMs = System.currentTimeMillis() + mins * 60_000L
                                showSleepDialog = false
                            }
                        }) { Text("Set") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close") } },
        )
    }

    if (showSubDialog) {
        val colorChoices = listOf(0xFFFFFFFFL, 0xFFFFEB3BL, 0xFF00E5FFL, 0xFF69F0AEL, 0xFFFFAB00L)
        val presetStyles = listOf(
            Triple("Classic", 0xFFFFFFFFL, 0.55f),
            Triple("Cinema", 0xFFFFEB3BL, 0.35f),
            Triple("Box", 0xFFFFFFFFL, 0.78f),
            Triple("Cyan", 0xFF00E5FFL, 0.45f),
            Triple("Clean", 0xFFFFFFFFL, 0.0f),
        )
        HdAlertDialog(
            onDismissRequest = { showSubDialog = false },
            title = { Text("Subtitles") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Show subtitles", style = MaterialTheme.typography.titleSmall)
                        HdSwitch(checked = subtitlesEnabled, onCheckedChange = { subtitlesEnabled = it })
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF0A0D14)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Preview subtitle",
                            color = Color(subFgColor),
                            fontSize = subFontSizeSp.coerceIn(12f, 26f).sp,
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = subBgAlpha), RoundedCornerShape(5.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Button(onClick = { subPicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Open external subtitle (SRT/VTT/ASS)") }
                    TextButton(onClick = { showSubDialog = false; showEmbeddedSubDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Select embedded track inside video") }
                    Text("Preset styles", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        presetStyles.forEach { (pName, pColor, pAlpha) ->
                            TextButton(onClick = { subFgColor = pColor; subBgAlpha = pAlpha }) { Text(pName) }
                        }
                    }
                    Text("Sync offset: ${subtitleDelayMs} ms", style = MaterialTheme.typography.labelLarge)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { subtitleDelayMs -= 500 }) { Text("-0.5") }
                        TextButton(onClick = { subtitleDelayMs -= 100 }) { Text("-0.1") }
                        TextButton(onClick = { subtitleDelayMs = 0 }) { Text("0") }
                        TextButton(onClick = { subtitleDelayMs += 100 }) { Text("+0.1") }
                        TextButton(onClick = { subtitleDelayMs += 500 }) { Text("+0.5") }
                    }
                    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        colorChoices.forEach { hex ->
                            Box(
                                modifier = Modifier.size(40.dp).clip(CircleShape).clickable { subFgColor = hex },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(modifier = Modifier.size(26.dp).clip(CircleShape).background(Color(hex)).border(if (subFgColor == hex) 2.5.dp else 1.dp, if (subFgColor == hex) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape))
                            }
                        }
                    }
                    Text("Size: ${subFontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelSmall)
                    Slider(value = subFontSizeSp, onValueChange = { subFontSizeSp = it }, valueRange = 12f..34f)
                    Text("Background: ${(subBgAlpha * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
                    Slider(value = subBgAlpha, onValueChange = { subBgAlpha = it }, valueRange = 0f..0.9f)
                    Text("Bottom margin: $subBottomMarginDp dp", style = MaterialTheme.typography.labelSmall)
                    Slider(value = subBottomMarginDp.toFloat(), onValueChange = { subBottomMarginDp = it.toInt() }, valueRange = 8f..96f)
                    if (subtitleCues.isNotEmpty()) TextButton(onClick = { subtitleCues = emptyList() }) { Text("Clear subtitles") }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onSaveSubStyle(subFontSizeSp, subBgAlpha, subFgColor, subBottomMarginDp)
                    if (!isVault && uriString.isNotBlank()) {
                        scope.launch {
                            runCatching {
                                subtitleAssocDao.upsert(
                                    SubtitleAssociationEntity(
                                        contentUri = uriString,
                                        subtitleUri = savedSubUri,
                                        enabled = subtitlesEnabled,
                                        delayMs = subtitleDelayMs,
                                        encoding = prefs.subEncoding.takeUnless { it == "AUTO" },
                                    )
                                )
                            }
                        }
                    }
                    showSubDialog = false
                }) { Text("Save") }
            },
        )
    }

    if (showAiDialog && !isVault && !inPipMode) {
        AiPlayerDialog(
            uriString = uriString,
            cues = subtitleCues,
            subtitleAssocDao = subtitleAssocDao,
            onSubtitle = { uri, cues ->
                savedSubUri = uri
                subtitleCues = cues
                subtitlesEnabled = true
            },
            onSeek = { player?.seekTo((it + subtitleDelayMs).coerceAtLeast(0L)) },
            onDismiss = { showAiDialog = false },
        )
    }

    BackHandler(enabled = touchLocked) {
        controlsVisible = true
        hudToast = HudToast(Icons.Rounded.Lock, "Screen locked — slide to unlock")
    }
    }

    // ---- Main Player Canvas ----
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(touchLocked, seekStepMs, speed, durationMs, prefs.longPressSpeed, prefs.hapticFeedback, prefs.doubleTapSeekEnabled, prefs.longPressSpeedEnabled) {
                if (touchLocked) return@pointerInput
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = { offset ->
                        if (isZoomed) {
                            tapHaptic()
                            zoomScale = 1.0f
                            hudToast = HudToast(Icons.Rounded.AspectRatio, "Zoom reset (1×)")
                            return@detectTapGestures
                        }
                        if (!prefs.doubleTapSeekEnabled) return@detectTapGestures
                        val p = player ?: return@detectTapGestures
                        val forward = offset.x >= size.width / 2f
                        val delta = if (forward) seekStepMs else -seekStepMs
                        val liveDur = p.duration.takeIf { it > 0L } ?: durationMs
                        val target = (p.currentPosition + delta).let { if (liveDur > 0L) it.coerceIn(0L, liveDur) else it.coerceAtLeast(0L) }
                        PlaybackDiagnostics.recordSeekRequest(target, liveDur.coerceAtLeast(0L), p.isCurrentMediaItemSeekable)
                        p.seekTo(target)
                        seekRippleForward = forward
                        seekRippleId++
                    },
                    // Hold the right half to fast-forward; letting go restores the chosen speed.
                    onPress = {
                        tryAwaitRelease()
                        if (longPressBoosted) {
                            longPressBoosted = false
                            player?.let { it.playbackParameters = PlaybackParameters(speed) }
                        }
                    },
                    onLongPress = { offset ->
                        if (!prefs.longPressSpeedEnabled || offset.x < size.width / 2f) return@detectTapGestures
                        val p = player ?: return@detectTapGestures
                        if (prefs.hapticFeedback) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        longPressBoosted = true
                        controlsVisible = false
                        p.playbackParameters = PlaybackParameters(prefs.longPressSpeed.coerceIn(1.25f, 4.0f))
                    },
                )
            }
            .pointerInput(touchLocked, prefs.pinchZoomEnabled) {
                if (touchLocked || !prefs.pinchZoomEnabled) return@pointerInput
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom != 1f) {
                        // Elastic rubber-band allowance (0.82x..3.4x) clamped cleanly on release.
                        zoomScale = (zoomScale * zoom).coerceIn(0.82f, 3.4f)
                    }
                }
            }
            .pointerInput(touchLocked, prefs.pinchZoomEnabled) {
                if (touchLocked || !prefs.pinchZoomEnabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.none { it.pressed }) {
                            val clamped = zoomScale.coerceIn(1.0f, 3.0f)
                            if (clamped != zoomScale) zoomScale = clamped
                        }
                    }
                }
            }
            .pointerInput(touchLocked, prefs.gestureBrightnessEnabled, prefs.gestureVolumeEnabled) {
                if (touchLocked) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = {
                        sideBrightness?.let { onSaveBrightness(it) }
                        sideBrightness = null
                        sideVolume = null
                    },
                    onDragCancel = { sideBrightness = null; sideVolume = null },
                ) { change, dragAmount ->
                    val isLeft = change.position.x < size.width / 2f
                    val delta = -dragAmount / size.height.toFloat()
                    if (isLeft) {
                        if (!prefs.gestureBrightnessEnabled) return@detectVerticalDragGestures
                        val activity = context as? ComponentActivity ?: return@detectVerticalDragGestures
                        val lp = activity.window.attributes
                        val cur = if (lp.screenBrightness < 0f) 0.5f else lp.screenBrightness
                        val next = (cur + delta).coerceIn(0.05f, 1.0f)
                        lp.screenBrightness = next
                        activity.window.attributes = lp
                        sideBrightness = next
                    } else {
                        if (!prefs.gestureVolumeEnabled) return@detectVerticalDragGestures
                        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                        val cur = sideVolume ?: (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max)
                        // Allow smooth 0%..200% boost (100%..200% drives LoudnessEnhancer up to +1200 mB!)
                        val prevVol = cur
                        val next = (cur + delta * 1.4f).coerceIn(0f, 2f)
                        if (prefs.hapticFeedback && ((prevVol <= 1.0f && next > 1.0f) || (prevVol > 1.0f && next <= 1.0f))) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        sideVolume = next
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (next.coerceAtMost(1f) * max).toInt().coerceIn(0, max), 0)
                        if (next > 1.0f) {
                            equalizerController.setVolumeBoostGain(((next - 1f) * 1200f).toInt())
                        } else {
                            equalizerController.setVolumeBoostGain(0)
                        }
                    }
                }
            }
            .pointerInput(touchLocked, durationMs, prefs.gestureSeekEnabled) {
                if (touchLocked || !prefs.gestureSeekEnabled) return@pointerInput
                var startPos = 0L
                var accum = 0L
                detectHorizontalDragGestures(
                    onDragStart = {
                        startPos = player?.currentPosition ?: 0L
                        accum = 0L
                        dragActive = true
                        dragTargetMs = startPos
                        dragDeltaMs = 0L
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        if (durationMs <= 0L) return@detectHorizontalDragGestures
                        accum += ((dragAmount / size.width.toFloat()) * 90_000L).toLong()
                        dragDeltaMs = accum
                        dragTargetMs = (startPos + accum).coerceIn(0L, durationMs)
                    },
                    onDragEnd = {
                        player?.let { p ->
                            PlaybackDiagnostics.recordSeekRequest(dragTargetMs, p.duration.coerceAtLeast(durationMs), p.isCurrentMediaItemSeekable)
                            p.seekTo(dragTargetMs)
                        }
                        dragActive = false
                    },
                    onDragCancel = { dragActive = false },
                )
            },
    ) {
        // Video Surface (NEVER recomposed on timeline ticker!)
        if (player != null) {
            key(useTextureSurface) {
                AndroidView(
                    factory = { ctx ->
                        val pv = if (useTextureSurface) {
                            LayoutInflater.from(ctx).inflate(R.layout.player_view_texture, null, false) as PlayerView
                        } else {
                            PlayerView(ctx).apply { useController = false }
                        }
                        pv.player = player
                        pv
                    },
                    update = { pv ->
                        pv.player = player
                        pv.resizeMode = when (ratioMode) {
                            AspectRatioMode.FIT, AspectRatioMode.ORIGINAL -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                            AspectRatioMode.RATIO_16_9, AspectRatioMode.RATIO_18_9, AspectRatioMode.RATIO_21_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                            AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
                            AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            AspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                        }
                        val contentFrame = pv.findViewById<AspectRatioFrameLayout>(androidx.media3.ui.R.id.exo_content_frame)
                        val forced = ratioMode.ratioValue
                        if (forced != null) {
                            contentFrame?.setAspectRatio(forced)
                        } else {
                            val vs = player.videoSize
                            if (vs.width > 0 && vs.height > 0) {
                                contentFrame?.setAspectRatio((vs.width.toFloat() * vs.pixelWidthHeightRatio) / vs.height.toFloat())
                            }
                        }
                        val sv = pv.videoSurfaceView
                        if (videoView !== sv) videoView = sv
                        val extractedSurface = (sv as? android.view.SurfaceView)?.holder?.surface
                        if (extractedSurface !== activeVideoSurface) activeVideoSurface = extractedSurface
                        if (sv != null && useTextureSurface && cachedFilterPaint != null) {
                            sv.setLayerType(View.LAYER_TYPE_HARDWARE, cachedFilterPaint)
                        } else {
                            sv?.setLayerType(View.LAYER_TYPE_NONE, null)
                        }
                    },
                    onRelease = { pv ->
                        activeVideoSurface = null
                        videoView = null
                        if (pv.player === player) pv.player = null
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = animatedZoomState.value
                            scaleX = if (mirrorVideo) -s else s
                            scaleY = s
                        },
                )
            }
        }

        // XPlayer night_mode_mask overlay
        if (nightMode) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0x6E120802)))
        }

        // Animated diagonal shimmer sweep when enabling Clarity / HDR Vibrant
        VisualBoostSweepOverlay(triggerId = boostSweepId, label = boostSweepLabel)

        // Animated radial double-tap seek ripple with 3 sequential chevrons (<< / >>)
        SeekRippleOverlay(
            triggerId = seekRippleId,
            isForward = seekRippleForward,
            label = if (seekRippleForward) "+${prefs.doubleTapSeekSec}s" else "-${prefs.doubleTapSeekSec}s",
            modifier = Modifier.align(if (seekRippleForward) Alignment.CenterEnd else Alignment.CenterStart),
        )

        // Isolated Subtitle ticker composable (never recomposes AndroidView!)
        if (subtitlesEnabled && subtitleCues.isNotEmpty() && !inPipMode) {
            SubtitleOverlayHost(
                player = player,
                cues = subtitleCues,
                delayMs = subtitleDelayMs,
                fgColor = Color(subFgColor),
                fontSizeSp = subFontSizeSp,
                bgAlpha = subBgAlpha,
                bottomPaddingDp = if (controlsVisible) subBottomMarginDp + 108 else subBottomMarginDp,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        // Buffering spinner — custom glowing dual-arc CinemaBufferingArc!
        if (isBuffering && !inPipMode) {
            CinemaBufferingArc(color = Color.White, modifier = Modifier.align(Alignment.Center).size(46.dp))
        }

        // Real camera shutter flash overlay when taking a screenshot!
        AnimatedVisibility(
            visible = shotFlashVisible,
            enter = fadeIn(tween(40)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.72f)))
        }

        // Subtle Reset 1x pill when pinched in
        AnimatedVisibility(
            visible = isZoomed && !inPipMode && !touchLocked,
            enter = fadeIn(HdMotion.fadeTween(reduceMotion)),
            exit = fadeOut(HdMotion.fadeTween(reduceMotion)),
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 64.dp),
        ) {
            PlayerGlassChip(onClick = { tapHaptic(); zoomScale = 1.0f }) {
                Text("${"%.1f".format(zoomScale)}× · Tap to reset", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            }
        }

        // Hold-to-fast-forward: only the progress line stays, with the speed badge riding on it.
        AnimatedVisibility(
            visible = longPressBoosted && !inPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding(),
        ) {
            BoostProgressLine(player, durationMs, "${prefs.longPressSpeed.toString().removeSuffix(".0")}x")
        }

        // XPlayer left vertical Brightness bar (shown only while dragging)
        sideBrightness?.let { b ->
            SideVerticalGestureBar(fraction = b, isBrightness = true, modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp))
        }
        // XPlayer right vertical Volume bar (shown only while dragging)
        sideVolume?.let { v ->
            SideVerticalGestureBar(fraction = v, isBrightness = false, modifier = Modifier.align(Alignment.CenterEnd).padding(end = 24.dp))
        }

        // XPlayer layout_player_thumb.xml — crisp bordered scrub preview card + downward pointer arrow
        AnimatedVisibility(visible = dragActive && !inPipMode, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.Center)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.smokeGlass(RoundedCornerShape(18.dp)).padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        scrubThumb?.let { bm ->
                            Image(bitmap = bm.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.width(136.dp).height(76.dp).clip(RoundedCornerShape(8.dp)))
                        }
                        val sign = if (dragDeltaMs >= 0) "+" else "-"
                        Text("$sign${Formatters.formatDuration(kotlin.math.abs(dragDeltaMs))}", color = HdTheme.colors.accent, style = MaterialTheme.typography.titleMedium)
                        Text("${Formatters.formatDuration(dragTargetMs)} / ${Formatters.formatDuration(durationMs)}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    }
            }
        }

        // Center HUD toast
        AnimatedVisibility(visible = hudToast != null && !dragActive && sideBrightness == null && sideVolume == null, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.Center)) {
            hudToast?.let { hud ->
                Box(Modifier.smokeGlass(RoundedCornerShape(999.dp))) {
                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        hud.icon?.let { Icon(it, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                        Text(hud.label, color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        errorMessage?.let { msg ->
            Surface(
                color = Color(0xF00B0D12),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(18.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(30.dp))
                    Text("Cannot play video", color = Color.White, style = MaterialTheme.typography.titleMedium)
                    Text(msg, color = Color.White.copy(alpha = 0.78f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onBack) { Text("Back", color = Color.White.copy(alpha = 0.85f)) }
                        TextButton(onClick = { showDiagnosticsDialog = true }) { Text("Diagnostics", color = HdTheme.colors.accent) }
                        Button(
                            onClick = {
                                errorMessage = null
                                player?.prepare()
                                player?.play()
                            },
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retry")
                        }
                    }
                }
            }
        }

        // ---- Controls Overlay (spring-based fade + scale, auto-hide timer unchanged) ----
        AnimatedVisibility(
            visible = touchLocked && controlsVisible && !inPipMode,
            enter = fadeIn(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) + scaleIn(initialScale = 0.9f, animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                SlideToUnlock(
                    onUnlock = { tapHaptic(); touchLocked = false },
                    modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 40.dp),
                )
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = controlsVisible && !inPipMode && !touchLocked,
                enter = if (reduceMotion) fadeIn(HdMotion.fadeTween(true)) else fadeIn(HdMotion.criticalSpring()) + slideInVertically(spring(dampingRatio = 0.78f, stiffness = 380f)) { -it / 2 },
                exit = fadeOut(HdMotion.fadeTween(reduceMotion, HdMotion.QuickMs)) + slideOutVertically(HdMotion.navTween(reduceMotion, HdMotion.ShortMs)) { -it / 2 },
                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            ) {
                    // Decluttered Top Bar + 5 focused primary actions (secondary tools live in Tools sheet).
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color(0xD8000000), Color(0x66000000), Color.Transparent)))
                            .statusBarsPadding()
                            .displayCutoutPadding()
                            .padding(top = 6.dp, bottom = 18.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBackIos, "Back", tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
                                )
                                val vs = player?.videoSize
                                val qual = if (vs != null && vs.height > 0) "${vs.height}p" else null
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (qual != null) MediaBadgePill(qual, containerColor = HdTheme.colors.accent.copy(alpha = 0.55f), contentColor = Color.White)
                                    if (isVault) MediaBadgePill("VAULT", containerColor = Color.White.copy(alpha = 0.2f), contentColor = Color.White)
                                    if (filterMode != VisualFilterMode.OFF) MediaBadgePill(filterMode.label, containerColor = Color(0xFF0EA5E9).copy(alpha = 0.45f), contentColor = Color.White)
                                    PlayerRemainingTimeLabel(player = player, durationMs = durationMs)
                                    PlayerStatusClockBattery()
                                }
                            }
                            IconButton(
                                onClick = {
                                    showCastIntro = true
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Rounded.Cast, "Cast", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                            IconButton(onClick = { showFilterDialog = true }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    Icons.Rounded.HighQuality, "Visual enhancer",
                                    tint = if (filterMode != VisualFilterMode.OFF) HdTheme.colors.accent else Color.White,
                                    modifier = Modifier.size(23.dp),
                                )
                            }
                            IconButton(onClick = { tapHaptic(); touchLocked = true }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.Lock, "Lock screen", tint = Color.White, modifier = Modifier.size(21.dp))
                            }
                            if (hasQueue) {
                                IconButton(onClick = { showQueueSheet = true }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.AutoMirrored.Rounded.PlaylistPlay, "Queue", tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                            }
                            IconButton(onClick = { showMenuSheet = true }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.MoreVert, "More", tint = Color.White)
                            }
                        }

                    }
            }

            // Centre transport, as on iOS. Hidden while scrubbing so the preview stays clear.
            AnimatedVisibility(
                visible = controlsVisible && !inPipMode && !touchLocked && !dragActive,
                enter = fadeIn(HdMotion.fadeTween(reduceMotion)) + scaleIn(initialScale = 0.9f),
                exit = fadeOut(HdMotion.fadeTween(reduceMotion, HdMotion.QuickMs)) + scaleOut(targetScale = 0.92f),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                                if (hasQueue) {
                                    PlayerTransportButton(
                                        icon = Icons.Rounded.SkipPrevious,
                                        contentDescription = "Previous",
                                        filled = false,
                                        onClick = { tapHaptic(); player?.seekToPreviousMediaItem() },
                                    )
                                }
                                PlayerTransportButton(
                                    icon = Icons.Rounded.Replay10,
                                    spinDegrees = -50f,
                                    contentDescription = "Back ${prefs.doubleTapSeekSec}s",
                                    onClick = {
                                        tapHaptic()
                                        player?.let { p ->
                                            val target = (p.currentPosition - seekStepMs).coerceAtLeast(0L)
                                            PlaybackDiagnostics.recordSeekRequest(target, p.duration.coerceAtLeast(durationMs), p.isCurrentMediaItemSeekable)
                                            p.seekTo(target)
                                            hudToast = HudToast(Icons.Rounded.Replay10, "-${prefs.doubleTapSeekSec}s")
                                        }
                                    },
                                )
                                PlayerHeroPlayButton(
                                    isPlaying = isPlaying,
                                    accentColor = HdTheme.colors.accent,
                                    onClick = {
                                        tapHaptic()
                                        player?.let { if (it.isPlaying) it.pause() else it.play() }
                                    },
                                )
                                PlayerTransportButton(
                                    icon = Icons.Rounded.Forward10,
                                    spinDegrees = 50f,
                                    contentDescription = "Forward ${prefs.doubleTapSeekSec}s",
                                    onClick = {
                                        tapHaptic()
                                        player?.let { p ->
                                            val liveDur = p.duration.takeIf { it > 0L } ?: durationMs
                                            val target = (p.currentPosition + seekStepMs).let { if (liveDur > 0L) it.coerceAtMost(liveDur) else it.coerceAtLeast(0L) }
                                            PlaybackDiagnostics.recordSeekRequest(target, liveDur.coerceAtLeast(0L), p.isCurrentMediaItemSeekable)
                                            p.seekTo(target)
                                            hudToast = HudToast(Icons.Rounded.Forward10, "+${prefs.doubleTapSeekSec}s")
                                        }
                                    },
                                )
                                if (hasQueue) {
                                    PlayerTransportButton(
                                        icon = Icons.Rounded.SkipNext,
                                        contentDescription = "Next",
                                        filled = false,
                                        onClick = { tapHaptic(); player?.seekToNextMediaItem() },
                                    )
                                }
                }
            }

            // Bottom zone: floating pills + frosted glass deck (RenderEffect blur on API 31+, scrim fallback).
            AnimatedVisibility(
                visible = controlsVisible && !inPipMode && !touchLocked,
                enter = if (reduceMotion) fadeIn(HdMotion.fadeTween(true)) else fadeIn(HdMotion.criticalSpring()) + slideInVertically(spring(dampingRatio = 0.78f, stiffness = 380f)) { it / 2 },
                exit = fadeOut(HdMotion.fadeTween(reduceMotion, HdMotion.QuickMs)) + slideOutVertically(HdMotion.navTween(reduceMotion, HdMotion.ShortMs)) { it / 2 },
                modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter),
            ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .displayCutoutPadding()
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (autoResumedFromMs != null) {
                            FloatingStatusPill(
                                text = "Continued from ${Formatters.formatDuration(autoResumedFromMs)}",
                                actionLabel = "Start Over",
                                onAction = onStartOver,
                                onClose = onDismissAutoResumePill,
                            )
                            Spacer(Modifier.height(6.dp))
                        }
                        if (abRepeat.isActive || abRepeat.startMs != null) {
                            FloatingStatusPill(
                                text = if (abRepeat.isActive) "AB Repeating…" else "Point A set — tap AB for B",
                                actionLabel = "Reset",
                                onAction = { tapHaptic(); abRepeat = AbRepeatBounds() },
                                onClose = { tapHaptic(); abRepeat = AbRepeatBounds() },
                            )
                            Spacer(Modifier.height(6.dp))
                        }

                        PlayerGlassDeck {
                            val timeline: @Composable () -> Unit = {
                            // Isolated per-frame timeline leaf -> video surface never recomposes!
                            PlayerTimelineBar(
                                player = player,
                                isPlaying = isPlaying,
                                isBuffering = isBuffering,
                                durationMs = durationMs,
                                bookmarks = bookmarks,
                                abRepeat = abRepeat,
                                dragActive = dragActive,
                                dragTargetMs = dragTargetMs,
                                showRemaining = showRemainingTime,
                                videoUri = if (isVault) "" else uriString,
                                hapticsEnabled = prefs.hapticFeedback,
                                onToggleRemaining = { tapHaptic(); showRemainingTime = !showRemainingTime },
                                onSeekDrag = { target ->
                                    dragActive = true
                                    dragDeltaMs = target - (player?.currentPosition ?: 0L)
                                    dragTargetMs = target
                                },
                                onSeekCommit = { target ->
                                    player?.let { p ->
                                        PlaybackDiagnostics.recordSeekRequest(target, p.duration.coerceAtLeast(durationMs), p.isCurrentMediaItemSeekable)
                                        p.seekTo(target)
                                    }
                                    dragActive = false
                                },
                            )
                            }

                            val wideDeck = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp >= 600
                            val actions: @Composable () -> Unit = {
                                IconButton(onClick = { showSubDialog = true }) {
                                    Icon(Icons.Rounded.ClosedCaption, "Subtitles", tint = if (subtitleCues.isNotEmpty()) HdTheme.colors.accent else PlayerGlass.content, modifier = Modifier.size(20.dp))
                                }
                                TextButton(onClick = { tapHaptic(); showSpeedDialog = true }) {
                                    Text(
                                        (if (speed % 1f == 0f) speed.toInt().toString() else "%.2f".format(speed).trimEnd('0')) + "\u00d7",
                                        color = PlayerGlass.content, fontWeight = FontWeight.Bold,
                                    )
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                    IconButton(onClick = { tapHaptic(); onEnterPip() }) {
                                        Icon(Icons.Rounded.PictureInPictureAlt, "Pop-up Play", tint = PlayerGlass.content, modifier = Modifier.size(20.dp))
                                    }
                                }
                                PlayerGlassChip(
                                    onClick = {
                                        tapHaptic()
                                        val all = AspectRatioMode.entries
                                        ratioMode = all[(all.indexOf(ratioMode) + 1) % all.size]
                                        onSaveRatioPref(ratioMode.name)
                                        hudToast = HudToast(Icons.Rounded.AspectRatio, ratioMode.label)
                                    },
                                    onLongClick = { tapHaptic(); showRatioDialog = true },
                                ) {
                                    Icon(Icons.Rounded.AspectRatio, contentDescription = ratioMode.label, tint = PlayerGlass.content, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { tapHaptic(); manualOrientationLocked = true; onToggleOrientation() }) {
                                    Icon(Icons.Rounded.ScreenRotation, "Rotate", tint = PlayerGlass.content, modifier = Modifier.size(20.dp))
                                }
                            }
                            if (wideDeck) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.weight(1f)) { timeline() }
                                    actions()
                                }
                            } else {
                                timeline()
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) { actions() }
                            }
                        }
                    }
            }
        }
    }
}

/** Isolated leaf composable: interpolates position per frame via withFrameNanos while playing, never recomposing video surface! */
@Composable
private fun PlayerTimelineBar(
    player: Player?,
    isPlaying: Boolean,
    isBuffering: Boolean,
    durationMs: Long,
    bookmarks: List<VideoBookmarkEntity>,
    abRepeat: AbRepeatBounds,
    dragActive: Boolean,
    dragTargetMs: Long,
    showRemaining: Boolean,
    hapticsEnabled: Boolean,
    onToggleRemaining: () -> Unit,
    onSeekDrag: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
    videoUri: String = "",
) {
    // Frame preview while dragging: cached 4s buckets, serialized retriever, silently disabled if the source can't be opened.
    val previewCtx = LocalContext.current
    val retrieverHolder = remember(videoUri) { arrayOfNulls<MediaMetadataRetriever>(1) }
    val retrieverLock = remember(videoUri) { Mutex() }
    val frameCache = remember(videoUri) { LruCache<Long, ImageBitmap>(32) }
    DisposableEffect(videoUri) {
        onDispose {
            runCatching { retrieverHolder[0]?.release() }
            retrieverHolder[0] = null
        }
    }
    val previewProvider: (suspend (Long) -> ImageBitmap?)? = remember(videoUri) {
        if (videoUri.isBlank() || !(videoUri.startsWith("content://") || videoUri.startsWith("file://"))) {
            null
        } else {
            val fetch: suspend (Long) -> ImageBitmap? = fetch@{ posMs: Long ->
                val cached: ImageBitmap? = frameCache.get(posMs)
                if (cached != null) return@fetch cached
                val loaded: ImageBitmap? = withContext(Dispatchers.IO) {
                    retrieverLock.withLock {
                        runCatching {
                            val r = retrieverHolder[0] ?: MediaMetadataRetriever().also {
                                it.setDataSource(previewCtx, android.net.Uri.parse(videoUri))
                                retrieverHolder[0] = it
                            }
                            val bmp: android.graphics.Bitmap? = if (Build.VERSION.SDK_INT >= 27) {
                                r.getScaledFrameAtTime(posMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, 224, 126)
                            } else {
                                r.getFrameAtTime(posMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                                    ?.let { android.graphics.Bitmap.createScaledBitmap(it, 224, 126, true) }
                            }
                            bmp?.asImageBitmap()
                        }.getOrNull()
                    }
                }
                if (loaded != null) frameCache.put(posMs, loaded)
                loaded
            }
            fetch
        }
    }
    var livePosMs by remember { mutableLongStateOf(player?.currentPosition?.coerceAtLeast(0L) ?: 0L) }
    var bufferedMs by remember { mutableLongStateOf(player?.bufferedPosition?.coerceAtLeast(0L) ?: 0L) }
    var liveDurMs by remember { mutableLongStateOf(durationMs) }

    val markers = remember(bookmarks) { bookmarks.map { SeekBarMarker(it.positionMs) } }

    // Per-frame interpolation while actively playing; re-syncs cleanly on seek/pause/buffering and every ~500ms.
    LaunchedEffect(player, isPlaying, isBuffering, dragActive, durationMs) {
        val p = player ?: return@LaunchedEffect
        liveDurMs = durationMs.takeIf { it > 0L } ?: p.duration.coerceAtLeast(0L)
        var basePosMs = p.currentPosition.coerceAtLeast(0L)
        var baseSpeed = p.playbackParameters.speed.coerceAtLeast(0.1f)
        livePosMs = basePosMs
        bufferedMs = p.bufferedPosition.coerceAtLeast(0L)

        if (isPlaying && !isBuffering && !dragActive) {
            var baseFrameNanos = 0L
            var lastSyncNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (baseFrameNanos == 0L) {
                        baseFrameNanos = frameNanos
                        lastSyncNanos = frameNanos
                    }
                    if (frameNanos - lastSyncNanos >= 500_000_000L) {
                        basePosMs = p.currentPosition.coerceAtLeast(0L)
                        baseSpeed = p.playbackParameters.speed.coerceAtLeast(0.1f)
                        baseFrameNanos = frameNanos
                        lastSyncNanos = frameNanos
                        bufferedMs = p.bufferedPosition.coerceAtLeast(0L)
                        if (liveDurMs <= 0L) liveDurMs = p.duration.coerceAtLeast(0L)
                    }
                    val elapsedMs = ((frameNanos - baseFrameNanos) / 1_000_000.0 * baseSpeed).toLong()
                    val interpolated = basePosMs + elapsedMs
                    livePosMs = if (liveDurMs > 0L) interpolated.coerceIn(0L, liveDurMs) else interpolated.coerceAtLeast(0L)
                }
            }
        } else {
            while (true) {
                livePosMs = p.currentPosition.coerceAtLeast(0L)
                bufferedMs = p.bufferedPosition.coerceAtLeast(0L)
                if (liveDurMs <= 0L) liveDurMs = p.duration.coerceAtLeast(0L)
                delay(250L)
            }
        }
    }

    val shownPos = if (dragActive) dragTargetMs else livePosMs

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = Formatters.formatDuration(shownPos),
            color = PlayerGlass.content.copy(alpha = 0.92f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(end = 8.dp),
        )
        SmoothSeekBar(
            positionMs = livePosMs,
            durationMs = liveDurMs,
            bufferedMs = bufferedMs,
            markers = markers,
            abStartMs = abRepeat.startMs,
            abEndMs = abRepeat.endMs,
            accentColor = HdTheme.colors.accent,
            isDragging = dragActive,
            dragTargetMs = dragTargetMs,
            hapticsEnabled = hapticsEnabled,
            onSeekDrag = onSeekDrag,
            onSeekCommit = onSeekCommit,
            formatTime = Formatters::formatDuration,
            modifier = Modifier.weight(1f),
            previewFrame = previewProvider,
        )
        Text(
            text = if (showRemaining) "-${Formatters.formatDuration((liveDurMs - shownPos).coerceAtLeast(0L))}"
            else Formatters.formatDuration(liveDurMs),
            color = PlayerGlass.content.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .padding(start = 8.dp)
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onToggleRemaining)
                .padding(horizontal = 2.dp, vertical = 8.dp),
        )
    }
}

/** Isolated meta-row remaining time pill (ticks every 1s without recomposing video surface or top bar!). */
@Composable
private fun PlayerRemainingTimeLabel(player: Player?, durationMs: Long) {
    var remText by remember { mutableStateOf("") }
    LaunchedEffect(player, durationMs) {
        while (true) {
            val p = player
            val dur = durationMs.takeIf { it > 0L } ?: (p?.duration?.coerceAtLeast(0L) ?: 0L)
            if (p != null && dur > 0L) {
                val rem = (dur - p.currentPosition.coerceAtLeast(0L)).coerceAtLeast(0L)
                remText = "${Formatters.formatDuration(rem)} left"
            } else {
                remText = ""
            }
            delay(1_000L)
        }
    }
    if (remText.isNotEmpty()) {
        Text(
            text = remText,
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

/** Isolated subtitle poller composable so cue changes never recompose the video player! */
@Composable
private fun SubtitleOverlayHost(
    player: Player?,
    cues: List<SubtitleCue>,
    delayMs: Long,
    fgColor: Color,
    fontSizeSp: Float,
    bgAlpha: Float,
    bottomPaddingDp: Int,
    modifier: Modifier = Modifier,
) {
    var posMs by remember { mutableLongStateOf(player?.currentPosition ?: 0L) }
    LaunchedEffect(player) {
        while (true) {
            player?.let { posMs = it.currentPosition.coerceAtLeast(0L) }
            delay(200L)
        }
    }
    val cue = remember(cues, posMs, delayMs) { SubtitleParser.activeCueText(cues, posMs, delayMs) }
    if (cue != null) {
        Text(
            text = cue,
            color = fgColor,
            fontSize = fontSizeSp.sp,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge.copy(
                shadow = Shadow(color = Color.Black, offset = Offset(1f, 2f), blurRadius = 4f),
            ),
            modifier = modifier
                .padding(bottom = bottomPaddingDp.dp, start = 20.dp, end = 20.dp)
                .background(Color.Black.copy(alpha = bgAlpha), RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** Isolated live Clock + Battery pill for fullscreen player top bar (updates every 30s — zero lag!). */
@Composable
private fun PlayerStatusClockBattery() {
    val ctx = LocalContext.current
    var clockText by remember { mutableStateOf("") }
    var batteryPct by remember { mutableIntStateOf(-1) }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            val bIntent = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val lvl = bIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = bIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            batteryPct = if (lvl >= 0 && scale > 0) (lvl * 100) / scale else -1
            delay(30_000L)
        }
    }
    if (clockText.isNotEmpty()) {
        Text(
            text = if (batteryPct >= 0) "$clockText · $batteryPct%" else clockText,
            color = Color.White.copy(alpha = 0.72f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
        )
    }
}

@Composable
private fun SideVerticalGestureBar(fraction: Float, isBrightness: Boolean, modifier: Modifier = Modifier) {
    val boosted = !isBrightness && fraction > 1.0f
    val fillFrac = (if (boosted) fraction / 2f else fraction).coerceIn(0f, 1f)
    val fillColor = if (boosted) Color(0xFFF59E0B) else Color.White.copy(alpha = 0.92f)
    val iconTint = if (fillFrac > 0.2f) Color(0xFF1C1C1E) else Color.White
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            if (boosted) "${(fraction * 100).toInt()}%+" else "${(fraction * 100).toInt()}%",
            color = if (boosted) Color(0xFFFBBF24) else Color.White,
            style = MaterialTheme.typography.labelMedium,
        )
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(172.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0x8C1C1C1E))
                .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(24.dp)),
        ) {
            Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(fillFrac).align(Alignment.BottomCenter).background(fillColor))
            Box(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)) {
                if (isBrightness) {
                    AnimatedBrightnessSunIcon(fraction = fraction.coerceIn(0f, 1f), tint = iconTint)
                } else {
                    AnimatedVolumeWaveIcon(fraction = fraction.coerceIn(0f, 1f), tint = iconTint)
                }
            }
        }
    }
}

/** Lock-screen control: drag the knob to the end to unlock, so a stray tap does nothing. */
@Composable
private fun SlideToUnlock(onUnlock: () -> Unit, modifier: Modifier = Modifier) {
    val travelPx = with(LocalDensity.current) { 180.dp.toPx() }
    var dragPx by remember { mutableStateOf(0f) }
    Box(
        modifier = modifier
            .width(244.dp)
            .height(64.dp)
            .smokeGlass(CircleShape)
            .semantics { onClick(label = "Unlock") { onUnlock(); true } }
            .padding(6.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            "Slide to unlock",
            color = Color.White.copy(alpha = 0.85f * (1f - dragPx / travelPx)),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.align(Alignment.Center).padding(start = 40.dp),
        )
        Box(
            modifier = Modifier
                .offset { IntOffset(dragPx.roundToInt(), 0) }
                .size(52.dp)
                .clip(CircleShape)
                .background(Color.White)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = { if (dragPx >= travelPx * 0.8f) onUnlock() else dragPx = 0f },
                        onDragCancel = { dragPx = 0f },
                    ) { change, amount ->
                        change.consume()
                        dragPx = (dragPx + amount).coerceIn(0f, travelPx)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = HdTheme.colors.accent, modifier = Modifier.size(24.dp))
        }
    }
}

@Composable
private fun PopupTheme(light: Boolean, graphics: GraphicsSetting, content: @Composable () -> Unit) {
    if (light) HdPlayerTheme(appearance = AppearanceMode.LIGHT, graphics = graphics, content = content) else content()
}

/** Hold-to-fast-forward bar: the speed badge is the playhead, growing from a dot and shrinking back on release. */
@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun AnimatedVisibilityScope.BoostProgressLine(player: Player?, durationMs: Long, label: String) {
    var fraction by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(player, durationMs) {
        while (true) {
            withFrameNanos { }
            val p = player
            val total = durationMs.takeIf { it > 0L } ?: p?.duration?.coerceAtLeast(0L) ?: 0L
            if (p != null && total > 0L) fraction = (p.currentPosition.toFloat() / total).coerceIn(0f, 1f)
        }
    }
    val open by transition.animateFloat(
        transitionSpec = { spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow) },
        label = "boostBadge",
    ) { if (it == EnterExitState.Visible) 1f else 0f }
    val grow = open.coerceIn(0f, 1.1f)
    val accent = HdTheme.colors.accent
    val badgeWidth = 14.dp + 52.dp * grow
    val badgeHeight = 14.dp + 12.dp * grow
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp).height(30.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val playhead = maxWidth * fraction
        // Centred on the playhead, but never pushed off either end of the line.
        val badgeX = (playhead - badgeWidth / 2).coerceIn(0.dp, (maxWidth - badgeWidth).coerceAtLeast(0.dp))
        Box(Modifier.fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.3f))) {
            Box(Modifier.fillMaxWidth(fraction).height(3.dp).background(accent))
        }
        Row(
            modifier = Modifier.offset(x = badgeX).width(badgeWidth).height(badgeHeight).clip(CircleShape).background(accent),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (open > 0.6f) {
                Text(label, color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun PlaybackPanelRow(icon: ImageVector, label: String, value: String, divider: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, color = Color(0xFF0A84FF), style = MaterialTheme.typography.bodyMedium)
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
    }
    if (divider) HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f), modifier = Modifier.padding(start = 48.dp))
}

@Composable
private fun FloatingStatusPill(text: String, actionLabel: String, onAction: () -> Unit, onClose: () -> Unit) {
    Surface(color = Color(0xCC12151E), shape = RoundedCornerShape(999.dp), modifier = Modifier.pressScale(0.96f)) {
        Row(
            modifier = Modifier.padding(start = 2.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Close, "Dismiss", tint = Color.White.copy(alpha = 0.72f), modifier = Modifier.size(16.dp))
            }
            Text(text, color = Color.White, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.width(4.dp))
            Text(actionLabel, color = HdTheme.colors.accent, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onAction).padding(horizontal = 6.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun GridSheetAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurface, enabled: Boolean = true, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.pressScale(0.92f).clip(RoundedCornerShape(12.dp)).clickable(enabled = enabled, onClick = onClick).padding(vertical = 8.dp),
    ) {
        Icon(icon, label, tint = if (enabled) tint else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f), modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(label, color = if (enabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun OptionPillChip(icon: ImageVector, label: String, active: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .pressScale(0.92f)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) HdTheme.colors.accent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Icon(icon, label, tint = if (active) HdTheme.colors.accent else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(3.dp))
        Text(label, color = if (active) HdTheme.colors.accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

/** Reads at most [maxBytes] from [input] so accidentally picking a large video never OOMs. */
private fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray? {
    val out = java.io.ByteArrayOutputStream()
    val buf = ByteArray(8192)
    var total = 0
    while (true) {
        val n = input.read(buf)
        if (n <= 0) break
        total += n
        if (total > maxBytes) return null
        out.write(buf, 0, n)
    }
    return out.toByteArray()
}


/** Preset tile for the Visual Enhancer panel: gradient preview, name, white outline when selected. */
@Composable
private fun EnhancerCard(mode: VisualFilterMode, selected: Boolean, preview: android.graphics.Bitmap?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val brush = when (mode) {
        VisualFilterMode.OFF -> Brush.verticalGradient(listOf(Color(0xFF2B2B2B), Color(0xFF202020)))
        VisualFilterMode.CLARITY -> Brush.verticalGradient(listOf(Color(0xFF9BD97C), Color(0xFF1F5E2B)))
        VisualFilterMode.HDR -> Brush.verticalGradient(listOf(Color(0xFFFFA24A), Color(0xFF14204A)))
        VisualFilterMode.ULTRA_CLEAR -> Brush.verticalGradient(listOf(Color(0xFFE5534B), Color(0xFF0E3B3B)))
        VisualFilterMode.ARCTIC -> Brush.verticalGradient(listOf(Color(0xFF4CC2FF), Color(0xFF1263C9)))
        VisualFilterMode.WARM -> Brush.verticalGradient(listOf(Color(0xFFFFC04A), Color(0xFFE8731A)))
        else -> Brush.verticalGradient(listOf(Color(0xFF8B7CF6), Color(0xFF33305E)))
    }
    Box(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(brush)
            .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)) else Modifier)
            .clickable(onClick = onClick),
    ) {
        if (preview != null) {
            Image(
                bitmap = preview.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = mode.colorMatrixArray()?.let { androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(it)) },
                modifier = Modifier.fillMaxSize(),
            )
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0xCC000000))))
        } else if (mode == VisualFilterMode.OFF) {
            Icon(Icons.Rounded.Block, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.align(Alignment.Center).size(34.dp))
        }
        Text(
            mode.label,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
        )
    }
}
