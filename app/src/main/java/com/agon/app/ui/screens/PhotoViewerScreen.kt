package com.agon.app.ui.screens

import android.app.Activity
import android.app.WallpaperManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import coil3.compose.AsyncImagePainter
import com.agon.app.data.Photo
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import com.agon.app.ui.components.ContextualActionBarState
import com.agon.app.ui.components.ContextualBarMode
import com.agon.app.ui.components.GlassIconButton
import com.agon.app.ui.components.LiquidGlassContextualActionBar
import com.agon.app.ui.components.LiquidGlassSurface
import com.agon.app.ui.components.MediaDetailsSheet
import com.agon.app.ui.components.OverflowDismissScrim
import com.agon.app.ui.components.VideoEditorControls
import com.agon.app.ui.components.ViewerContextualAction
import com.agon.app.ui.components.ZoomableImage
import com.agon.app.ui.components.createGalleryPlayer
import com.agon.app.ui.components.rememberLumaHaptics
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.lumaSpring
import com.agon.app.ui.theme.ShapeFull
import com.agon.app.viewmodel.GalleryViewModel
import com.agon.app.viewmodel.ViewerSession
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoViewerScreen(
    session: ViewerSession,
    viewModel: GalleryViewModel,
    onBack: () -> Unit,
) {
    val allPhotos by viewModel.photos.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val captions by viewModel.captions.collectAsStateWithLifecycle()
    val autoplay by viewModel.autoplayVideos.collectAsStateWithLifecycle()
    val showViewerName by viewModel.showViewerName.collectAsStateWithLifecycle()
    val muteByDefault by viewModel.muteByDefault.collectAsStateWithLifecycle()
    val loopVideos by viewModel.loopVideos.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val photos = remember(allPhotos, session, favorites, searchQuery, sortOrder) {
        viewModel.visiblePhotos(
            albumId = session.albumId,
            favoritesOnly = session.favoritesOnly,
            applyTypeFilter = session.albumId.isBlank() && !session.favoritesOnly,
        ).let { list ->
            if (session.filter != com.agon.app.data.MediaFilter.All && session.albumId.isBlank() && !session.favoritesOnly) {
                list
            } else {
                list
            }
        }
    }
    val initialIndex = remember(session.mediaKey, photos) {
        photos.indexOfFirst { it.key == session.mediaKey }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(initialPage = initialIndex) { photos.size }
    var showChrome by remember { mutableStateOf(true) }
    var overflowOpen by remember { mutableStateOf(false) }
    var timelineInteracting by remember { mutableStateOf(false) }
    var userActivityTick by remember { mutableIntStateOf(0) }
    var wasPlayingBeforeDrag by remember { mutableStateOf(false) }
    var currentScale by remember { mutableFloatStateOf(1f) }
    var showDetails by remember { mutableStateOf(false) }
    var slideshow by remember { mutableStateOf(false) }
    val view = LocalView.current
    val focusRequester = remember { FocusRequester() }
    var playing by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberLumaHaptics()
    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.refresh()
            onBack()
        }
    }

    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val settleY = remember { Animatable(0f) }
    var settling by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var dismissing by remember { mutableStateOf(false) }

    val offsetY = if (settling) settleY.value else dragY
    val height = containerSize.height.coerceAtLeast(1).toFloat()
    val dragFraction = (abs(offsetY) / height).coerceIn(0f, 1f)
    val bgAlpha = (1f - dragFraction * 1.35f).coerceIn(0f, 1f)
    val mediaScale = 1f - 0.12f * dragFraction
    val zoomed = currentScale > 1.05f
    val canDismiss = !zoomed && !dismissing

    val player = remember {
        createGalleryPlayer(context).apply { playWhenReady = autoplay }
    }
    DisposableEffect(Unit) {
        val window = (view.context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
            }
        }
        player.addListener(listener)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            player.removeListener(listener)
            player.release()
        }
    }

    BackHandler(enabled = overflowOpen || !dismissing) {
        if (overflowOpen) {
            overflowOpen = false
        } else {
            onBack()
        }
    }

    LaunchedEffect(photos) {
        if (photos.isEmpty()) onBack()
    }

    LaunchedEffect(pagerState.currentPage) {
        currentScale = 1f
        showChrome = true
        overflowOpen = false
        timelineInteracting = false
    }

    LaunchedEffect(slideshow, photos.size) {
        if (!slideshow || photos.size < 2) return@LaunchedEffect
        while (true) {
            delay(3500)
            val next = (pagerState.currentPage + 1) % photos.size
            pagerState.animateScrollToPage(next)
        }
    }

    val currentPhoto = photos.getOrNull(pagerState.currentPage)
    val isFavorite = currentPhoto?.key in favorites

    LaunchedEffect(
        showChrome,
        playing,
        currentPhoto?.isVideo,
        dragging,
        timelineInteracting,
        overflowOpen,
        userActivityTick,
    ) {
        if (showChrome && playing && currentPhoto?.isVideo == true &&
            !dragging && !timelineInteracting && !overflowOpen
        ) {
            delay(3200)
            showChrome = false
        }
    }

    LaunchedEffect(currentPhoto?.key) {
        val item = currentPhoto
        if (item == null || !item.isVideo) {
            player.stop()
            player.clearMediaItems()
            return@LaunchedEffect
        }
        player.setMediaItem(MediaItem.fromUri(item.uri))
        player.prepare()
        val resume = viewModel.videoPositions.value[item.key] ?: 0L
        if (resume > 1_000L) player.seekTo(resume)
        player.volume = if (muteByDefault) 0f else 1f
        player.playWhenReady = autoplay
    }

    DisposableEffect(currentPhoto?.key) {
        val key = currentPhoto?.key
        val video = currentPhoto?.isVideo == true
        onDispose {
            if (video && key != null) {
                viewModel.saveVideoPosition(key, player.currentPosition)
            }
        }
    }

    LaunchedEffect(dragging, dismissing, currentPhoto?.isVideo) {
        if (currentPhoto?.isVideo != true) return@LaunchedEffect
        if (dragging || dismissing) {
            if (player.isPlaying) {
                wasPlayingBeforeDrag = true
                player.pause()
            }
        } else if (wasPlayingBeforeDrag) {
            wasPlayingBeforeDrag = false
            player.play()
        }
    }

    fun finishDismiss() {
        if (dismissing) return
        dismissing = true
        onBack()
    }

    fun settleBack() {
        scope.launch {
            settling = true
            settleY.snapTo(dragY)
            settleY.animateTo(
                0f,
                spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMedium),
            )
            dragY = 0f
            settling = false
            dragging = false
        }
    }

    val draggableState = rememberDraggableState { delta ->
        if (!canDismiss) return@rememberDraggableState
        settling = false
        dragY += delta
    }

    if (showDetails && currentPhoto != null) {
        MediaDetailsSheet(
            photo = currentPhoto,
            caption = captions[currentPhoto.key].orEmpty(),
            onCaptionChange = { viewModel.setCaption(currentPhoto.key, it) },
            onDismiss = { showDetails = false },
        )
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionRight -> {
                        if (pagerState.currentPage < photos.lastIndex) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                        true
                    }
                    Key.DirectionLeft -> {
                        if (pagerState.currentPage > 0) {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                        }
                        true
                    }
                    else -> false
                }
            }
            .onSizeChanged { containerSize = it },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = bgAlpha)),
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = offsetY
                    scaleX = mediaScale
                    scaleY = mediaScale
                }
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Vertical,
                    enabled = canDismiss,
                    onDragStarted = {
                        dragging = true
                        showChrome = false
                        overflowOpen = false
                        settling = false
                        player.pause()
                    },
                    onDragStopped = { velocity ->
                        val threshold = height * 0.18f
                        val fast = abs(velocity) > 1400f
                        val far = abs(dragY) > threshold
                        if ((fast || far) && abs(dragY) > 24f) finishDismiss() else settleBack()
                    },
                ),
        ) {
            if (photos.isNotEmpty()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    beyondViewportPageCount = 0,
                    userScrollEnabled = !zoomed && !dragging && !settling && !dismissing,
                    key = { index -> photos[index].key },
                ) { page ->
                    val photo = photos[page]
                    val isCurrent = page == pagerState.currentPage
                    ViewerPage(
                        photo = photo,
                        isCurrent = isCurrent,
                        player = player,
                        showVideoControls = showChrome && isCurrent && !dragging && !dismissing,
                        onTap = {
                            if (overflowOpen) {
                                overflowOpen = false
                                userActivityTick++
                            } else {
                                showChrome = !showChrome
                            }
                        },
                        onUserAction = {
                            showChrome = true
                            userActivityTick++
                        },
                        onScaleChange = { scale ->
                            if (page == pagerState.currentPage) currentScale = scale
                        },
                        loopDefault = loopVideos,
                        onTimelineInteractionChange = { active ->
                            if (isCurrent) {
                                timelineInteracting = active
                                if (!active) userActivityTick++
                            }
                        },
                    )
                }
            }
        }

        // Outside-tap dismiss scrim behind Top Bar and Overflow Bar
        OverflowDismissScrim(
            visible = overflowOpen && !dragging && !dismissing,
            onDismiss = {
                overflowOpen = false
                userActivityTick++
            },
        )

        AnimatedVisibility(
            visible = (showChrome || overflowOpen) && !dragging && !dismissing && dragFraction < 0.02f,
            enter = fadeIn(lumaSpring()) + scaleIn(initialScale = 0.98f, animationSpec = lumaSpring()),
            exit = fadeOut(lumaSpring()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    modifier = Modifier.testTag("viewer_back_button"),
                )
                Spacer(Modifier.weight(1f))
                val heartScale by animateFloatAsState(
                    targetValue = if (isFavorite) 1.14f else 1.0f,
                    animationSpec = MotionTokens.bouncySpring(),
                    label = "viewer-favorite-pop",
                )
                GlassIconButton(
                    icon = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = "Favorite",
                    onClick = {
                        currentPhoto?.let {
                            haptics.confirm()
                            viewModel.toggleFavorite(it.key)
                        }
                    },
                    tint = if (isFavorite) Color(0xFFE25D5D) else null,
                    accent = isFavorite,
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = heartScale
                            scaleY = heartScale
                        }
                        .testTag("viewer_favorite_button"),
                )
                Spacer(Modifier.width(8.dp))
                GlassIconButton(
                    icon = Icons.Outlined.MoreVert,
                    contentDescription = "More",
                    accent = overflowOpen,
                    onClick = {
                        haptics.tick()
                        showChrome = true
                        overflowOpen = !overflowOpen
                        userActivityTick++
                    },
                    modifier = Modifier.testTag("viewer_more_button"),
                )
                Spacer(Modifier.width(8.dp))
                GlassIconButton(
                    icon = Icons.Outlined.Share,
                    contentDescription = "Share",
                    onClick = { currentPhoto?.let { shareMedia(context, it) } },
                    modifier = Modifier.testTag("viewer_share_button"),
                )
            }
        }

        val barMode = when {
            dragging || dismissing || dragFraction >= 0.02f -> ContextualBarMode.Hidden
            overflowOpen -> ContextualBarMode.Overflow
            showChrome && currentPhoto?.isVideo == false -> ContextualBarMode.Compact
            else -> ContextualBarMode.Hidden
        }
        LiquidGlassContextualActionBar(
            state = ContextualActionBarState(
                mode = barMode,
                isVideo = currentPhoto?.isVideo == true,
                isSlideshowActive = slideshow,
            ),
            onAction = { action ->
                overflowOpen = false
                userActivityTick++
                val photo = currentPhoto ?: return@LiquidGlassContextualActionBar
                when (action) {
                    ViewerContextualAction.Slideshow -> {
                        slideshow = !slideshow
                        haptics.tick()
                    }
                    ViewerContextualAction.Edit -> {
                        if (!photo.isVideo) viewModel.openEditor(photo)
                    }
                    ViewerContextualAction.Details -> {
                        showDetails = true
                    }
                    ViewerContextualAction.Wallpaper -> {
                        if (!photo.isVideo) {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching {
                                        context.contentResolver.openInputStream(photo.uri)?.use { stream ->
                                            WallpaperManager.getInstance(context).setStream(stream)
                                        }
                                    }.isSuccess
                                }
                                Toast.makeText(
                                    context,
                                    if (ok) "Wallpaper updated" else "Couldn’t set wallpaper",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    }
                    ViewerContextualAction.CopyName -> {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("name", photo.name))
                        Toast.makeText(context, "Name copied", Toast.LENGTH_SHORT).show()
                    }
                    ViewerContextualAction.Copy -> {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newUri(context.contentResolver, photo.name, photo.uri))
                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                    }
                    ViewerContextualAction.OpenWith -> {
                        try {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(
                                        photo.uri,
                                        if (photo.isVideo) "video/*" else "image/*",
                                    )
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                },
                            )
                        } catch (_: Exception) {
                            Toast.makeText(context, "Nothing can open this", Toast.LENGTH_SHORT).show()
                        }
                    }
                    ViewerContextualAction.Hide -> {
                        viewModel.toggleHidden(photo.key)
                        onBack()
                    }
                    ViewerContextualAction.Delete -> {
                        val pending = viewModel.createDeleteRequest(setOf(photo.key))
                        if (pending != null) {
                            deleteLauncher.launch(IntentSenderRequest.Builder(pending).build())
                        } else {
                            viewModel.deleteLegacy(setOf(photo.key))
                            viewModel.refresh()
                            onBack()
                        }
                    }
                }
            },
            onOpenOverflow = {
                haptics.tick()
                showChrome = true
                overflowOpen = true
            },
        )

        AnimatedVisibility(
            visible = showViewerName && showChrome && !overflowOpen &&
                currentPhoto?.isVideo == false && !dragging && dragFraction < 0.02f,
            enter = fadeIn(MotionTokens.fastEffectsSpec()) + slideInVertically(MotionTokens.gentleSpring()) { it / 3 },
            exit = fadeOut(MotionTokens.fastEffectsSpec()) + slideOutVertically(MotionTokens.snappySpring()) { it / 3 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp, start = 24.dp, end = 24.dp),
        ) {
            LiquidGlassSurface(
                shape = ShapeFull,
                shadowElevation = 6.dp,
            ) {
                Text(
                    text = currentPhoto?.name.orEmpty(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        if (showViewerName && showChrome && !overflowOpen && currentPhoto?.isVideo == true && !dragging) {
            Text(
                text = currentPhoto.name,
                color = Color.White.copy(alpha = 0.86f),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 66.dp, start = 24.dp, end = 24.dp),
            )
        }
    }
}

@Composable
private fun ViewerPage(
    photo: Photo,
    isCurrent: Boolean,
    player: ExoPlayer,
    showVideoControls: Boolean,
    onTap: () -> Unit,
    onUserAction: () -> Unit,
    onScaleChange: (Float) -> Unit,
    loopDefault: Boolean = false,
    onTimelineInteractionChange: (Boolean) -> Unit = {},
) {
    var imageState by remember(photo.key) { mutableStateOf<AsyncImagePainter.State?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        if (photo.isVideo) {
            if (isCurrent) {
                VideoEditorControls(
                    player = player,
                    visible = showVideoControls,
                    onToggleChrome = onTap,
                    onScaleChange = onScaleChange,
                    onUserAction = onUserAction,
                    modifier = Modifier.fillMaxSize(),
                    loopDefault = loopDefault,
                    mediaKey = photo.key,
                    onTimelineInteractionChange = onTimelineInteractionChange,
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().background(Color.Black))
            }
        } else {
            ZoomableImage(
                model = photo.uri,
                contentDescription = photo.name.ifBlank { "Photo" },
                onTap = onTap,
                onScaleChange = onScaleChange,
                onState = { imageState = it },
            )
            if (imageState is AsyncImagePainter.State.Loading) {
                CircularProgressIndicator(color = Color.White.copy(alpha = 0.7f))
            }
            if (imageState is AsyncImagePainter.State.Error) {
                Text(
                    text = "Couldn’t load this photo",
                    color = Color.White.copy(alpha = 0.8f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

private fun shareMedia(context: android.content.Context, photo: Photo) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (photo.isVideo) "video/*" else "image/*"
            putExtra(Intent.EXTRA_STREAM, photo.uri)
            clipData = ClipData.newRawUri(photo.name, photo.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share"))
    } catch (_: Exception) {
        Toast.makeText(context, "Sharing isn’t available right now", Toast.LENGTH_SHORT).show()
    }
}
