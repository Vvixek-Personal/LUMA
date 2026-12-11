package com.agon.app.ui.screens

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.agon.app.data.Photo
import com.agon.app.ui.components.GlassIconButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.agon.app.ui.components.ExpressiveButton
import com.agon.app.ui.components.LiquidGlassPill
import com.agon.app.ui.components.LiquidGlassSurface
import com.agon.app.ui.theme.ShapeExtraLarge
import com.agon.app.ui.theme.ShapeFull

private enum class EditFilter(val label: String) {
    None("Original"),
    Mono("Mono"),
    Warm("Warm"),
    Cool("Cool"),
}

@Composable
fun PhotoEditorScreen(
    photo: Photo,
    onClose: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rotation by remember { mutableFloatStateOf(0f) }
    val animatedRotation by animateFloatAsState(
        targetValue = rotation,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "editor-rotation",
    )
    var filter by remember { mutableStateOf(EditFilter.None) }
    var saving by remember { mutableStateOf(false) }

    BackHandler(onBack = onClose)

    LaunchedEffect(photo.uri) {
        bitmap = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(photo.uri)?.use { BitmapFactory.decodeStream(it) }
        }
    }

    val colorFilter = when (filter) {
        EditFilter.None -> null
        EditFilter.Mono -> ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix().apply { setToSaturation(0f) },
        )
        EditFilter.Warm -> ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix(
                floatArrayOf(
                    1.15f, 0f, 0f, 0f, 12f,
                    0f, 1.05f, 0f, 0f, 6f,
                    0f, 0f, 0.9f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
        EditFilter.Cool -> ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix(
                floatArrayOf(
                    0.9f, 0f, 0f, 0f, 0f,
                    0f, 1.02f, 0f, 0f, 0f,
                    0f, 0f, 1.18f, 0f, 10f,
                    0f, 0f, 0f, 1f, 0f,
                ),
            ),
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        bitmap?.let { bmp ->
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = photo.name,
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 104.dp)
                    .graphicsLayer { rotationZ = animatedRotation },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Close",
                onClick = onClose,
            )
            ExpressiveButton(
                onClick = {
                    val src = bitmap ?: return@ExpressiveButton
                    if (saving) return@ExpressiveButton
                    saving = true
                    scope.launch {
                        val ok = withContext(Dispatchers.IO) {
                            saveEdited(context, src, rotation, filter)
                        }
                        saving = false
                        Toast.makeText(context, if (ok) "Saved to gallery" else "Couldn’t save", Toast.LENGTH_SHORT).show()
                        if (ok) {
                            onSaved()
                            onClose()
                        }
                    }
                },
                enabled = !saving && bitmap != null,
                shape = ShapeFull,
            ) {
                Text(if (saving) "Saving…" else "Save")
            }
        }
        LiquidGlassSurface(
            shape = ShapeExtraLarge,
            shadowElevation = 14.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassPill(
                    onClick = { rotation = (rotation + 90f) % 360f },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.RotateRight,
                        contentDescription = "Rotate",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                    Text("Rotate", color = MaterialTheme.colorScheme.onSurface)
                }
                EditFilter.entries.forEach { option ->
                    val selected = filter == option
                    LiquidGlassPill(
                        selected = selected,
                        onClick = { filter = option },
                    ) {
                        Text(
                            text = option.label,
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun saveEdited(
    context: android.content.Context,
    source: Bitmap,
    rotation: Float,
    filter: EditFilter,
): Boolean {
    return runCatching {
        val matrix = android.graphics.Matrix().apply { postRotate(rotation) }
        var out = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        if (filter != EditFilter.None) {
            val painted = out.copy(Bitmap.Config.ARGB_8888, true)
            val canvas = android.graphics.Canvas(painted)
            val paint = Paint().apply {
                colorFilter = when (filter) {
                    EditFilter.Mono -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                    EditFilter.Warm -> ColorMatrixColorFilter(
                        ColorMatrix(
                            floatArrayOf(
                                1.15f, 0f, 0f, 0f, 12f,
                                0f, 1.05f, 0f, 0f, 6f,
                                0f, 0f, 0.9f, 0f, 0f,
                                0f, 0f, 0f, 1f, 0f,
                            ),
                        ),
                    )
                    EditFilter.Cool -> ColorMatrixColorFilter(
                        ColorMatrix(
                            floatArrayOf(
                                0.9f, 0f, 0f, 0f, 0f,
                                0f, 1.02f, 0f, 0f, 0f,
                                0f, 0f, 1.18f, 0f, 10f,
                                0f, 0f, 0f, 1f, 0f,
                            ),
                        ),
                    )
                    else -> null
                }
            }
            canvas.drawBitmap(out, 0f, 0f, paint)
            out = painted
        }
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "Luma_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Luma")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
        resolver.openOutputStream(uri)?.use { stream ->
            out.compress(Bitmap.CompressFormat.JPEG, 92, stream)
        } ?: return@runCatching false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
        true
    }.getOrDefault(false)
}
