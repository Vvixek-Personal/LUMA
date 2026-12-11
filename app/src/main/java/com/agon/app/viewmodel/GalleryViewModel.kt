package com.agon.app.viewmodel

import android.app.Application
import android.app.PendingIntent
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import com.agon.app.data.Album
import com.agon.app.data.DateZoom
import com.agon.app.data.GridSize
import com.agon.app.data.LumaPreferences
import com.agon.app.data.MediaFilter
import com.agon.app.data.MediaLibrary
import com.agon.app.data.MediaRepository
import com.agon.app.data.Photo
import com.agon.app.data.SortOrder
import com.agon.app.data.ThemeMode
import com.agon.app.data.UserAlbum
import java.util.Calendar
import com.agon.app.data.filtered
import com.agon.app.data.toDateHeader
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface GalleryUiState {
    data object Idle : GalleryUiState
    data object Loading : GalleryUiState
    data object Empty : GalleryUiState
    data class Ready(val photoCount: Int, val albumCount: Int) : GalleryUiState
    data class Error(val message: String) : GalleryUiState
}

data class ViewerSession(
    val mediaKey: String,
    val albumId: String = "",
    val filter: MediaFilter = MediaFilter.All,
    val favoritesOnly: Boolean = false,
)

data class ReelsSession(
    val keys: List<String>,
)

class GalleryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MediaRepository(application)
    private val prefs = LumaPreferences(application)

    private val _photos = MutableStateFlow<List<Photo>>(emptyList())
    val photos: StateFlow<List<Photo>> = _photos.asStateFlow()

    private val _albums = MutableStateFlow<List<Album>>(emptyList())
    val albums: StateFlow<List<Album>> = _albums.asStateFlow()

    private val _mergedAlbums = MutableStateFlow<List<Album>>(emptyList())
    val mergedAlbumsFlow: StateFlow<List<Album>> = _mergedAlbums.asStateFlow()

    private val _uiState = MutableStateFlow<GalleryUiState>(GalleryUiState.Idle)
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _filter = MutableStateFlow(MediaFilter.All)
    val filter: StateFlow<MediaFilter> = _filter.asStateFlow()

    private val _viewer = MutableStateFlow<ViewerSession?>(null)
    val viewer: StateFlow<ViewerSession?> = _viewer.asStateFlow()

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites.asStateFlow()

    private val _sortOrder = MutableStateFlow(SortOrder.Newest)
    val sortOrder: StateFlow<SortOrder> = _sortOrder.asStateFlow()

    private val _gridSize = MutableStateFlow(GridSize.Regular)
    val gridSize: StateFlow<GridSize> = _gridSize.asStateFlow()

    private val _dateZoom = MutableStateFlow(DateZoom.Days)
    val dateZoom: StateFlow<DateZoom> = _dateZoom.asStateFlow()

    private val _pinchDateZoom = MutableStateFlow(true)
    val pinchDateZoom: StateFlow<Boolean> = _pinchDateZoom.asStateFlow()

    private val _keepAspectRatio = MutableStateFlow(true)
    val keepAspectRatio: StateFlow<Boolean> = _keepAspectRatio.asStateFlow()

    private val _userAlbums = MutableStateFlow<List<UserAlbum>>(emptyList())
    val userAlbums: StateFlow<List<UserAlbum>> = _userAlbums.asStateFlow()

    private val _hidden = MutableStateFlow<Set<String>>(emptySet())
    val hidden: StateFlow<Set<String>> = _hidden.asStateFlow()

    private val _themeMode = MutableStateFlow(ThemeMode.System)
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _hapticsEnabled = MutableStateFlow(true)
    val hapticsEnabled: StateFlow<Boolean> = _hapticsEnabled.asStateFlow()

    private val _watchedReels = MutableStateFlow<Set<String>>(emptySet())
    val watchedReels: StateFlow<Set<String>> = _watchedReels.asStateFlow()

    private val _reelsSession = MutableStateFlow<ReelsSession?>(null)
    val reelsSession: StateFlow<ReelsSession?> = _reelsSession.asStateFlow()

    private val _recentViews = MutableStateFlow<List<String>>(emptyList())
    val recentViews: StateFlow<List<String>> = _recentViews.asStateFlow()

    private val _hiddenPin = MutableStateFlow("")
    val hiddenPin: StateFlow<String> = _hiddenPin.asStateFlow()

    private val _hiddenUnlocked = MutableStateFlow(false)
    val hiddenUnlocked: StateFlow<Boolean> = _hiddenUnlocked.asStateFlow()

    private val _captions = MutableStateFlow<Map<String, String>>(emptyMap())
    val captions: StateFlow<Map<String, String>> = _captions.asStateFlow()

    private val _pinnedAlbums = MutableStateFlow<Set<String>>(emptySet())
    val pinnedAlbums: StateFlow<Set<String>> = _pinnedAlbums.asStateFlow()

    private val _showDates = MutableStateFlow(false)
    val showDates: StateFlow<Boolean> = _showDates.asStateFlow()

    private val _autoLockHidden = MutableStateFlow(true)
    val autoLockHidden: StateFlow<Boolean> = _autoLockHidden.asStateFlow()

    private val _autoplayVideos = MutableStateFlow(true)
    val autoplayVideos: StateFlow<Boolean> = _autoplayVideos.asStateFlow()

    private val _confirmDelete = MutableStateFlow(true)
    val confirmDelete: StateFlow<Boolean> = _confirmDelete.asStateFlow()

    private val _showViewerName = MutableStateFlow(false)
    val showViewerName: StateFlow<Boolean> = _showViewerName.asStateFlow()

    private val _muteByDefault = MutableStateFlow(false)
    val muteByDefault: StateFlow<Boolean> = _muteByDefault.asStateFlow()

    private val _loopVideos = MutableStateFlow(false)
    val loopVideos: StateFlow<Boolean> = _loopVideos.asStateFlow()

    private val _editorPhoto = MutableStateFlow<Photo?>(null)
    val editorPhoto: StateFlow<Photo?> = _editorPhoto.asStateFlow()

    private val _videoPositions = MutableStateFlow<Map<String, Long>>(emptyMap())
    val videoPositions: StateFlow<Map<String, Long>> = _videoPositions.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectionMode = MutableStateFlow(false)
    val selectionMode: StateFlow<Boolean> = _selectionMode.asStateFlow()

    private val _selectedKeys = MutableStateFlow<Set<String>>(emptySet())
    val selectedKeys: StateFlow<Set<String>> = _selectedKeys.asStateFlow()

    private val _colorPreset = MutableStateFlow("default_blue")
    val colorPreset: StateFlow<String> = _colorPreset.asStateFlow()

    private val _amoledBlack = MutableStateFlow(true)
    val amoledBlack: StateFlow<Boolean> = _amoledBlack.asStateFlow()

    private val _standardMotion = MutableStateFlow(false)
    val standardMotion: StateFlow<Boolean> = _standardMotion.asStateFlow()

    private var observeJob: Job? = null

    init {
        viewModelScope.launch { prefs.favorites.collect { _favorites.value = it } }
        viewModelScope.launch { prefs.sortOrder.collect { _sortOrder.value = it } }
        viewModelScope.launch { prefs.gridSize.collect { _gridSize.value = it } }
        viewModelScope.launch { prefs.dateZoom.collect { _dateZoom.value = it } }
        viewModelScope.launch { prefs.pinchDateZoom.collect { _pinchDateZoom.value = it } }
        viewModelScope.launch { prefs.keepAspectRatio.collect { _keepAspectRatio.value = it } }
        viewModelScope.launch {
            prefs.userAlbums.collect {
                _userAlbums.value = it
                rebuildMerged()
            }
        }
        viewModelScope.launch {
            prefs.hidden.collect {
                _hidden.value = it
                rebuildMerged()
            }
        }
        viewModelScope.launch { prefs.themeMode.collect { _themeMode.value = it } }
        viewModelScope.launch { prefs.hapticsEnabled.collect { _hapticsEnabled.value = it } }
        viewModelScope.launch { prefs.watchedReels.collect { _watchedReels.value = it } }
        viewModelScope.launch {
            prefs.recentViews.collect { _recentViews.value = it }
        }
        viewModelScope.launch { prefs.hiddenPin.collect { _hiddenPin.value = it } }
        viewModelScope.launch { prefs.captions.collect { _captions.value = it } }
        viewModelScope.launch {
            prefs.pinnedAlbums.collect {
                _pinnedAlbums.value = it
                rebuildMerged()
            }
        }
        viewModelScope.launch { prefs.showDates.collect { _showDates.value = it } }
        viewModelScope.launch { prefs.autoLockHidden.collect { _autoLockHidden.value = it } }
        viewModelScope.launch { prefs.autoplayVideos.collect { _autoplayVideos.value = it } }
        viewModelScope.launch { prefs.confirmDelete.collect { _confirmDelete.value = it } }
        viewModelScope.launch { prefs.showViewerName.collect { _showViewerName.value = it } }
        viewModelScope.launch { prefs.muteByDefault.collect { _muteByDefault.value = it } }
        viewModelScope.launch { prefs.loopVideos.collect { _loopVideos.value = it } }
        viewModelScope.launch { prefs.videoPositions.collect { _videoPositions.value = it } }
        viewModelScope.launch { prefs.colorPreset.collect { _colorPreset.value = it } }
        viewModelScope.launch { prefs.amoledBlack.collect { _amoledBlack.value = it } }
        viewModelScope.launch { prefs.standardMotion.collect { _standardMotion.value = it } }
    }

    fun setFilter(filter: MediaFilter) {
        _filter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun cycleSortOrder() {
        viewModelScope.launch {
            val next = if (_sortOrder.value == SortOrder.Newest) SortOrder.Oldest else SortOrder.Newest
            prefs.setSortOrder(next)
        }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { prefs.setSortOrder(order) }
    }

    fun cycleGridSize() {
        viewModelScope.launch { prefs.setGridSize(_gridSize.value.next()) }
    }

    fun setGridSize(size: GridSize) {
        viewModelScope.launch { prefs.setGridSize(size) }
    }

    fun setAutoplayVideos(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoplayVideos(enabled) }
    }

    fun setConfirmDelete(enabled: Boolean) {
        viewModelScope.launch { prefs.setConfirmDelete(enabled) }
    }

    fun setShowViewerName(enabled: Boolean) {
        viewModelScope.launch { prefs.setShowViewerName(enabled) }
    }

    fun setMuteByDefault(enabled: Boolean) {
        viewModelScope.launch { prefs.setMuteByDefault(enabled) }
    }

    fun setLoopVideos(enabled: Boolean) {
        viewModelScope.launch { prefs.setLoopVideos(enabled) }
    }

    fun openEditor(photo: Photo) {
        if (!photo.isVideo) _editorPhoto.value = photo
    }

    fun closeEditor() {
        _editorPhoto.value = null
    }

    fun setDateZoom(zoom: DateZoom) {
        if (zoom == _dateZoom.value) return
        viewModelScope.launch { prefs.setDateZoom(zoom) }
    }

    fun zoomInDates() {
        setDateZoom(_dateZoom.value.zoomIn())
    }

    fun zoomOutDates() {
        setDateZoom(_dateZoom.value.zoomOut())
    }

    fun setPinchDateZoom(enabled: Boolean) {
        viewModelScope.launch { prefs.setPinchDateZoom(enabled) }
    }

    fun setKeepAspectRatio(enabled: Boolean) {
        viewModelScope.launch { prefs.setKeepAspectRatio(enabled) }
    }

    fun createAlbumFromSelection(name: String) {
        val keys = _selectedKeys.value.toList()
        if (name.isBlank() || keys.isEmpty()) return
        val album = UserAlbum(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            keys = keys,
        )
        viewModelScope.launch {
            prefs.setUserAlbums(_userAlbums.value + album)
        }
        clearSelection()
    }

    fun deleteUserAlbum(id: String) {
        viewModelScope.launch {
            prefs.setUserAlbums(_userAlbums.value.filterNot { it.id == id })
        }
    }

    fun renameUserAlbum(id: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            prefs.setUserAlbums(
                _userAlbums.value.map { if (it.id == id) it.copy(name = trimmed) else it },
            )
        }
    }

    fun addSelectionToAlbum(albumId: String) {
        val keys = _selectedKeys.value
        if (keys.isEmpty()) return
        val id = albumId.removePrefix("u:")
        viewModelScope.launch {
            prefs.setUserAlbums(
                _userAlbums.value.map { album ->
                    if (album.id == id) album.copy(keys = (album.keys + keys).distinct()) else album
                },
            )
        }
        clearSelection()
    }

    fun selectAll(keys: Collection<String>) {
        _selectionMode.value = true
        _selectedKeys.value = keys.toSet()
    }

    fun hideSelection() {
        viewModelScope.launch { prefs.hideKeys(_selectedKeys.value) }
        clearSelection()
    }

    fun toggleHidden(key: String) {
        viewModelScope.launch { prefs.toggleHidden(key) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }

    fun setColorPreset(presetId: String) {
        viewModelScope.launch { prefs.setColorPreset(presetId) }
    }

    fun setAmoledBlack(enabled: Boolean) {
        viewModelScope.launch { prefs.setAmoledBlack(enabled) }
    }

    fun setStandardMotion(enabled: Boolean) {
        viewModelScope.launch { prefs.setStandardMotion(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefs.setHapticsEnabled(enabled) }
    }

    fun toggleFavorite(key: String) {
        viewModelScope.launch { prefs.toggleFavorite(key) }
    }

    fun openViewer(mediaKey: String, albumId: String = "", favoritesOnly: Boolean = false) {
        if (_selectionMode.value) {
            toggleSelected(mediaKey)
            return
        }
        _viewer.value = ViewerSession(
            mediaKey = mediaKey,
            albumId = albumId,
            filter = if (albumId.isBlank() && !favoritesOnly) _filter.value else MediaFilter.All,
            favoritesOnly = favoritesOnly,
        )
    }

    fun closeViewer() {
        _viewer.value = null
    }

    fun reels(): List<Photo> {
        return _photos.value.filter { it.key !in _hidden.value && it.isReel() }
            .sortedByDescending { it.dateTaken }
    }

    fun unwatchedReels(): List<Photo> {
        val watched = _watchedReels.value
        return reels().filter { it.key !in watched }
    }

    fun openUnwatchedReels(): Boolean {
        val remaining = unwatchedReels()
        if (remaining.isEmpty()) return false
        _reelsSession.value = ReelsSession(keys = remaining.map { it.key })
        return true
    }

    fun openReelsAt(mediaKey: String) {
        val all = reels()
        if (all.isEmpty()) return
        val ordered = all.filter { it.key == mediaKey } + all.filter { it.key != mediaKey }
        _reelsSession.value = ReelsSession(keys = ordered.map { it.key })
    }

    fun closeReels() {
        _reelsSession.value = null
    }

    fun markReelWatched(key: String) {
        viewModelScope.launch { prefs.markReelWatched(key) }
    }

    fun setHiddenPin(pin: String) {
        viewModelScope.launch { prefs.setHiddenPin(pin) }
        if (pin.isBlank()) _hiddenUnlocked.value = true
    }

    fun unlockHidden(pin: String): Boolean {
        val ok = _hiddenPin.value.isBlank() || _hiddenPin.value == pin
        _hiddenUnlocked.value = ok
        return ok
    }

    fun lockHidden() {
        if (_hiddenPin.value.isNotBlank()) _hiddenUnlocked.value = false
    }

    fun openShuffle() {
        val pool = visiblePhotos(applyTypeFilter = false)
        if (pool.isEmpty()) return
        openViewer(pool.random().key)
    }

    fun invertSelection(allKeys: Collection<String>) {
        _selectionMode.value = true
        _selectedKeys.value = allKeys.toSet() - _selectedKeys.value
        if (_selectedKeys.value.isEmpty()) _selectionMode.value = false
    }

    fun setCaption(key: String, caption: String) {
        viewModelScope.launch { prefs.setCaption(key, caption) }
    }

    fun togglePinnedAlbum(id: String) {
        viewModelScope.launch { prefs.togglePinnedAlbum(id) }
    }

    fun setShowDates(enabled: Boolean) {
        viewModelScope.launch { prefs.setShowDates(enabled) }
    }

    fun setAutoLockHidden(enabled: Boolean) {
        viewModelScope.launch { prefs.setAutoLockHidden(enabled) }
    }

    fun favoriteSelection() {
        val keys = _selectedKeys.value
        if (keys.isEmpty()) return
        viewModelScope.launch { prefs.addFavorites(keys) }
        clearSelection()
    }

    fun removeSelectionFromAlbum(albumId: String) {
        val id = albumId.removePrefix("u:")
        val keys = _selectedKeys.value
        if (keys.isEmpty()) return
        viewModelScope.launch {
            prefs.setUserAlbums(
                _userAlbums.value.map { album ->
                    if (album.id == id) album.copy(keys = album.keys.filterNot { it in keys }) else album
                },
            )
        }
        clearSelection()
    }

    fun saveVideoPosition(key: String, positionMs: Long) {
        viewModelScope.launch { prefs.setVideoPosition(key, positionMs) }
    }

    fun clearWatchedReels() {
        viewModelScope.launch { prefs.clearWatchedReels() }
    }

    fun unhideAll() {
        viewModelScope.launch { prefs.clearHidden() }
    }

    fun clearRecentlyViewed() {
        viewModelScope.launch { prefs.clearRecentViews() }
    }

    fun duplicateKeys(): Set<String> {
        return _photos.value
            .groupBy { photo ->
                if (photo.isVideo) "v:${photo.sizeBytes}:${photo.durationMs}" else "i:${photo.sizeBytes}:${photo.name.lowercase()}"
            }
            .filter { it.value.size > 1 }
            .values
            .flatten()
            .map { it.key }
            .toSet()
    }

    fun libraryStats(): Triple<Int, Int, Long> {
        val items = _photos.value
        val videos = items.count { it.isVideo }
        val photos = items.size - videos
        val bytes = items.sumOf { it.sizeBytes }
        return Triple(photos, videos, bytes)
    }

    fun enterSelection(key: String) {
        _selectionMode.value = true
        _selectedKeys.value = setOf(key)
    }

    fun toggleSelected(key: String) {
        if (!_selectionMode.value) {
            enterSelection(key)
            return
        }
        val next = _selectedKeys.value.toMutableSet()
        if (!next.add(key)) next.remove(key)
        _selectedKeys.value = next
        if (next.isEmpty()) _selectionMode.value = false
    }

    fun clearSelection() {
        _selectionMode.value = false
        _selectedKeys.value = emptySet()
    }

    fun selectedPhotos(): List<Photo> {
        val keys = _selectedKeys.value
        return _photos.value.filter { it.key in keys }
    }

    fun createDeleteRequest(keys: Set<String> = _selectedKeys.value): PendingIntent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        val uris = _photos.value.filter { it.key in keys }.map { it.uri }
        if (uris.isEmpty()) return null
        return MediaStore.createDeleteRequest(getApplication<Application>().contentResolver, uris)
    }

    fun deleteLegacy(keys: Set<String> = _selectedKeys.value) {
        viewModelScope.launch(Dispatchers.IO) {
            val resolver = getApplication<Application>().contentResolver
            _photos.value.filter { it.key in keys }.forEach { photo ->
                try {
                    resolver.delete(photo.uri, null, null)
                } catch (_: SecurityException) {
                    // System confirmation isn't available on this API; skip rather than force-delete.
                }
            }
        }
    }

    fun visiblePhotos(
        albumId: String = "",
        favoritesOnly: Boolean = false,
        applyTypeFilter: Boolean = true,
    ): List<Photo> {
        var list = _photos.value
        if (albumId.isNotBlank()) {
            list = when {
                albumId.startsWith("u:") -> {
                    val userId = albumId.removePrefix("u:")
                    val keys = _userAlbums.value.firstOrNull { it.id == userId }?.keys?.toSet().orEmpty()
                    list.filter { it.key in keys }
                }
                albumId == "s:hidden" -> list.filter { it.key in _hidden.value }
                albumId == "s:today" -> list.filter { isOnThisDay(it.dateTaken) }
                albumId == "s:recent" -> {
                    val weekAgo = System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
                    list.filter { it.dateTaken >= weekAgo }
                }
                albumId == "s:screenshots" -> list.filter { isScreenshot(it) }
                albumId == "s:reels" -> list.filter { it.isReel() }
                albumId == "s:viewed" -> {
                    val order = _recentViews.value
                    order.mapNotNull { key -> list.firstOrNull { it.key == key } }
                }
                albumId == "s:month" -> {
                    val cal = Calendar.getInstance()
                    val month = cal.get(Calendar.MONTH)
                    val year = cal.get(Calendar.YEAR)
                    list.filter { ts ->
                        if (ts.dateTaken <= 0L) false else {
                            val c = Calendar.getInstance().apply { timeInMillis = ts.dateTaken }
                            c.get(Calendar.MONTH) == month && c.get(Calendar.YEAR) == year
                        }
                    }
                }
                albumId == "s:large" -> list.filter { it.sizeBytes >= 8L * 1024 * 1024 }
                albumId == "s:videos" -> list.filter { it.isVideo }
                albumId == "s:recordings" -> list.filter { isScreenRecording(it) }
                albumId == "s:downloads" -> list.filter { isDownload(it) }
                albumId == "s:duplicates" -> {
                    val keys = duplicateKeys()
                    list.filter { it.key in keys }
                }
                else -> list.filter { it.bucketId == albumId }
            }
        }
        if (albumId != "s:hidden") {
            list = list.filter { it.key !in _hidden.value }
        }
        if (favoritesOnly) list = list.filter { it.key in _favorites.value }
        if (applyTypeFilter && albumId.isBlank() && !favoritesOnly) {
            list = list.filtered(_filter.value)
        }
        val query = _searchQuery.value.trim()
        if (query.isNotEmpty()) {
            list = list.filter { photo ->
                photo.name.contains(query, ignoreCase = true) ||
                    photo.dateTaken.toDateHeader().contains(query, ignoreCase = true)
            }
        }
        if (albumId != "s:viewed") {
            list = if (_sortOrder.value == SortOrder.Oldest) {
                list.sortedBy { it.dateTaken }
            } else {
                list.sortedByDescending { it.dateTaken }
            }
        }
        return list
    }

    fun startObserving() {
        if (observeJob != null) {
            refresh()
            return
        }
        _uiState.value = GalleryUiState.Loading
        observeJob = viewModelScope.launch {
            repository.observeLibrary().collect {
                loadInternal(showLoading = _photos.value.isEmpty())
            }
        }
    }

    fun stopObserving() {
        observeJob?.cancel()
        observeJob = null
        _photos.value = emptyList()
        _albums.value = emptyList()
        _uiState.value = GalleryUiState.Idle
        _isRefreshing.value = false
    }

    fun refresh() {
        viewModelScope.launch {
            loadInternal(showLoading = _photos.value.isEmpty())
        }
    }

    fun photosForAlbum(albumId: String): List<Photo> {
        if (albumId.isBlank()) return _photos.value
        return visiblePhotos(albumId = albumId, applyTypeFilter = false)
    }

    fun albumById(albumId: String): Album? {
        return _mergedAlbums.value.firstOrNull { it.id == albumId }
            ?: _albums.value.firstOrNull { it.id == albumId }
    }

    fun mergedAlbums(): List<Album> = _mergedAlbums.value

    private fun rebuildMerged() {
        viewModelScope.launch(Dispatchers.Default) {
            val next = computeMergedAlbums()
            _mergedAlbums.value = next
        }
    }

    private fun computeMergedAlbums(): List<Album> {
        val library = _albums.value
        val photos = _photos.value.filter { it.key !in _hidden.value }
        val custom = _userAlbums.value.map { user ->
            val items = photos.filter { it.key in user.keys.toSet() }
            smartAlbum("u:${user.id}", user.name, items, isUser = true, keys = user.keys)
        }
        val today = photos.filter { isOnThisDay(it.dateTaken) }
        val recent = photos.filter {
            it.dateTaken >= System.currentTimeMillis() - 7L * 24 * 60 * 60 * 1000
        }
        val shots = photos.filter { isScreenshot(it) }
        val reels = photos.filter { it.isReel() }
        val viewed = _recentViews.value.mapNotNull { key -> photos.firstOrNull { it.key == key } }
        val hiddenItems = _photos.value.filter { it.key in _hidden.value }
        val monthCal = Calendar.getInstance()
        val thisMonth = photos.filter {
            if (it.dateTaken <= 0L) false else {
                val c = Calendar.getInstance().apply { timeInMillis = it.dateTaken }
                c.get(Calendar.MONTH) == monthCal.get(Calendar.MONTH) &&
                    c.get(Calendar.YEAR) == monthCal.get(Calendar.YEAR)
            }
        }
        val large = photos.filter { it.sizeBytes >= 8L * 1024 * 1024 }
        val videos = photos.filter { it.isVideo }
        val recordings = photos.filter { isScreenRecording(it) }
        val downloads = photos.filter { isDownload(it) }
        val smart = buildList {
            if (reels.isNotEmpty()) add(smartAlbum("s:reels", "Reels", reels))
            if (videos.isNotEmpty()) add(smartAlbum("s:videos", "Videos", videos))
            if (viewed.isNotEmpty()) add(smartAlbum("s:viewed", "Recently viewed", viewed))
            if (today.isNotEmpty()) add(smartAlbum("s:today", "On this day", today))
            if (recent.isNotEmpty()) add(smartAlbum("s:recent", "Recents", recent))
            if (thisMonth.isNotEmpty()) add(smartAlbum("s:month", "This month", thisMonth))
            if (shots.isNotEmpty()) add(smartAlbum("s:screenshots", "Screenshots", shots))
            if (recordings.isNotEmpty()) add(smartAlbum("s:recordings", "Recordings", recordings))
            if (downloads.isNotEmpty()) add(smartAlbum("s:downloads", "Downloads", downloads))
            if (large.isNotEmpty()) add(smartAlbum("s:large", "Large files", large))
            if (hiddenItems.isNotEmpty()) add(smartAlbum("s:hidden", "Hidden", hiddenItems))
        }
        val rest = (custom + library).sortedByDescending { it.lastModified }
        val pinned = _pinnedAlbums.value
        return smart + rest.filter { it.id in pinned } + rest.filter { it.id !in pinned }
    }

    private fun smartAlbum(
        id: String,
        name: String,
        items: List<Photo>,
        isUser: Boolean = false,
        keys: List<String> = emptyList(),
    ): Album {
        val cover = items.maxByOrNull { it.dateTaken }
        return Album(
            id = id,
            name = name,
            coverUri = cover?.uri ?: Uri.EMPTY,
            photoCount = items.size,
            lastModified = cover?.dateTaken ?: 0L,
            coverIsVideo = cover?.isVideo == true,
            videoCount = items.count { it.isVideo },
            isUser = isUser,
            mediaKeys = keys,
        )
    }

    private fun isOnThisDay(timestamp: Long): Boolean {
        if (timestamp <= 0L) return false
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = timestamp }
        return then.get(Calendar.MONTH) == now.get(Calendar.MONTH) &&
            then.get(Calendar.DAY_OF_MONTH) == now.get(Calendar.DAY_OF_MONTH) &&
            then.get(Calendar.YEAR) != now.get(Calendar.YEAR)
    }

    private fun isScreenshot(photo: Photo): Boolean {
        val name = photo.name.lowercase()
        val bucket = photo.bucketName.lowercase()
        return name.contains("screenshot") || bucket.contains("screenshot")
    }

    private fun isScreenRecording(photo: Photo): Boolean {
        if (!photo.isVideo) return false
        val label = "${photo.name} ${photo.bucketName}".lowercase()
        return label.contains("record") || label.contains("screencast") || label.contains("screen rec")
    }

    private fun isDownload(photo: Photo): Boolean {
        val label = "${photo.name} ${photo.bucketName}".lowercase()
        return label.contains("download")
    }

    private suspend fun loadInternal(showLoading: Boolean) {
        if (showLoading) {
            _uiState.value = GalleryUiState.Loading
        } else {
            _isRefreshing.value = true
        }
        try {
            val library = withContext(Dispatchers.IO) {
                repository.loadLibrary()
            }
            applyLibrary(library)
        } catch (security: SecurityException) {
            _uiState.value = GalleryUiState.Error(
                "Luma doesn’t have permission to read media on this device.",
            )
        } catch (error: Exception) {
            if (_photos.value.isEmpty()) {
                _uiState.value = GalleryUiState.Error(
                    error.message?.ifBlank { null } ?: "Couldn’t load your library.",
                )
            }
        } finally {
            _isRefreshing.value = false
        }
    }

    private fun applyLibrary(library: MediaLibrary) {
        _photos.value = library.photos
        _albums.value = library.albums
        rebuildMerged()
        _uiState.value = if (library.photos.isEmpty()) {
            GalleryUiState.Empty
        } else {
            GalleryUiState.Ready(
                photoCount = library.photos.size,
                albumCount = library.albums.size,
            )
        }
    }
}
