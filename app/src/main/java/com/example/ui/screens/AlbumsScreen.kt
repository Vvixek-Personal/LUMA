package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MediaAccessStatus
import com.example.data.model.MediaAlbum
import com.example.ui.components.EmptyLibraryView
import com.example.ui.components.LimitedAccessBanner
import com.example.ui.components.PhotoThumbnail

@Composable
fun AlbumsScreen(
    albums: List<MediaAlbum>,
    accessStatus: MediaAccessStatus,
    onAlbumClick: (MediaAlbum) -> Unit,
    onManageLimitedAccess: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        AlbumsHeader(albumCount = albums.size)

        if (accessStatus == MediaAccessStatus.GrantedLimited) {
            LimitedAccessBanner(onManageClick = onManageLimitedAccess)
        }

        if (albums.isEmpty()) {
            EmptyLibraryView(
                title = stringResource(R.string.empty_albums_title),
                body = stringResource(R.string.empty_albums_body),
                icon = Icons.Outlined.Collections,
                onRefresh = onRefresh
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 156.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("albums_grid"),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                items(
                    items = albums,
                    key = { it.bucketId },
                    contentType = { "album_item" }
                ) { album ->
                    AlbumGridItem(
                        album = album,
                        onClick = { onAlbumClick(album) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumsHeader(
    albumCount: Int,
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
            text = stringResource(R.string.albums_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (albumCount > 0) {
            Text(
                text = stringResource(R.string.album_count_summary, albumCount),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}

@Composable
private fun AlbumGridItem(
    album: MediaAlbum,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("album_item_${album.bucketId}")
    ) {
        PhotoThumbnail(
            uri = album.coverUri,
            contentDescription = stringResource(R.string.cd_album_cover, album.name),
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            targetSizeDp = 180.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = album.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = if (album.photoCount == 1) {
                stringResource(R.string.photo_count_singular, album.photoCount)
            } else {
                stringResource(R.string.photo_count_plural, album.photoCount)
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
