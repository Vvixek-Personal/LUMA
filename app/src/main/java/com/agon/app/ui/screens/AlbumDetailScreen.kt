package com.agon.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import android.content.Intent
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.data.Photo
import com.agon.app.data.itemCountLabel
import com.agon.app.ui.components.EmptyLibraryPane
import com.agon.app.ui.components.PhotoAction
import com.agon.app.ui.components.PhotoGrid
import com.agon.app.viewmodel.GalleryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    albumId: String,
    viewModel: GalleryViewModel,
    onBack: () -> Unit,
    onPhotoClick: (Photo) -> Unit,
) {
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val merged by viewModel.mergedAlbumsFlow.collectAsStateWithLifecycle()
    val gridSize by viewModel.gridSize.collectAsStateWithLifecycle()
    val dateZoom by viewModel.dateZoom.collectAsStateWithLifecycle()
    val pinchDateZoom by viewModel.pinchDateZoom.collectAsStateWithLifecycle()
    val keepAspectRatio by viewModel.keepAspectRatio.collectAsStateWithLifecycle()
    val showDates by viewModel.showDates.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val selectionMode by viewModel.selectionMode.collectAsStateWithLifecycle()
    val selectedKeys by viewModel.selectedKeys.collectAsStateWithLifecycle()
    val hiddenPin by viewModel.hiddenPin.collectAsStateWithLifecycle()
    val hiddenUnlocked by viewModel.hiddenUnlocked.collectAsStateWithLifecycle()
    val hidden by viewModel.hidden.collectAsStateWithLifecycle()
    val pinnedAlbums by viewModel.pinnedAlbums.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val album = remember(merged, albumId) { merged.firstOrNull { it.id == albumId } }
    val albumPhotos = remember(photos, albumId, hidden) {
        viewModel.visiblePhotos(albumId = albumId, applyTypeFilter = false)
    }
    var pinAttempt by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf(false) }

    if (albumId == "s:hidden" && hiddenPin.isNotBlank() && !hiddenUnlocked) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text("Hidden album", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Enter your PIN to view hidden photos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            )
            OutlinedTextField(
                value = pinAttempt,
                onValueChange = {
                    pinAttempt = it.filter { ch -> ch.isDigit() }.take(6)
                    pinError = false
                },
                label = { Text("PIN") },
                singleLine = true,
                isError = pinError,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            )
            Button(
                onClick = {
                    if (!viewModel.unlockHidden(pinAttempt)) pinError = true
                },
                modifier = Modifier.padding(top = 16.dp),
                enabled = pinAttempt.length >= 4,
            ) { Text("Unlock") }
            TextButton(onClick = onBack) { Text("Back") }
        }
        return
    }
    LaunchedEffect(albumId) {
        if (albumId == "s:reels") viewModel.openUnwatchedReels()
    }
    val autoLock by viewModel.autoLockHidden.collectAsStateWithLifecycle()
    androidx.compose.runtime.DisposableEffect(albumId, autoLock) {
        onDispose {
            if (albumId == "s:hidden" && autoLock) viewModel.lockHidden()
        }
    }
    val title = album?.name ?: "Album"
    val countLabel = albumPhotos.itemCountLabel()
    var confirmDeleteAlbum by remember { mutableStateOf(false) }
    var renameOpen by remember { mutableStateOf(false) }
    var renameValue by remember { mutableStateOf(title) }

    if (renameOpen && album?.isUser == true) {
        AlertDialog(
            onDismissRequest = { renameOpen = false },
            title = { Text("Rename album") },
            text = {
                OutlinedTextField(
                    value = renameValue,
                    onValueChange = { renameValue = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameUserAlbum(albumId.removePrefix("u:"), renameValue)
                        renameOpen = false
                    },
                    enabled = renameValue.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameOpen = false }) { Text("Cancel") }
            },
        )
    }

    if (confirmDeleteAlbum && album?.isUser == true) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAlbum = false },
            title = { Text("Delete album?") },
            text = { Text("This removes the album from Luma. Photos stay in your library.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteUserAlbum(albumId.removePrefix("u:"))
                        confirmDeleteAlbum = false
                        onBack()
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAlbum = false }) { Text("Cancel") }
            },
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        com.agon.app.ui.components.LiquidGlassSurface(
            shape = com.agon.app.ui.theme.ShapeExtraLarge,
            shadowElevation = 6.dp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = countLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                actions = {
                    var more by remember { mutableStateOf(false) }
                    Box {
                        IconButton(onClick = { more = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                            DropdownMenuItem(
                                text = { Text(if (albumId in pinnedAlbums) "Unpin" else "Pin") },
                                onClick = {
                                    more = false
                                    viewModel.togglePinnedAlbum(albumId)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Share") },
                                onClick = {
                                    more = false
                                    val items = albumPhotos
                                    if (items.isEmpty()) return@DropdownMenuItem
                                    val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                        type = "*/*"
                                        putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(items.map { it.uri }))
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    try {
                                        context.startActivity(Intent.createChooser(intent, "Share album"))
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "Couldn’t share album", Toast.LENGTH_SHORT).show()
                                    }
                                },
                            )
                            if (album?.isUser == true && selectionMode) {
                                DropdownMenuItem(
                                    text = { Text("Remove from album") },
                                    onClick = {
                                        more = false
                                        viewModel.removeSelectionFromAlbum(albumId)
                                    },
                                )
                            }
                            if (album?.isUser == true) {
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    onClick = {
                                        more = false
                                        renameValue = title
                                        renameOpen = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete album") },
                                    onClick = {
                                        more = false
                                        confirmDeleteAlbum = true
                                    },
                                )
                            }
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent,
                ),
            )
        }
        if (albumPhotos.isEmpty()) {
            EmptyLibraryPane()
        } else {
            PhotoGrid(
                photos = albumPhotos,
                onPhotoClick = { photo ->
                    if (selectionMode) viewModel.toggleSelected(photo.key) else onPhotoClick(photo)
                },
                onPhotoLongClick = { photo -> viewModel.enterSelection(photo.key) },
                contentPadding = PaddingValues(bottom = 24.dp),
                gridMinSize = gridSize.minDp.dp,
                dateZoom = dateZoom,
                onDateZoomChange = viewModel::setDateZoom,
                pinchEnabled = false,
                keepAspectRatio = keepAspectRatio,
                showDate = showDates,
                onContextAction = { photo, action ->
                    when (action) {
                        PhotoAction.Favorite -> viewModel.toggleFavorite(photo.key)
                        PhotoAction.Share -> {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = if (photo.isVideo) "video/*" else "image/*"
                                putExtra(Intent.EXTRA_STREAM, photo.uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            try {
                                context.startActivity(Intent.createChooser(intent, "Share"))
                            } catch (_: Exception) { }
                        }
                        PhotoAction.Details -> onPhotoClick(photo)
                        PhotoAction.Edit -> if (!photo.isVideo) viewModel.openEditor(photo)
                        PhotoAction.Select -> viewModel.enterSelection(photo.key)
                        PhotoAction.AddToAlbum -> viewModel.enterSelection(photo.key)
                        PhotoAction.Hide -> viewModel.toggleHidden(photo.key)
                        PhotoAction.Delete -> viewModel.enterSelection(photo.key)
                    }
                },
                selectedKeys = selectedKeys,
                selectionMode = selectionMode,
                favoritedKeys = favorites,
            )
        }
    }
}
