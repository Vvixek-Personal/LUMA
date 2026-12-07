package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaAccessStatus
import com.example.data.model.MediaPhoto
import com.example.data.model.PhotoDateSection
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.LimitedAccessBanner
import com.example.ui.components.PhotoThumbnail

@Composable
fun PhotosScreen(
    sections: List<PhotoDateSection>,
    totalPhotoCount: Int,
    accessStatus: MediaAccessStatus,
    onPhotoClick: (MediaPhoto) -> Unit,
    onManageLimitedAccess: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        PhotosHeader(totalPhotoCount = totalPhotoCount)

        if (accessStatus == MediaAccessStatus.GrantedLimited) {
            LimitedAccessBanner(onManageClick = onManageLimitedAccess)
        }

        if (sections.isEmpty()) {
            EmptyLibraryView(
                title = stringResource(R.string.empty_photos_title),
                body = stringResource(R.string.empty_photos_body),
                onRefresh = onRefresh
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 112.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("photos_grid"),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                sections.forEach { section ->
                    item(
                        key = "header_${section.id}",
                        span = { GridItemSpan(maxLineSpan) },
                        contentType = "date_header"
                    ) {
                        Text(
                            text = section.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp)
                        )
                    }

                    items(
                        items = section.photos,
                        key = { it.id },
                        contentType = { "photo_tile" }
                    ) { photo ->
                        PhotoThumbnail(
                            uri = photo.contentUri,
                            contentDescription = stringResource(
                                R.string.cd_photo_thumbnail,
                                section.label
                            ),
                            onClick = { onPhotoClick(photo) },
                            modifier = Modifier.testTag("photo_item_${photo.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotosHeader(
    totalPhotoCount: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.photos_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (totalPhotoCount > 0) {
            Text(
                text = if (totalPhotoCount == 1) {
                    stringResource(R.string.photo_count_singular, totalPhotoCount)
                } else {
                    stringResource(R.string.photo_count_plural, totalPhotoCount)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}
