package com.hdplayer.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.hdPlayerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hdplayer_prefs"
)

data class PlayerPreferences(
    val themeMode: String = "DARK",
    val dynamicColor: Boolean = false,
    val layoutMode: String = "LIST",
    val sortField: String = "DATE",
    val sortAscending: Boolean = false,
    val excludedFolders: Set<String> = emptySet(),
    val safFolders: Set<String> = emptySet(),
    val minVideoDurationMs: Long = 0L,
    val showHiddenNomedia: Boolean = false,
    val pauseHistory: Boolean = false,
    val resumeMode: String = "AUTO",
    val autoplayNext: Boolean = true,
    val defaultSpeed: Float = 1.0f,
    val rememberSpeed: Boolean = true,
    val defaultRatio: String = "FIT",
    val rememberRatio: Boolean = true,
    val rememberBrightness: Boolean = false,
    val savedBrightness: Float = -1f,
    val gestureBrightnessEnabled: Boolean = true,
    val gestureVolumeEnabled: Boolean = true,
    val gestureSeekEnabled: Boolean = true,
    val doubleTapSeekEnabled: Boolean = true,
    val doubleTapSeekSec: Int = 10,
    val longPressSpeedEnabled: Boolean = true,
    val longPressSpeed: Float = 2.0f,
    val pinchZoomEnabled: Boolean = true,
    val hapticFeedback: Boolean = true,
    val subDefaultLang: String = "en",
    val subEncoding: String = "AUTO",
    val subFontSizeSp: Float = 18f,
    val subFgColor: Long = 0xFFFFFFFFL,
    val subBgAlpha: Float = 0.55f,
    val subBottomMarginDp: Int = 28,
    val subRememberStyle: Boolean = true,
    val vaultEnabled: Boolean = false,
    val vaultBiometricEnabled: Boolean = true,
    val eqEnabled: Boolean = false,
    val eqActivePresetId: Long = 1L,
    val eqBassBoost: Int = 0,
    val eqLoudnessGainMb: Int = 0,
    val updateAutoCheckEnabled: Boolean = false,
    val updateIncludePrerelease: Boolean = false,
    val updateLastEtag: String = "",
    val updateLastCheckedMs: Long = 0L,
    val updateSkippedVersionCode: Long = 0L,
    val onboardingCompleted: Boolean = false,
    val accentPreset: String = "BLUE",
    val themePack: String = "NONE",
    val decoderMode: String = "AUTO",
    val customBgPath: String = "",
    val customBgDim: Float = 0.72f,
    val repeatMode: Int = 0,
    val shuffleEnabled: Boolean = false,
    val colorFilterMode: String = "OFF",
    val playerQuickButtons: String = "SPEED,SUBS,RATIO,PIP",
    val visualBoostApplyAll: Boolean = true,
    val customBgBlurDp: Float = 0f,
    val streamHistoryRaw: String = "",
    val matchFrameRate: Boolean = true,
)

@Singleton
class PreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val LAYOUT_MODE = stringPreferencesKey("layout_mode")
        val SORT_FIELD = stringPreferencesKey("sort_field")
        val SORT_ASC = booleanPreferencesKey("sort_direction_asc")
        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val SAF_FOLDERS = stringSetPreferencesKey("saf_folders")
        val MIN_DURATION_MS = longPreferencesKey("min_video_duration_ms")
        val SHOW_HIDDEN = booleanPreferencesKey("show_hidden_nomedia")
        val PAUSE_HISTORY = booleanPreferencesKey("pause_history")
        val RESUME_MODE = stringPreferencesKey("resume_mode")
        val AUTOPLAY_NEXT = booleanPreferencesKey("autoplay_next")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val REMEMBER_SPEED = booleanPreferencesKey("remember_speed")
        val DEFAULT_RATIO = stringPreferencesKey("default_ratio")
        val REMEMBER_RATIO = booleanPreferencesKey("remember_ratio")
        val REMEMBER_BRIGHTNESS = booleanPreferencesKey("remember_brightness")
        val SAVED_BRIGHTNESS = floatPreferencesKey("saved_brightness")
        val GESTURE_BRIGHTNESS = booleanPreferencesKey("gestures_enabled_brightness")
        val GESTURE_VOLUME = booleanPreferencesKey("gestures_enabled_volume")
        val GESTURE_SEEK = booleanPreferencesKey("gestures_enabled_seek")
        val DOUBLE_TAP_SEEK = booleanPreferencesKey("gestures_enabled_double_tap")
        val DOUBLE_TAP_SEC = intPreferencesKey("double_tap_seek_sec")
        val LONG_PRESS_SPEED_ON = booleanPreferencesKey("gestures_enabled_long_press")
        val LONG_PRESS_SPEED = floatPreferencesKey("long_press_speed")
        val PINCH_ZOOM = booleanPreferencesKey("gestures_enabled_pinch_zoom")
        val HAPTIC = booleanPreferencesKey("haptic_feedback")
        val SUB_LANG = stringPreferencesKey("sub_default_lang")
        val SUB_ENCODING = stringPreferencesKey("sub_encoding")
        val SUB_FONT_SP = floatPreferencesKey("sub_font_size_sp")
        val SUB_FG_COLOR = longPreferencesKey("sub_fg_color")
        val SUB_BG_ALPHA = floatPreferencesKey("sub_bg_alpha")
        val SUB_BOTTOM_MARGIN = intPreferencesKey("sub_bottom_margin")
        val SUB_REMEMBER_STYLE = booleanPreferencesKey("sub_remember_style")
        val VAULT_ENABLED = booleanPreferencesKey("vault_enabled")
        val VAULT_BIOMETRIC = booleanPreferencesKey("vault_biometric_enabled")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET_ID = longPreferencesKey("eq_active_preset_id")
        val EQ_BASS = intPreferencesKey("eq_bass_boost")
        val EQ_LOUDNESS = intPreferencesKey("eq_loudness_gain_mb")
        val UPDATE_AUTO_CHECK = booleanPreferencesKey("update_auto_check_enabled")
        val UPDATE_PRERELEASE = booleanPreferencesKey("update_include_prerelease")
        val UPDATE_ETAG = stringPreferencesKey("update_last_etag")
        val UPDATE_LAST_CHECKED = longPreferencesKey("update_last_checked_ms")
        val UPDATE_SKIPPED_VER = longPreferencesKey("update_skipped_version_code")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
        val ACCENT_PRESET = stringPreferencesKey("accent_preset")
        val THEME_PACK = stringPreferencesKey("theme_pack")
        val DECODER_MODE = stringPreferencesKey("decoder_mode")
        val CUSTOM_BG_PATH = stringPreferencesKey("custom_bg_path")
        val CUSTOM_BG_DIM = floatPreferencesKey("custom_bg_dim")
        val REPEAT_MODE = intPreferencesKey("repeat_mode")
        val SHUFFLE_ON = booleanPreferencesKey("shuffle_enabled")
        val COLOR_FILTER_MODE = stringPreferencesKey("color_filter_mode")
        val PLAYER_QUICK_BUTTONS = stringPreferencesKey("player_quick_buttons")
        val VISUAL_BOOST_ALL = booleanPreferencesKey("visual_boost_apply_all")
        val CUSTOM_BG_BLUR_DP = floatPreferencesKey("custom_bg_blur_dp")
        val STREAM_HISTORY_RAW = stringPreferencesKey("stream_history_raw")
        val MATCH_FRAME_RATE = booleanPreferencesKey("match_frame_rate")
    }

    val preferences: Flow<PlayerPreferences> = dataStore.data.map { p ->
        PlayerPreferences(
            themeMode = p[Keys.THEME_MODE] ?: "DARK",
            dynamicColor = p[Keys.DYNAMIC_COLOR] ?: false,
            layoutMode = p[Keys.LAYOUT_MODE] ?: "LIST",
            sortField = p[Keys.SORT_FIELD] ?: "DATE",
            sortAscending = p[Keys.SORT_ASC] ?: false,
            excludedFolders = p[Keys.EXCLUDED_FOLDERS] ?: emptySet(),
            safFolders = p[Keys.SAF_FOLDERS] ?: emptySet(),
            minVideoDurationMs = p[Keys.MIN_DURATION_MS] ?: 0L,
            showHiddenNomedia = p[Keys.SHOW_HIDDEN] ?: false,
            pauseHistory = p[Keys.PAUSE_HISTORY] ?: false,
            resumeMode = p[Keys.RESUME_MODE] ?: "AUTO",
            autoplayNext = p[Keys.AUTOPLAY_NEXT] ?: true,
            defaultSpeed = p[Keys.DEFAULT_SPEED] ?: 1.0f,
            rememberSpeed = p[Keys.REMEMBER_SPEED] ?: true,
            defaultRatio = p[Keys.DEFAULT_RATIO] ?: "FIT",
            rememberRatio = p[Keys.REMEMBER_RATIO] ?: true,
            rememberBrightness = p[Keys.REMEMBER_BRIGHTNESS] ?: false,
            savedBrightness = p[Keys.SAVED_BRIGHTNESS] ?: -1f,
            gestureBrightnessEnabled = p[Keys.GESTURE_BRIGHTNESS] ?: true,
            gestureVolumeEnabled = p[Keys.GESTURE_VOLUME] ?: true,
            gestureSeekEnabled = p[Keys.GESTURE_SEEK] ?: true,
            doubleTapSeekEnabled = p[Keys.DOUBLE_TAP_SEEK] ?: true,
            doubleTapSeekSec = p[Keys.DOUBLE_TAP_SEC] ?: 10,
            longPressSpeedEnabled = p[Keys.LONG_PRESS_SPEED_ON] ?: true,
            longPressSpeed = p[Keys.LONG_PRESS_SPEED] ?: 2.0f,
            pinchZoomEnabled = p[Keys.PINCH_ZOOM] ?: true,
            hapticFeedback = p[Keys.HAPTIC] ?: true,
            subDefaultLang = p[Keys.SUB_LANG] ?: "en",
            subEncoding = p[Keys.SUB_ENCODING] ?: "AUTO",
            subFontSizeSp = p[Keys.SUB_FONT_SP] ?: 18f,
            subFgColor = p[Keys.SUB_FG_COLOR] ?: 0xFFFFFFFFL,
            subBgAlpha = p[Keys.SUB_BG_ALPHA] ?: 0.55f,
            subBottomMarginDp = p[Keys.SUB_BOTTOM_MARGIN] ?: 28,
            subRememberStyle = p[Keys.SUB_REMEMBER_STYLE] ?: true,
            vaultEnabled = p[Keys.VAULT_ENABLED] ?: false,
            vaultBiometricEnabled = p[Keys.VAULT_BIOMETRIC] ?: true,
            eqEnabled = p[Keys.EQ_ENABLED] ?: false,
            eqActivePresetId = p[Keys.EQ_PRESET_ID] ?: 1L,
            eqBassBoost = p[Keys.EQ_BASS] ?: 0,
            eqLoudnessGainMb = p[Keys.EQ_LOUDNESS] ?: 0,
            updateAutoCheckEnabled = p[Keys.UPDATE_AUTO_CHECK] ?: false,
            updateIncludePrerelease = p[Keys.UPDATE_PRERELEASE] ?: false,
            updateLastEtag = p[Keys.UPDATE_ETAG] ?: "",
            updateLastCheckedMs = p[Keys.UPDATE_LAST_CHECKED] ?: 0L,
            updateSkippedVersionCode = p[Keys.UPDATE_SKIPPED_VER] ?: 0L,
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            accentPreset = p[Keys.ACCENT_PRESET] ?: "BLUE",
            themePack = p[Keys.THEME_PACK] ?: "NONE",
            decoderMode = p[Keys.DECODER_MODE] ?: "AUTO",
            customBgPath = p[Keys.CUSTOM_BG_PATH] ?: "",
            customBgDim = p[Keys.CUSTOM_BG_DIM] ?: 0.72f,
            repeatMode = p[Keys.REPEAT_MODE] ?: 0,
            shuffleEnabled = p[Keys.SHUFFLE_ON] ?: false,
            colorFilterMode = p[Keys.COLOR_FILTER_MODE] ?: "OFF",
            playerQuickButtons = p[Keys.PLAYER_QUICK_BUTTONS] ?: "SPEED,SUBS,RATIO,PIP",
            visualBoostApplyAll = p[Keys.VISUAL_BOOST_ALL] ?: true,
            customBgBlurDp = p[Keys.CUSTOM_BG_BLUR_DP] ?: 0f,
            streamHistoryRaw = p[Keys.STREAM_HISTORY_RAW] ?: "",
            matchFrameRate = p[Keys.MATCH_FRAME_RATE] ?: true,
        )
    }

    suspend fun setThemeMode(mode: String) { dataStore.edit { it[Keys.THEME_MODE] = mode } }
    suspend fun setDynamicColor(enabled: Boolean) { dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled } }
    suspend fun setLayoutMode(mode: String) { dataStore.edit { it[Keys.LAYOUT_MODE] = mode } }
    suspend fun setSort(field: String, ascending: Boolean) {
        dataStore.edit {
            it[Keys.SORT_FIELD] = field
            it[Keys.SORT_ASC] = ascending
        }
    }
    suspend fun setExcludedFolders(folders: Set<String>) { dataStore.edit { it[Keys.EXCLUDED_FOLDERS] = folders } }
    suspend fun addSafFolder(uriString: String) {
        dataStore.edit {
            it[Keys.SAF_FOLDERS] = (it[Keys.SAF_FOLDERS] ?: emptySet()) + uriString
        }
    }
    suspend fun removeSafFolder(uriString: String) {
        dataStore.edit {
            it[Keys.SAF_FOLDERS] = (it[Keys.SAF_FOLDERS] ?: emptySet()) - uriString
        }
    }
    suspend fun setMinVideoDurationMs(ms: Long) { dataStore.edit { it[Keys.MIN_DURATION_MS] = ms } }
    suspend fun setShowHiddenNomedia(show: Boolean) { dataStore.edit { it[Keys.SHOW_HIDDEN] = show } }
    suspend fun setPauseHistory(pause: Boolean) { dataStore.edit { it[Keys.PAUSE_HISTORY] = pause } }
    suspend fun setResumeMode(mode: String) { dataStore.edit { it[Keys.RESUME_MODE] = mode } }
    suspend fun setAutoplayNext(enabled: Boolean) { dataStore.edit { it[Keys.AUTOPLAY_NEXT] = enabled } }
    suspend fun setDefaultSpeed(speed: Float) { dataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.25f, 8.0f) } }
    suspend fun setRememberSpeed(enabled: Boolean) { dataStore.edit { it[Keys.REMEMBER_SPEED] = enabled } }
    suspend fun setDefaultRatio(ratio: String) { dataStore.edit { it[Keys.DEFAULT_RATIO] = ratio } }
    suspend fun setRememberRatio(enabled: Boolean) { dataStore.edit { it[Keys.REMEMBER_RATIO] = enabled } }
    suspend fun setRememberBrightness(enabled: Boolean) { dataStore.edit { it[Keys.REMEMBER_BRIGHTNESS] = enabled } }
    suspend fun setSavedBrightness(brightness: Float) { dataStore.edit { it[Keys.SAVED_BRIGHTNESS] = brightness } }
    suspend fun setGestureFlags(
        brightness: Boolean? = null,
        volume: Boolean? = null,
        seek: Boolean? = null,
        doubleTap: Boolean? = null,
        doubleTapSec: Int? = null,
        longPress: Boolean? = null,
        longPressSpeed: Float? = null,
        pinchZoom: Boolean? = null,
        haptic: Boolean? = null,
    ) {
        dataStore.edit { prefs ->
            brightness?.let { prefs[Keys.GESTURE_BRIGHTNESS] = it }
            volume?.let { prefs[Keys.GESTURE_VOLUME] = it }
            seek?.let { prefs[Keys.GESTURE_SEEK] = it }
            doubleTap?.let { prefs[Keys.DOUBLE_TAP_SEEK] = it }
            doubleTapSec?.let { prefs[Keys.DOUBLE_TAP_SEC] = it }
            longPress?.let { prefs[Keys.LONG_PRESS_SPEED_ON] = it }
            longPressSpeed?.let { prefs[Keys.LONG_PRESS_SPEED] = it.coerceIn(1.25f, 4.0f) }
            pinchZoom?.let { prefs[Keys.PINCH_ZOOM] = it }
            haptic?.let { prefs[Keys.HAPTIC] = it }
        }
    }
    suspend fun setSubtitlePrefs(
        lang: String? = null,
        encoding: String? = null,
        fontSizeSp: Float? = null,
        fgColor: Long? = null,
        bgAlpha: Float? = null,
        bottomMarginDp: Int? = null,
        rememberStyle: Boolean? = null,
    ) {
        dataStore.edit { prefs ->
            lang?.let { prefs[Keys.SUB_LANG] = it }
            encoding?.let { prefs[Keys.SUB_ENCODING] = it }
            fontSizeSp?.let { prefs[Keys.SUB_FONT_SP] = it.coerceIn(10f, 42f) }
            fgColor?.let { prefs[Keys.SUB_FG_COLOR] = it }
            bgAlpha?.let { prefs[Keys.SUB_BG_ALPHA] = it.coerceIn(0f, 1f) }
            bottomMarginDp?.let { prefs[Keys.SUB_BOTTOM_MARGIN] = it.coerceIn(8, 120) }
            rememberStyle?.let { prefs[Keys.SUB_REMEMBER_STYLE] = it }
        }
    }
    suspend fun setVaultEnabled(enabled: Boolean) { dataStore.edit { it[Keys.VAULT_ENABLED] = enabled } }
    suspend fun setVaultBiometricEnabled(enabled: Boolean) { dataStore.edit { it[Keys.VAULT_BIOMETRIC] = enabled } }
    suspend fun setEqState(
        enabled: Boolean? = null,
        presetId: Long? = null,
        bassBoost: Int? = null,
        loudnessMb: Int? = null,
    ) {
        dataStore.edit { prefs ->
            enabled?.let { prefs[Keys.EQ_ENABLED] = it }
            presetId?.let { prefs[Keys.EQ_PRESET_ID] = it }
            bassBoost?.let { prefs[Keys.EQ_BASS] = it.coerceIn(0, 1000) }
            loudnessMb?.let { prefs[Keys.EQ_LOUDNESS] = it.coerceIn(0, 1500) }
        }
    }
    suspend fun setUpdateAutoCheckEnabled(enabled: Boolean) { dataStore.edit { it[Keys.UPDATE_AUTO_CHECK] = enabled } }
    suspend fun setUpdateIncludePrerelease(enabled: Boolean) { dataStore.edit { it[Keys.UPDATE_PRERELEASE] = enabled } }
    suspend fun setUpdateMetadataState(etag: String, checkedMs: Long) {
        dataStore.edit {
            it[Keys.UPDATE_ETAG] = etag
            it[Keys.UPDATE_LAST_CHECKED] = checkedMs
        }
    }
    suspend fun setUpdateSkippedVersion(code: Long) { dataStore.edit { it[Keys.UPDATE_SKIPPED_VER] = code } }
    suspend fun setOnboardingCompleted(done: Boolean) { dataStore.edit { it[Keys.ONBOARDING_DONE] = done } }
    suspend fun setAccentPreset(preset: String) { dataStore.edit { it[Keys.ACCENT_PRESET] = preset } }
    suspend fun setThemePack(pack: String) { dataStore.edit { it[Keys.THEME_PACK] = pack } }
    suspend fun setDecoderMode(mode: String) { dataStore.edit { it[Keys.DECODER_MODE] = mode } }
    suspend fun setCustomBackground(path: String, dim: Float) {
        dataStore.edit {
            it[Keys.CUSTOM_BG_PATH] = path
            it[Keys.CUSTOM_BG_DIM] = dim.coerceIn(0.2f, 0.95f)
        }
    }
    suspend fun setRepeatMode(mode: Int) { dataStore.edit { it[Keys.REPEAT_MODE] = mode.coerceIn(0, 2) } }
    suspend fun setShuffleEnabled(enabled: Boolean) { dataStore.edit { it[Keys.SHUFFLE_ON] = enabled } }
    suspend fun setCustomBgBlurDp(blurDp: Float) { dataStore.edit { it[Keys.CUSTOM_BG_BLUR_DP] = blurDp.coerceIn(0f, 28f) } }
    suspend fun setColorFilterMode(mode: String) { dataStore.edit { it[Keys.COLOR_FILTER_MODE] = mode } }
    suspend fun setPlayerQuickButtons(csv: String) { dataStore.edit { it[Keys.PLAYER_QUICK_BUTTONS] = csv } }
    suspend fun setVisualBoostApplyAll(applyAll: Boolean) { dataStore.edit { it[Keys.VISUAL_BOOST_ALL] = applyAll } }
    suspend fun setMatchFrameRate(enabled: Boolean) { dataStore.edit { it[Keys.MATCH_FRAME_RATE] = enabled } }
    suspend fun recordStreamHistory(url: String) {
        val clean = url.trim()
        if (clean.isEmpty()) return
        dataStore.edit { prefs ->
            val current = (prefs[Keys.STREAM_HISTORY_RAW] ?: "").lines().filter { it.isNotBlank() && it != clean }
            prefs[Keys.STREAM_HISTORY_RAW] = (listOf(clean) + current).take(20).joinToString("\n")
        }
    }
    suspend fun clearStreamHistory() { dataStore.edit { it[Keys.STREAM_HISTORY_RAW] = "" } }
}

@Module
@InstallIn(SingletonComponent::class)
object PreferencesModule {
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
        context.hdPlayerDataStore
}
