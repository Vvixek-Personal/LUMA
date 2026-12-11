package com.agon.app.ui.components

import android.content.Context
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Scale
import coil3.size.Size
import coil3.video.VideoFrameDecoder
import com.agon.app.data.MediaDimensionsCache
import com.agon.app.data.Photo
import com.agon.app.data.formatDuration
import com.agon.app.data.knownAspectRatio
import com.agon.app.data.resolveMediaAspectRatio
import com.agon.app.ui.motion.MotionTokens
import kotlin.math.roundToInt

fun mediaImageRequest(
    context: Context,
    uri: Uri,
    isVideo: Boolean,
    sizePx: Int,
): ImageRequest {
    return mediaImageRequest(
        context = context,
        uri = uri,
        isVideo = isVideo,
        targetWidthPx = sizePx,
        targetHeightPx = sizePx,
        preserveAspect = false,
    )
}

fun mediaImageRequest(
    context: Context,
    uri: Uri,
    isVideo: Boolean,
    targetWidthPx: Int,
    targetHeightPx: Int,
    preserveAspect: Boolean,
): ImageRequest {
    val safeW = targetWidthPx.coerceIn(64, 1600)
    val safeH = targetHeightPx.coerceIn(64, 2200)
    val builder = ImageRequest.Builder(context)
        .data(uri)
        .size(Size(safeW, safeH))
        .scale(if (preserveAspect) Scale.FIT else Scale.FILL)
        .crossfade(false)
    if (isVideo) {
        builder.decoderFactory(VideoFrameDecoder.Factory())
    }
    return builder.build()
}

private fun computeDecodeDimensions(
    columnWidthPx: Int,
    aspectRatio: Float?,
    keepAspectRatio: Boolean,
): Pair<Int, Int> {
    val baseW = columnWidthPx.coerceIn(240, 1200)
    if (!keepAspectRatio || aspectRatio == null || !aspectRatio.isFinite() || aspectRatio <= 0f) {
        return baseW to baseW
    }
    val rawH = (baseW / aspectRatio).roundToInt().coerceAtLeast(48)
    if (rawH > 2200) {
        val scale = 2200f / rawH.toFloat()
        val adjustedW = (baseW * scale).roundToInt().coerceAtLeast(64)
        return adjustedW to 2200
    }
    return baseW to rawH
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PhotoThumbnail(
    photo: Photo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    favorited: Boolean = false,
    onLongClick: () -> Unit = {},
    keepAspectRatio: Boolean = true,
    showDate: Boolean = false,
    onContextAction: ((PhotoAction) -> Unit)? = null,
    cornerRadius: Dp = 8.dp,
    columnWidthPx: Int = 480,
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val tileScale by animateFloatAsState(
        targetValue = when {
            selected -> 0.90f
            pressed && !MotionTokens.isStandardMotion -> 0.95f
            else -> 1f
        },
        animationSpec = MotionTokens.bouncySpring(),
        label = "thumb-scale",
    )

    val immediateRatio = remember(photo.key, photo.width, photo.height, keepAspectRatio) {
        if (keepAspectRatio) photo.knownAspectRatio() else 1f
    }
    var intrinsicFallbackRatio by remember(photo.key) { mutableStateOf<Float?>(null) }

    val resolvedRatio by produceState<Float?>(
        initialValue = immediateRatio,
        key1 = photo.key,
        key2 = keepAspectRatio,
        key3 = immediateRatio,
    ) {
        value = if (!keepAspectRatio) {
            1f
        } else {
            immediateRatio ?: resolveMediaAspectRatio(context, photo)
        }
    }

    val effectiveRatio = if (!keepAspectRatio) {
        1f
    } else {
        val candidate = resolvedRatio ?: intrinsicFallbackRatio
        if (candidate != null && candidate.isFinite() && candidate > 0f) candidate else 1f
    }

    val (decodeW, decodeH) = remember(columnWidthPx, resolvedRatio, intrinsicFallbackRatio, keepAspectRatio) {
        computeDecodeDimensions(
            columnWidthPx = columnWidthPx,
            aspectRatio = if (keepAspectRatio) (resolvedRatio ?: intrinsicFallbackRatio) else 1f,
            keepAspectRatio = keepAspectRatio,
        )
    }

    val imageRequest = remember(photo.key, photo.uri, photo.isVideo, decodeW, decodeH, keepAspectRatio) {
        mediaImageRequest(
            context = context,
            uri = photo.uri,
            isVideo = photo.isVideo,
            targetWidthPx = decodeW,
            targetHeightPx = decodeH,
            preserveAspect = keepAspectRatio,
        )
    }

    Box(
        modifier = modifier
            .testTag("photo_tile_${photo.key}")
            .fillMaxWidth()
            .aspectRatio(effectiveRatio)
            .graphicsLayer {
                scaleX = tileScale
                scaleY = tileScale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
                onLongClick = {
                    if (onContextAction != null) menuOpen = true else onLongClick()
                },
            ),
    ) {
        if (onContextAction != null) {
            PhotoContextMenu(
                photo = photo,
                expanded = menuOpen,
                favorited = favorited,
                onDismiss = { menuOpen = false },
                onAction = onContextAction,
            )
        }
        AsyncImage(
            model = imageRequest,
            contentDescription = contentDescription
                ?: if (photo.isVideo) {
                    photo.name.ifBlank { "Video" }
                } else {
                    photo.name.ifBlank { "Photo" }
                },
            contentScale = if (keepAspectRatio) ContentScale.Fit else ContentScale.Crop,
            onSuccess = { successState ->
                if (keepAspectRatio && resolvedRatio == null) {
                    val intrinsic = successState.painter.intrinsicSize
                    if (intrinsic.width > 0f && intrinsic.height > 0f) {
                        val r = intrinsic.width / intrinsic.height
                        if (r.isFinite() && r > 0f) {
                            MediaDimensionsCache.put(photo.key, r)
                            intrinsicFallbackRatio = r
                        }
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        if (photo.isVideo) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.52f))
                    .border(0.75.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = photo.durationMs.formatDuration(),
                color = Color.White,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        if (showDate && photo.dateTaken > 0L) {
            Text(
                text = java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault())
                    .format(java.util.Date(photo.dateTaken)),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        if (favorited && !selectionMode) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = "Favorite",
                tint = Color(0xFFE25D5D),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(14.dp),
            )
        }
        if (selectionMode) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (selected) 0.28f else 0.08f)),
            )
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = if (selected) "Selected" else null,
                tint = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(22.dp)
                    .then(
                        if (selected) {
                            Modifier.border(2.dp, Color.White, CircleShape)
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }
}
