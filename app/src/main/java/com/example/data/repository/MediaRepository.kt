package com.example.data.repository

import com.example.data.model.MediaPhoto
import kotlinx.coroutines.flow.Flow

interface MediaRepository {
    suspend fun loadPhotos(): List<MediaPhoto>
    fun observeMediaChanges(): Flow<Unit>
}
