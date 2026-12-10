package com.agon.app.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.agon.app.ui.components.VideoSurface
import com.agon.app.ui.components.createGalleryPlayer
import com.agon.app.ui.theme.PlayerAccent
import com.agon.app.viewmodel.GalleryViewModel
import com.agon.app.viewmodel.ReelsSession

@OptIn(UnstableApi::class)
@Composable
fun ReelsPlayerScreen(
    session: ReelsSession,
    viewModel: GalleryViewModel,
    onBack: () -> Unit,
) {
    val allPhotos by viewModel.photos.collectAsStateWithLifecycle()
    val reels = remember(allPhotos, session.keys) {
        session.keys.mapNotNull { key -> allPhotos.firstOrNull { it.key == key } }
    }
    val pagerState = rememberPagerState { reels.size }
    val context = LocalContext.current
    val player = remember {
        createGalleryPlayer(context).apply {
            repeatMode = Player.REPEAT_MODE_ONE
            playWhenReady = true
            volume = 1f
        }
    }
    var paused by remember { mutableStateOf(false) }
    val view = LocalView.current

    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            player.release()
        }
    }

    BackHandler(onBack = onBack)

    LaunchedEffect(reels) {
        if (reels.isEmpty()) onBack()
    }

    val current = reels.getOrNull(pagerState.currentPage)

    LaunchedEffect(current?.key) {
        val item = current ?: return@LaunchedEffect
        player.setMediaItem(MediaItem.fromUri(item.uri))
        player.prepare()
        player.volume = 1f
        player.playWhenReady = !paused
        player.play()
    }

    DisposableEffect(pagerState.currentPage, current?.key) {
        val key = current?.key
        onDispose {
            if (key != null) viewModel.markReelWatched(key)
        }
    }

    LaunchedEffect(paused) {
        if (paused) player.pause() else player.play()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        if (reels.isNotEmpty()) {
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = 1,
                key = { reels[it].key },
            ) { page ->
                val photo = reels[page]
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(photo.key) {
                            detectTapGestures(
                                onTap = { paused = !paused },
                                onDoubleTap = { viewModel.toggleFavorite(photo.key) },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (page == pagerState.currentPage) {
                        VideoSurface(
                            player = player,
                            modifier = Modifier.fillMaxSize(),
                            fillFrame = true,
                        )
                    } else {
                        Box(Modifier.fillMaxSize().background(Color.Black))
                    }
                }
            }
        }

        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(8.dp),
        ) {
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
                .padding(start = 20.dp, end = 20.dp, bottom = 36.dp, top = 40.dp),
        ) {
            Text(
                text = current?.name.orEmpty().ifBlank { "Reel" },
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
            )
            Text(
                text = "${pagerState.currentPage + 1} of ${reels.size}  ·  swipe for next",
                color = Color.White.copy(alpha = 0.72f),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp),
            )
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.22f)),
            ) {
                val frac = if (reels.isEmpty()) 0f else (pagerState.currentPage + 1f) / reels.size
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .height(3.dp)
                        .background(PlayerAccent),
                )
            }
        }
    }
}
