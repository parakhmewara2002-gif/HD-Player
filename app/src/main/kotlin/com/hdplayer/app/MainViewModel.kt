package com.hdplayer.app

import kotlinx.coroutines.flow.flowOn
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import com.hdplayer.core.common.update.UpdateChecker
import com.hdplayer.core.database.AudioCacheDao
import com.hdplayer.core.database.EqPresetDao
import com.hdplayer.core.database.EqPresetEntity
import com.hdplayer.core.database.PlaybackHistoryDao
import com.hdplayer.core.database.PlaybackHistoryEntity
import com.hdplayer.core.database.PlaylistDao
import com.hdplayer.core.database.PlaylistEntity
import com.hdplayer.core.database.PlaylistEntryEntity
import com.hdplayer.core.database.TrashFallbackDao
import com.hdplayer.core.database.TrashFallbackEntryEntity
import com.hdplayer.core.database.VaultDao
import com.hdplayer.core.database.VaultEntryEntity
import com.hdplayer.core.database.VideoCacheDao
import com.hdplayer.core.mediaindex.AudioItem
import com.hdplayer.core.mediaindex.DuplicateGroup
import com.hdplayer.core.mediaindex.ExtendedMediaRepository
import com.hdplayer.core.mediaindex.FolderSummary
import com.hdplayer.core.mediaindex.MediaIndexRepository
import com.hdplayer.core.mediaindex.SortField
import com.hdplayer.core.mediaindex.StatusMediaItem
import com.hdplayer.core.mediaindex.VideoItem
import com.hdplayer.core.player.EqualizerController
import com.hdplayer.core.player.EqualizerSnapshot
import com.hdplayer.core.preferences.PlayerPreferences
import com.hdplayer.core.preferences.PreferencesRepository
import com.hdplayer.core.security.VaultPinStore
import com.hdplayer.core.security.VaultSessionGate
import com.hdplayer.core.security.VaultStorageManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** SharedPreferences file mapping hidden bucket ids to folder names. */
const val HIDDEN_FOLDER_NAMES = "hdplayer_hidden_folder_names"

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    val preferences: PreferencesRepository,
    val mediaIndex: MediaIndexRepository,
    val extendedMedia: ExtendedMediaRepository,
    private val videoCacheDao: VideoCacheDao,
    private val audioCacheDao: AudioCacheDao,
    private val historyDao: PlaybackHistoryDao,
    private val playlistDao: PlaylistDao,
    private val vaultDao: VaultDao,
    private val trashDao: TrashFallbackDao,
    private val eqPresetDao: EqPresetDao,
    val equalizerController: EqualizerController,
    val vaultPinStore: VaultPinStore,
    val vaultStorage: VaultStorageManager,
    val updateChecker: UpdateChecker,
) : ViewModel() {

    val prefs: StateFlow<PlayerPreferences> = preferences.preferences.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        PlayerPreferences(),
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing

    private val _isAudioRefreshing = MutableStateFlow(false)
    val isAudioRefreshing: StateFlow<Boolean> = _isAudioRefreshing

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner

    private val _eqSnapshot = MutableStateFlow(equalizerController.snapshot())
    val eqSnapshot: StateFlow<EqualizerSnapshot> = _eqSnapshot

    private val _trashedApi30 = MutableStateFlow<List<VideoItem>>(emptyList())
    val trashedApi30: StateFlow<List<VideoItem>> = _trashedApi30

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked

    private val _duplicateGroups = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val duplicateGroups: StateFlow<List<DuplicateGroup>> = _duplicateGroups

    private val _cleanerScanning = MutableStateFlow(false)
    val cleanerScanning: StateFlow<Boolean> = _cleanerScanning

    private val _statusItems = MutableStateFlow<List<StatusMediaItem>>(emptyList())
    val statusItems: StateFlow<List<StatusMediaItem>> = _statusItems

    val audioTracks: StateFlow<List<AudioItem>> = audioCacheDao.observeAll()
        .combine(_searchQuery) { list, q ->
            val mapped = list.map { with(ExtendedMediaRepository) { it.toDomain() } }
            if (q.isBlank()) mapped else mapped.filter {
                it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val rawVideos: StateFlow<List<VideoItem>> = videoCacheDao.observeVisibleVideos()
        .combine(prefs) { list, p ->
            val domain = list.map { with(MediaIndexRepository) { it.toDomain() } }
            val field = runCatching { SortField.valueOf(p.sortField) }.getOrDefault(SortField.DATE)
            MediaIndexRepository.sortVideos(domain, field, p.sortAscending)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val filteredVideos: StateFlow<List<VideoItem>> = rawVideos
        .combine(_searchQuery) { list, q ->
            if (q.isBlank()) list else list.filter {
                it.displayName.contains(q, ignoreCase = true) || it.folderName.contains(q, ignoreCase = true)
            }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val folders: StateFlow<List<FolderSummary>> = filteredVideos
        .combine(_searchQuery) { list, _ -> MediaIndexRepository.aggregateFolders(list) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favorites: StateFlow<List<VideoItem>> = videoCacheDao.observeFavorites()
        .combine(_searchQuery) { list, _ -> list.map { with(MediaIndexRepository) { it.toDomain() } } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _missingUris = MutableStateFlow<Set<String>>(emptySet())

    val history: StateFlow<List<PlaybackHistoryEntity>> = historyDao.observeAll()
        .combine(_missingUris) { list, missing -> list.filterNot { it.contentUri in missing } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = playlistDao.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val audioFolders: StateFlow<Map<String, String>> = extendedMedia.audioFolders

    val vaultEntries: StateFlow<List<VaultEntryEntity>> = vaultDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val trashFallbackEntries: StateFlow<List<TrashFallbackEntryEntity>> = trashDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val eqPresets: StateFlow<List<EqPresetEntity>> = eqPresetDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun observeAllPlaylistEntries() = playlistDao.observeAllEntries()
    fun observePlaylistEntries(playlistId: Long) = playlistDao.observeEntries(playlistId)

    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun clearBanner() { _statusBanner.value = null }
    fun notifyUser(message: String) { _statusBanner.value = message }

    private val refreshMutex = Mutex()

    init {
        // Refresh when files change outside the app. collectLatest + delay debounces bursts.
        viewModelScope.launch {
            mediaIndex.observeMediaStoreChanges().drop(1).collectLatest {
                delay(800)
                refreshIfReady()
            }
        }
    }

    /** Background refresh without the loading indicator; no-op before onboarding. */
    fun refreshIfReady() {
        viewModelScope.launch {
            if (preferences.preferences.first().onboardingCompleted) {
                refreshLibrary(silent = true)
                refreshAudioLibrary(silent = true)
            }
        }
    }

    fun refreshLibrary(silent: Boolean = false) {
        viewModelScope.launch {
            refreshMutex.withLock {
                if (!silent) _isRefreshing.value = true
                try {
                    val p = preferences.preferences.first()
                    mediaIndex.refreshIndex(
                        safFolders = p.safFolders,
                        excludedFolders = p.excludedFolders,
                        minDurationMs = p.minVideoDurationMs,
                        showHiddenNomedia = p.showHiddenNomedia,
                    )
                    _missingUris.value = mediaIndex.findMissing(historyDao.observeAll().first().map { it.contentUri })
                    mediaIndex.purgeExpiredFallbackTrash()
                    _trashedApi30.value = mediaIndex.queryTrashedVideosApi30()
                } finally {
                    if (!silent) _isRefreshing.value = false
                }
            }
        }
    }

    /** Permanently deletes the videos of a user-picked (SAF) folder. */
    fun deleteSafFolderVideos(bucketId: String) {
        viewModelScope.launch {
            val uris = rawVideos.value.filter { it.bucketId == bucketId }.map { it.contentUri }
            val deleted = mediaIndex.deleteSafDocuments(uris)
            _statusBanner.value = if (deleted == uris.size) {
                "Deleted $deleted videos."
            } else {
                "Deleted $deleted of ${uris.size}. For the rest, add the folder again or use a file manager."
            }
            refreshLibrary()
        }
    }

    fun addSafFolder(uri: Uri) {
        viewModelScope.launch {
            preferences.addSafFolder(uri.toString())
            refreshLibrary()
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingCompleted(true)
            refreshLibrary()
        }
    }

    fun toggleFavorite(video: VideoItem) {
        viewModelScope.launch { videoCacheDao.setFavorite(video.contentUri, !video.isFavorite) }
    }

    fun createPlaylist(name: String, mediaType: String = "VIDEO") {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                playlistDao.insertPlaylist(
                    PlaylistEntity(name = clean, createdAtMs = now, updatedAtMs = now, mediaType = mediaType)
                )
            }.onFailure {
                _statusBanner.value = "Playlist '$clean' already exists."
            }
        }
    }

    fun renamePlaylist(id: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { playlistDao.renamePlaylist(id, clean, System.currentTimeMillis()) }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch { playlistDao.deletePlaylist(id) }
    }

    fun addToPlaylist(playlistId: Long, video: VideoItem) {
        viewModelScope.launch {
            val order = playlistDao.nextSortOrder(playlistId)
            playlistDao.upsertEntry(
                PlaylistEntryEntity(
                    playlistId = playlistId,
                    contentUri = video.contentUri,
                    displayName = video.displayName,
                    sortOrder = order,
                    addedAtMs = System.currentTimeMillis(),
                )
            )
            _statusBanner.value = "Added to playlist."
        }
    }

    fun addAudioToPlaylist(playlistId: Long, track: AudioItem) {
        viewModelScope.launch {
            val order = playlistDao.nextSortOrder(playlistId)
            playlistDao.upsertEntry(
                PlaylistEntryEntity(
                    playlistId = playlistId,
                    contentUri = track.contentUri,
                    displayName = "${track.title} — ${track.artist}",
                    sortOrder = order,
                    addedAtMs = System.currentTimeMillis(),
                )
            )
            _statusBanner.value = "Added track to music playlist."
        }
    }

    fun addVideosToPlaylist(playlistId: Long, videos: List<VideoItem>) {
        if (videos.isEmpty()) return
        viewModelScope.launch {
            var order = playlistDao.nextSortOrder(playlistId)
            val now = System.currentTimeMillis()
            videos.forEach { v ->
                playlistDao.upsertEntry(
                    PlaylistEntryEntity(
                        playlistId = playlistId,
                        contentUri = v.contentUri,
                        displayName = v.displayName,
                        sortOrder = order++,
                        addedAtMs = now,
                    )
                )
            }
            _statusBanner.value = "Added ${videos.size} videos to playlist."
        }
    }

    fun movePlaylistEntry(playlistId: Long, entries: List<PlaylistEntryEntity>, fromIndex: Int, toIndex: Int) {
        if (fromIndex !in entries.indices || toIndex !in entries.indices || fromIndex == toIndex) return
        viewModelScope.launch {
            val mutable = entries.toMutableList()
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            mutable.forEachIndexed { idx, entry ->
                playlistDao.updateSortOrder(playlistId, entry.contentUri, idx)
            }
        }
    }

    fun hideFolder(bucketId: String, folderName: String) {
        appContext.getSharedPreferences(HIDDEN_FOLDER_NAMES, Context.MODE_PRIVATE)
            .edit().putString(bucketId, folderName).apply()
        viewModelScope.launch {
            val current = preferences.preferences.first().excludedFolders
            preferences.setExcludedFolders(current + bucketId)
            refreshLibrary()
            _statusBanner.value = "Removed from list. Restore it in Settings > Hidden folders."
        }
    }

    fun unhideFolder(bucketId: String) {
        viewModelScope.launch {
            val current = preferences.preferences.first().excludedFolders
            preferences.setExcludedFolders(current - bucketId)
            refreshLibrary()
            _statusBanner.value = "Folder restored to scan list."
        }
    }

    fun setShowHiddenNomedia(show: Boolean) {
        viewModelScope.launch {
            preferences.setShowHiddenNomedia(show)
            refreshLibrary()
        }
    }

    fun setCustomBackgroundFromUri(uri: Uri) {
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    val mime = appContext.contentResolver.getType(uri).orEmpty()
                    if (mime.isNotBlank() && !mime.startsWith("image/")) {
                        error("Please choose an image file.")
                    }
                    val dir = File(appContext.filesDir, "theme").apply { mkdirs() }
                    val tmp = File(dir, "custom_bg.jpg.tmp")
                    val out = File(dir, "custom_bg.jpg")
                    val maxBytes = 20L * 1024L * 1024L
                    try {
                        var total = 0L
                        appContext.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(tmp).use { output ->
                                val buf = ByteArray(16 * 1024)
                                while (true) {
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    total += n
                                    if (total > maxBytes) error("Image exceeds 20 MB limit.")
                                    output.write(buf, 0, n)
                                }
                                output.fd.sync()
                            }
                        } ?: error("Cannot read selected image.")
                        if (out.exists()) out.delete()
                        check(tmp.renameTo(out)) { "Failed to save background image." }
                        out.absolutePath
                    } catch (t: Throwable) {
                        tmp.delete()
                        throw t
                    }
                }
            }
            copied.onSuccess { path ->
                val curDim = preferences.preferences.first().customBgDim
                preferences.setCustomBackground(path, curDim)
                _statusBanner.value = "Custom background applied."
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Unable to import background image."
            }
        }
    }

    fun setCustomBgDim(dim: Float) {
        viewModelScope.launch {
            val path = preferences.preferences.first().customBgPath
            preferences.setCustomBackground(path, dim)
        }
    }

    fun clearCustomBackground() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { File(appContext.filesDir, "theme/custom_bg.jpg").delete() }
            }
            preferences.setCustomBackground("", 0.72f)
            _statusBanner.value = "Custom background cleared."
        }
    }

    fun renameVideoFile(video: VideoItem, newName: String) {
        viewModelScope.launch {
            mediaIndex.renameVideo(Uri.parse(video.contentUri), newName)
                .onSuccess {
                    _statusBanner.value = "Renamed to '$newName'."
                    refreshLibrary()
                }
                .onFailure { _statusBanner.value = it.message ?: "Rename failed." }
        }
    }

    fun restoreFallbackTrash(id: String) {
        viewModelScope.launch {
            mediaIndex.restoreFallbackTrashEntry(id)
                .onSuccess {
                    _statusBanner.value = "Restored video to Movies/HD Player."
                    refreshLibrary()
                }
                .onFailure { _statusBanner.value = it.message ?: "Restore failed." }
        }
    }

    fun emptyFallbackTrash() {
        viewModelScope.launch {
            mediaIndex.emptyFallbackTrash()
            _statusBanner.value = "Staged trash cleared."
        }
    }

    fun setResumeMode(mode: String) { viewModelScope.launch { preferences.setResumeMode(mode) } }
    fun setRememberSpeed(enabled: Boolean) { viewModelScope.launch { preferences.setRememberSpeed(enabled) } }
    fun setRememberRatio(enabled: Boolean) { viewModelScope.launch { preferences.setRememberRatio(enabled) } }
    fun setRememberBrightness(enabled: Boolean) { viewModelScope.launch { preferences.setRememberBrightness(enabled) } }
    fun setMinVideoDurationMs(ms: Long) {
        viewModelScope.launch {
            preferences.setMinVideoDurationMs(ms)
            refreshLibrary()
        }
    }
    fun setGestureFlags(
        brightness: Boolean? = null,
        volume: Boolean? = null,
        seek: Boolean? = null,
        doubleTap: Boolean? = null,
        longPress: Boolean? = null,
        pinchZoom: Boolean? = null,
    ) {
        viewModelScope.launch {
            preferences.setGestureFlags(
                brightness = brightness,
                volume = volume,
                seek = seek,
                doubleTap = doubleTap,
                longPress = longPress,
                pinchZoom = pinchZoom,
            )
        }
    }
    fun setPlayerQuickButtons(csv: String) { viewModelScope.launch { preferences.setPlayerQuickButtons(csv) } }
    fun setCustomBgBlur(blurDp: Float) { viewModelScope.launch { preferences.setCustomBgBlurDp(blurDp) } }
    fun recordStreamHistory(url: String) { viewModelScope.launch { preferences.recordStreamHistory(url) } }
    fun clearStreamHistory() { viewModelScope.launch { preferences.clearStreamHistory() } }

    fun removeFromPlaylist(playlistId: Long, uri: String) {
        viewModelScope.launch { playlistDao.removeEntry(playlistId, uri) }
    }

    fun removeHistoryEntry(uri: String) {
        viewModelScope.launch { historyDao.deleteByUri(uri) }
    }

    fun clearHistory() {
        viewModelScope.launch { historyDao.clearAll() }
    }

    fun setTheme(mode: String) { viewModelScope.launch { preferences.setThemeMode(mode) } }
    fun setGraphicsMode(mode: String) { viewModelScope.launch { preferences.setGraphicsMode(mode) } }
    fun setDecoderMode(mode: String) { viewModelScope.launch { preferences.setDecoderMode(mode) } }
    fun setGlassControls(enabled: Boolean) { viewModelScope.launch { preferences.setGlassControls(enabled) } }

    fun refreshAudioLibrary(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) _isAudioRefreshing.value = true
            try {
                extendedMedia.refreshAudioLibrary()
            } finally {
                if (!silent) _isAudioRefreshing.value = false
            }
        }
    }

    fun scanDuplicates() {
        viewModelScope.launch {
            _cleanerScanning.value = true
            try {
                _duplicateGroups.value = extendedMedia.findDuplicateVideos(rawVideos.value)
            } finally {
                _cleanerScanning.value = false
            }
        }
    }

    fun loadStatusFolder(treeUri: Uri) {
        viewModelScope.launch {
            _statusItems.value = extendedMedia.listStatusMedia(treeUri)
        }
    }

    fun saveStatusItem(item: StatusMediaItem) {
        viewModelScope.launch {
            extendedMedia.saveStatusToGallery(item)
                .onSuccess { _statusBanner.value = "Saved '${item.name}' to gallery." }
                .onFailure { _statusBanner.value = it.message ?: "Unable to save status item." }
        }
    }

    fun restoreVaultEntry(entry: VaultEntryEntity) {
        viewModelScope.launch {
            vaultStorage.restoreEntryToGallery(entry)
                .onSuccess {
                    _statusBanner.value = "Restored '${entry.originalDisplayName}' to Movies/HD Player."
                    refreshLibrary()
                }
                .onFailure { _statusBanner.value = it.message ?: "Vault restore failed." }
        }
    }
    fun setAutoplayNext(enabled: Boolean) { viewModelScope.launch { preferences.setAutoplayNext(enabled) } }
    fun setMatchFrameRate(enabled: Boolean) { viewModelScope.launch { preferences.setMatchFrameRate(enabled) } }
    fun setPauseHistory(paused: Boolean) { viewModelScope.launch { preferences.setPauseHistory(paused) } }
    fun setHapticFeedback(enabled: Boolean) { viewModelScope.launch { preferences.setGestureFlags(haptic = enabled) } }
    fun setDoubleTapSeekSec(sec: Int) { viewModelScope.launch { preferences.setGestureFlags(doubleTapSec = sec) } }
    fun setLongPressSpeed(speed: Float) { viewModelScope.launch { preferences.setGestureFlags(longPressSpeed = speed) } }
    fun setDefaultSpeed(speed: Float) { viewModelScope.launch { preferences.setDefaultSpeed(speed) } }
    fun setDefaultRatio(ratio: String) { viewModelScope.launch { preferences.setDefaultRatio(ratio) } }
    fun saveSubtitleDefaults(fontSizeSp: Float, bgAlpha: Float, encoding: String, fgColor: Long = 0xFFFFFFFFL, bottomMarginDp: Int = 28) {
        viewModelScope.launch {
            preferences.setSubtitlePrefs(
                fontSizeSp = fontSizeSp,
                bgAlpha = bgAlpha,
                encoding = encoding,
                fgColor = fgColor,
                bottomMarginDp = bottomMarginDp,
            )
        }
    }
    fun setLayout(mode: String) { viewModelScope.launch { preferences.setLayoutMode(mode) } }
    fun setSort(field: SortField, ascending: Boolean) { viewModelScope.launch { preferences.setSort(field.name, ascending) } }

    fun unlockVault() {
        VaultSessionGate.setUnlocked(true)
        _vaultUnlocked.value = true
    }

    fun lockVault() {
        VaultSessionGate.lock()
        _vaultUnlocked.value = false
    }

    fun importToVault(video: VideoItem, onEncryptedDeleteOriginal: (Uri) -> Unit) {
        viewModelScope.launch {
            _statusBanner.value = "Encrypting '${video.displayName}' into Private Vault…"
            val res = vaultStorage.importVideo(
                sourceUri = Uri.parse(video.contentUri),
                displayName = video.displayName,
                mimeType = video.mimeType,
                bucketHint = video.folderName,
                durationMs = video.durationMs,
                sizeBytes = video.sizeBytes,
                width = video.width,
                height = video.height,
            )
            res.onSuccess {
                _statusBanner.value = "Encrypted & verified. Confirm deleting original if desired."
                onEncryptedDeleteOriginal(Uri.parse(video.contentUri))
            }.onFailure { err ->
                _statusBanner.value = err.message ?: "Vault import failed; original preserved."
            }
        }
    }

    fun deleteVaultEntry(entry: VaultEntryEntity) {
        viewModelScope.launch {
            vaultStorage.deleteEntry(entry)
            _statusBanner.value = "Deleted from Private Vault."
        }
    }

    fun stageFallbackTrash(video: VideoItem, onStaged: () -> Unit = {}) {
        viewModelScope.launch {
            mediaIndex.stageToFallbackTrash(Uri.parse(video.contentUri), video.displayName)
                .onSuccess {
                    _statusBanner.value = "Staged in Trash (original preserved until delete confirmed)."
                    onStaged()
                }
                .onFailure { err -> _statusBanner.value = err.message ?: "Unable to move to Trash." }
        }
    }

    fun deleteFallbackTrash(id: String) {
        viewModelScope.launch { mediaIndex.deleteFallbackTrashEntry(id) }
    }

    fun refreshEqSnapshot() {
        _eqSnapshot.value = equalizerController.snapshot()
    }

    fun setEqEnabled(enabled: Boolean) {
        equalizerController.setEnabled(enabled)
        viewModelScope.launch { preferences.setEqState(enabled = enabled) }
        refreshEqSnapshot()
    }

    fun setEqBand(index: Short, levelMb: Short) {
        equalizerController.setBandLevel(index, levelMb)
        refreshEqSnapshot()
    }

    fun setBassBoost(strength: Int) {
        equalizerController.setBassBoost(strength)
        viewModelScope.launch { preferences.setEqState(bassBoost = strength) }
        refreshEqSnapshot()
    }

    fun setLoudness(gainMb: Int) {
        equalizerController.setLoudnessGain(gainMb)
        viewModelScope.launch { preferences.setEqState(loudnessMb = gainMb) }
        refreshEqSnapshot()
    }

    fun setVirtualizer(strength: Int) {
        equalizerController.setVirtualizer(strength)
        refreshEqSnapshot()
    }

    fun setReverbPreset(preset: Int) {
        equalizerController.setReverbPreset(preset)
        refreshEqSnapshot()
    }

    fun createCustomEqPreset(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val snap = equalizerController.snapshot()
        val json = snap.bands.joinToString(",", "[", "]") { it.levelMb.toString() }
        viewModelScope.launch {
            eqPresetDao.upsert(
                EqPresetEntity(
                    name = clean,
                    bandLevelsJson = json,
                    bassBoost = snap.bassBoostStrength.toInt(),
                    virtualizer = snap.virtualizerStrength.toInt(),
                    isBuiltIn = false,
                )
            )
            _statusBanner.value = "Saved EQ preset '$clean'."
        }
    }

    fun renameCustomEqPreset(id: Long, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch { eqPresetDao.renameCustom(id, clean) }
    }

    fun deleteCustomEqPreset(id: Long) {
        viewModelScope.launch {
            eqPresetDao.deleteCustom(id)
            _statusBanner.value = "Custom EQ preset deleted."
        }
    }

    fun applyEqPreset(preset: EqPresetEntity) {
        val bands = preset.bandLevelsJson
            .removePrefix("[").removeSuffix("]")
            .split(",")
            .mapNotNull { it.trim().toShortOrNull() }
        bands.forEachIndexed { idx, lvl ->
            equalizerController.setBandLevel(idx.toShort(), lvl)
        }
        equalizerController.setBassBoost(preset.bassBoost)
        equalizerController.setVirtualizer(preset.virtualizer)
        viewModelScope.launch {
            preferences.setEqState(presetId = preset.id, bassBoost = preset.bassBoost)
        }
        refreshEqSnapshot()
    }
}
