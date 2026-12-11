package com.agon.app.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.lumaStore by preferencesDataStore(name = "luma_prefs")

enum class SortOrder { Newest, Oldest }

enum class ThemeMode { System, Light, Dark }

enum class GridSize(val minDp: Int) {
    Compact(88),
    Regular(112),
    Comfortable(148),
    ;

    fun next(): GridSize = when (this) {
        Compact -> Regular
        Regular -> Comfortable
        Comfortable -> Compact
    }
}

fun DateZoom.toPref(): Int = when (this) {
    DateZoom.Years -> 0
    DateZoom.Months -> 1
    DateZoom.Days -> 2
}

fun Int.toDateZoom(): DateZoom = when (this) {
    0 -> DateZoom.Years
    1 -> DateZoom.Months
    else -> DateZoom.Days
}

@Serializable
data class UserAlbum(
    val id: String,
    val name: String,
    val keys: List<String> = emptyList(),
)

class LumaPreferences(private val context: Context) {

    val favorites: Flow<Set<String>> = context.lumaStore.data.map { prefs ->
        prefs[FAVORITES] ?: emptySet()
    }

    val sortOrder: Flow<SortOrder> = context.lumaStore.data.map { prefs ->
        if (prefs[SORT] == 1) SortOrder.Oldest else SortOrder.Newest
    }

    val gridSize: Flow<GridSize> = context.lumaStore.data.map { prefs ->
        when (prefs[GRID]) {
            0 -> GridSize.Compact
            2 -> GridSize.Comfortable
            else -> GridSize.Regular
        }
    }

    val dateZoom: Flow<DateZoom> = context.lumaStore.data.map { prefs ->
        (prefs[ZOOM] ?: 2).toDateZoom()
    }

    val pinchDateZoom: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[PINCH] ?: true
    }

    val keepAspectRatio: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[ASPECT] ?: true
    }

    val hidden: Flow<Set<String>> = context.lumaStore.data.map { prefs ->
        prefs[HIDDEN] ?: emptySet()
    }

    val watchedReels: Flow<Set<String>> = context.lumaStore.data.map { prefs ->
        prefs[WATCHED_REELS] ?: emptySet()
    }

    val recentViews: Flow<List<String>> = context.lumaStore.data.map { prefs ->
        val raw = prefs[RECENT].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split('\n').filter { it.isNotBlank() }
    }

    val hiddenPin: Flow<String> = context.lumaStore.data.map { prefs ->
        prefs[HIDDEN_PIN].orEmpty()
    }

    val captions: Flow<Map<String, String>> = context.lumaStore.data.map { prefs ->
        val raw = prefs[CAPTIONS].orEmpty()
        if (raw.isBlank()) emptyMap() else runCatching {
            Json.decodeFromString<Map<String, String>>(raw)
        }.getOrDefault(emptyMap())
    }

    val pinnedAlbums: Flow<Set<String>> = context.lumaStore.data.map { prefs ->
        prefs[PINNED] ?: emptySet()
    }

    val showDates: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[SHOW_DATES] ?: false
    }

    val autoLockHidden: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[AUTO_LOCK] ?: true
    }

    val autoplayVideos: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[AUTOPLAY] ?: true
    }

    val confirmDelete: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[CONFIRM_DELETE] ?: true
    }

    val showViewerName: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[VIEWER_NAME] ?: false
    }

    val muteByDefault: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[MUTE_DEFAULT] ?: false
    }

    val loopVideos: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[LOOP_VIDEOS] ?: false
    }

    val videoPositions: Flow<Map<String, Long>> = context.lumaStore.data.map { prefs ->
        val raw = prefs[VIDEO_POS].orEmpty()
        if (raw.isBlank()) emptyMap() else runCatching {
            Json.decodeFromString<Map<String, Long>>(raw)
        }.getOrDefault(emptyMap())
    }

    val themeMode: Flow<ThemeMode> = context.lumaStore.data.map { prefs ->
        when (prefs[THEME]) {
            1 -> ThemeMode.Light
            2 -> ThemeMode.Dark
            else -> ThemeMode.System
        }
    }

    val hapticsEnabled: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[HAPTICS] ?: true
    }

    val userAlbums: Flow<List<UserAlbum>> = context.lumaStore.data.map { prefs ->
        val raw = prefs[ALBUMS].orEmpty()
        if (raw.isBlank()) emptyList() else runCatching {
            Json.decodeFromString<List<UserAlbum>>(raw)
        }.getOrDefault(emptyList())
    }

    val colorPreset: Flow<String> = context.lumaStore.data.map { prefs ->
        prefs[COLOR_PRESET] ?: "default_blue"
    }

    val amoledBlack: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[AMOLED_BLACK] ?: true
    }

    val standardMotion: Flow<Boolean> = context.lumaStore.data.map { prefs ->
        prefs[STANDARD_MOTION] ?: false
    }

    suspend fun toggleFavorite(key: String) {
        context.lumaStore.edit { prefs ->
            val current = prefs[FAVORITES] ?: emptySet()
            prefs[FAVORITES] = if (key in current) current - key else current + key
        }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.lumaStore.edit { prefs ->
            prefs[SORT] = if (order == SortOrder.Oldest) 1 else 0
        }
    }

    suspend fun setGridSize(size: GridSize) {
        context.lumaStore.edit { prefs ->
            prefs[GRID] = when (size) {
                GridSize.Compact -> 0
                GridSize.Regular -> 1
                GridSize.Comfortable -> 2
            }
        }
    }

    suspend fun setDateZoom(zoom: DateZoom) {
        context.lumaStore.edit { prefs ->
            prefs[ZOOM] = zoom.toPref()
        }
    }

    suspend fun setPinchDateZoom(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[PINCH] = enabled }
    }

    suspend fun setKeepAspectRatio(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[ASPECT] = enabled }
    }

    suspend fun toggleHidden(key: String) {
        context.lumaStore.edit { prefs ->
            val current = prefs[HIDDEN] ?: emptySet()
            prefs[HIDDEN] = if (key in current) current - key else current + key
        }
    }

    suspend fun recordViewed(key: String) {
        context.lumaStore.edit { prefs ->
            val current = prefs[RECENT].orEmpty().split('\n').filter { it.isNotBlank() }
            prefs[RECENT] = (listOf(key) + current.filter { it != key }).take(80).joinToString("\n")
        }
    }

    suspend fun setHiddenPin(pin: String) {
        context.lumaStore.edit { prefs -> prefs[HIDDEN_PIN] = pin }
    }

    suspend fun setCaption(key: String, caption: String) {
        context.lumaStore.edit { prefs ->
            val current = prefs[CAPTIONS].orEmpty().let { raw ->
                if (raw.isBlank()) mutableMapOf() else runCatching {
                    Json.decodeFromString<Map<String, String>>(raw).toMutableMap()
                }.getOrDefault(mutableMapOf())
            }
            if (caption.isBlank()) current.remove(key) else current[key] = caption
            prefs[CAPTIONS] = Json.encodeToString(current)
        }
    }

    suspend fun setShowDates(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[SHOW_DATES] = enabled }
    }

    suspend fun setAutoLockHidden(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[AUTO_LOCK] = enabled }
    }

    suspend fun setAutoplayVideos(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[AUTOPLAY] = enabled }
    }

    suspend fun setConfirmDelete(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[CONFIRM_DELETE] = enabled }
    }

    suspend fun setShowViewerName(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[VIEWER_NAME] = enabled }
    }

    suspend fun setMuteByDefault(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[MUTE_DEFAULT] = enabled }
    }

    suspend fun setLoopVideos(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[LOOP_VIDEOS] = enabled }
    }

    suspend fun addFavorites(keys: Set<String>) {
        context.lumaStore.edit { prefs ->
            prefs[FAVORITES] = (prefs[FAVORITES] ?: emptySet()) + keys
        }
    }

    suspend fun setVideoPosition(key: String, positionMs: Long) {
        context.lumaStore.edit { prefs ->
            val current = prefs[VIDEO_POS].orEmpty().let { raw ->
                if (raw.isBlank()) mutableMapOf() else runCatching {
                    Json.decodeFromString<Map<String, Long>>(raw).toMutableMap()
                }.getOrDefault(mutableMapOf())
            }
            if (positionMs <= 0L) current.remove(key) else current[key] = positionMs
            prefs[VIDEO_POS] = Json.encodeToString(current)
        }
    }

    suspend fun clearWatchedReels() {
        context.lumaStore.edit { prefs -> prefs[WATCHED_REELS] = emptySet() }
    }

    suspend fun clearHidden() {
        context.lumaStore.edit { prefs -> prefs[HIDDEN] = emptySet() }
    }

    suspend fun clearRecentViews() {
        context.lumaStore.edit { prefs -> prefs[RECENT] = "" }
    }

    suspend fun togglePinnedAlbum(id: String) {
        context.lumaStore.edit { prefs ->
            val current = prefs[PINNED] ?: emptySet()
            prefs[PINNED] = if (id in current) current - id else current + id
        }
    }

    suspend fun markReelWatched(key: String) {
        context.lumaStore.edit { prefs ->
            prefs[WATCHED_REELS] = (prefs[WATCHED_REELS] ?: emptySet()) + key
        }
    }

    suspend fun hideKeys(keys: Set<String>) {
        context.lumaStore.edit { prefs ->
            prefs[HIDDEN] = (prefs[HIDDEN] ?: emptySet()) + keys
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.lumaStore.edit { prefs ->
            prefs[THEME] = when (mode) {
                ThemeMode.System -> 0
                ThemeMode.Light -> 1
                ThemeMode.Dark -> 2
            }
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[HAPTICS] = enabled }
    }

    suspend fun setUserAlbums(albums: List<UserAlbum>) {
        context.lumaStore.edit { prefs ->
            prefs[ALBUMS] = Json.encodeToString(albums)
        }
    }

    suspend fun setColorPreset(presetId: String) {
        context.lumaStore.edit { prefs -> prefs[COLOR_PRESET] = presetId }
    }

    suspend fun setAmoledBlack(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[AMOLED_BLACK] = enabled }
    }

    suspend fun setStandardMotion(enabled: Boolean) {
        context.lumaStore.edit { prefs -> prefs[STANDARD_MOTION] = enabled }
    }

    private companion object {
        val FAVORITES = stringSetPreferencesKey("favorites")
        val SORT = intPreferencesKey("sort")
        val GRID = intPreferencesKey("grid")
        val ZOOM = intPreferencesKey("date_zoom")
        val PINCH = booleanPreferencesKey("pinch_date_zoom")
        val ASPECT = booleanPreferencesKey("keep_aspect")
        val ALBUMS = stringPreferencesKey("user_albums")
        val HIDDEN = stringSetPreferencesKey("hidden")
        val THEME = intPreferencesKey("theme")
        val HAPTICS = booleanPreferencesKey("haptics")
        val WATCHED_REELS = stringSetPreferencesKey("watched_reels")
        val RECENT = stringPreferencesKey("recent_views")
        val HIDDEN_PIN = stringPreferencesKey("hidden_pin")
        val CAPTIONS = stringPreferencesKey("captions")
        val PINNED = stringSetPreferencesKey("pinned_albums")
        val SHOW_DATES = booleanPreferencesKey("show_dates")
        val AUTO_LOCK = booleanPreferencesKey("auto_lock_hidden")
        val AUTOPLAY = booleanPreferencesKey("autoplay_videos")
        val CONFIRM_DELETE = booleanPreferencesKey("confirm_delete")
        val VIEWER_NAME = booleanPreferencesKey("viewer_name")
        val MUTE_DEFAULT = booleanPreferencesKey("mute_default")
        val LOOP_VIDEOS = booleanPreferencesKey("loop_videos")
        val VIDEO_POS = stringPreferencesKey("video_positions")
        val COLOR_PRESET = stringPreferencesKey("color_preset")
        val AMOLED_BLACK = booleanPreferencesKey("amoled_black")
        val STANDARD_MOTION = booleanPreferencesKey("standard_motion")
    }
}

fun Long.formatBytes(): String {
    if (this < 1024) return "$this B"
    val kb = this / 1024.0
    if (kb < 1024) return "%.1f KB".format(kb)
    val mb = kb / 1024.0
    if (mb < 1024) return "%.1f MB".format(mb)
    return "%.2f GB".format(mb / 1024.0)
}
