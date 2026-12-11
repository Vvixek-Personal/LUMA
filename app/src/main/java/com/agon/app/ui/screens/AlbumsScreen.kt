package com.agon.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.agon.app.data.Album
import com.agon.app.data.MediaPermissionStatus
import com.agon.app.ui.components.EmptyLibraryPane
import com.agon.app.ui.components.ErrorPane
import com.agon.app.ui.components.LimitedAccessBanner
import com.agon.app.ui.components.LoadingPane
import com.agon.app.ui.components.LumaWordmark
import com.agon.app.ui.components.mediaImageRequest
import com.agon.app.ui.motion.pressScale
import com.agon.app.viewmodel.GalleryUiState
import com.agon.app.viewmodel.GalleryViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AlbumsScreen(
    viewModel: GalleryViewModel,
    permissionStatus: MediaPermissionStatus,
    onManageLimitedAccess: () -> Unit,
    onAlbumClick: (Album) -> Unit,
) {
    val albums by viewModel.mergedAlbumsFlow.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val context = LocalContext.current

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = { viewModel.refresh() },
        modifier = Modifier.fillMaxSize(),
    ) {
        when (val state = uiState) {
            GalleryUiState.Idle, GalleryUiState.Loading -> LoadingPane()
            GalleryUiState.Empty -> EmptyLibraryPane()
            is GalleryUiState.Error -> ErrorPane(
                message = state.message,
                onRetry = { viewModel.refresh() },
            )
            is GalleryUiState.Ready -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 112.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "title") {
                        LumaWordmark(
                            subtitle = "Albums",
                            modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp),
                        )
                    }
                    if (permissionStatus == MediaPermissionStatus.Partial) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "limited") {
                            LimitedAccessBanner(onManage = onManageLimitedAccess)
                        }
                    }
                    items(albums, key = { it.id }) { album ->
                        val interaction = remember { MutableInteractionSource() }
                        val shape = RoundedCornerShape(22.dp)
                        val countLabel = when {
                            album.videoCount == album.photoCount && album.photoCount == 1 -> "1 video"
                            album.videoCount == album.photoCount -> "${album.photoCount} videos"
                            album.videoCount == 0 && album.photoCount == 1 -> "1 photo"
                            album.videoCount == 0 -> "${album.photoCount} photos"
                            else -> "${album.photoCount} items"
                        }
                        Column(
                            modifier = Modifier
                                .animateItem()
                                .fillMaxWidth()
                                .pressScale(interactionSource = interaction, pressedScale = 0.95f)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Button,
                                ) { onAlbumClick(album) },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .shadow(8.dp, shape, ambientColor = Color.Black.copy(alpha = 0.20f))
                                    .clip(shape)
                                    .background(MaterialTheme.colorScheme.surfaceContainer)
                                    .border(
                                        width = 0.85.dp,
                                        brush = Brush.linearGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.45f),
                                                Color.White.copy(alpha = 0.10f),
                                            ),
                                        ),
                                        shape = shape,
                                    ),
                            ) {
                                if (album.coverUri.toString().isNotBlank() && album.coverUri != android.net.Uri.EMPTY) {
                                    AsyncImage(
                                        model = mediaImageRequest(
                                            context = context,
                                            uri = album.coverUri,
                                            isVideo = album.coverIsVideo,
                                            sizePx = 280,
                                        ),
                                        contentDescription = album.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                // Floating liquid glass count badge
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.48f))
                                        .border(0.6.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = countLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                            Text(
                                text = album.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 6.dp, top = 10.dp, end = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
