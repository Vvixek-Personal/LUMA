package com.example.ui.gallery

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.model.MediaAccessStatus
import com.example.data.model.MediaAlbum
import com.example.data.model.MediaPhoto
import com.example.data.model.PhotoDateSection
import com.example.data.repository.DeviceMediaRepository
import com.example.data.repository.MediaRepository
import com.example.domain.PhotoGrouping
import com.example.util.MediaPermissions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class GalleryViewModel(
    private val repository: MediaRepository,
    private val todayLabel: String,
    private val yesterdayLabel: String,
    private val fallbackAlbumName: String
) : ViewModel() {

    private val _uiState = MutableStateFlow<GalleryUiState>(GalleryUiState.Loading)
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()

    private var hasAskedPermissionBefore = false
    private var currentAccessStatus: MediaAccessStatus = MediaAccessStatus.Denied
    private var loadJob: Job? = null
    private var observerJob: Job? = null

    fun syncPermissionAndLoad(context: Context) {
        val status = MediaPermissions.checkAccessStatus(context)
        currentAccessStatus = status
        if (status == MediaAccessStatus.Denied) {
            stopObservingMedia()
            _uiState.value = GalleryUiState.PermissionRequired(wasDenied = hasAskedPermissionBefore)
        } else {
            startObservingMediaIfNeeded()
            loadLibrary(showLoading = _uiState.value !is GalleryUiState.Loaded)
        }
    }

    fun onPermissionRequestFinished(context: Context) {
        hasAskedPermissionBefore = true
        val status = MediaPermissions.checkAccessStatus(context)
        currentAccessStatus = status
        if (status == MediaAccessStatus.Denied) {
            stopObservingMedia()
            _uiState.value = GalleryUiState.PermissionRequired(wasDenied = true)
        } else {
            startObservingMediaIfNeeded()
            loadLibrary(showLoading = true)
        }
    }

    fun retry(context: Context) {
        syncPermissionAndLoad(context)
    }

    fun refresh() {
        if (currentAccessStatus != MediaAccessStatus.Denied) {
            loadLibrary(showLoading = false)
        }
    }

    fun photosForAlbum(bucketId: Long): List<MediaPhoto> {
        val loaded = _uiState.value as? GalleryUiState.Loaded ?: return emptyList()
        return loaded.photos.filter { it.bucketId == bucketId }
    }

    fun sectionsForAlbum(bucketId: Long): List<PhotoDateSection> {
        val albumPhotos = photosForAlbum(bucketId)
        return PhotoGrouping.groupPhotosByDate(
            photos = albumPhotos,
            todayLabel = todayLabel,
            yesterdayLabel = yesterdayLabel
        )
    }

    fun albumForId(bucketId: Long): MediaAlbum? {
        val loaded = _uiState.value as? GalleryUiState.Loaded ?: return null
        return loaded.albums.firstOrNull { it.bucketId == bucketId }
    }

    private fun loadLibrary(showLoading: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (showLoading) {
                _uiState.value = GalleryUiState.Loading
            }
            try {
                val photos = repository.loadPhotos()
                val sections = PhotoGrouping.groupPhotosByDate(
                    photos = photos,
                    todayLabel = todayLabel,
                    yesterdayLabel = yesterdayLabel
                )
                val albums = PhotoGrouping.deriveAlbums(
                    photos = photos,
                    fallbackAlbumName = fallbackAlbumName
                )
                _uiState.value = GalleryUiState.Loaded(
                    photos = photos,
                    sections = sections,
                    albums = albums,
                    accessStatus = currentAccessStatus
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: SecurityException) {
                _uiState.value = GalleryUiState.PermissionRequired(wasDenied = true)
            } catch (e: Exception) {
                _uiState.value = GalleryUiState.Error(e.localizedMessage)
            }
        }
    }

    private fun startObservingMediaIfNeeded() {
        if (observerJob?.isActive == true) return
        observerJob = viewModelScope.launch {
            repository.observeMediaChanges().collect {
                // Brief debounce for batch media store updates
                delay(350L)
                loadLibrary(showLoading = false)
            }
        }
    }

    private fun stopObservingMedia() {
        observerJob?.cancel()
        observerJob = null
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val appContext = context.applicationContext
            val fallbackAlbum = appContext.getString(R.string.unknown_album)
            val repository = DeviceMediaRepository(
                context = appContext,
                fallbackAlbumName = fallbackAlbum
            )
            return GalleryViewModel(
                repository = repository,
                todayLabel = appContext.getString(R.string.date_today),
                yesterdayLabel = appContext.getString(R.string.date_yesterday),
                fallbackAlbumName = fallbackAlbum
            ) as T
        }
    }
}
