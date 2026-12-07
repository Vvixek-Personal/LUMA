package com.example.ui.gallery

import androidx.compose.runtime.Immutable
import com.example.data.model.MediaAccessStatus
import com.example.data.model.MediaAlbum
import com.example.data.model.MediaPhoto
import com.example.data.model.PhotoDateSection

sealed interface GalleryUiState {

    @Immutable
    data class PermissionRequired(
        val wasDenied: Boolean
    ) : GalleryUiState

    data object Loading : GalleryUiState

    @Immutable
    data class Loaded(
        val photos: List<MediaPhoto>,
        val sections: List<PhotoDateSection>,
        val albums: List<MediaAlbum>,
        val accessStatus: MediaAccessStatus
    ) : GalleryUiState

    @Immutable
    data class Error(
        val message: String?
    ) : GalleryUiState
}
