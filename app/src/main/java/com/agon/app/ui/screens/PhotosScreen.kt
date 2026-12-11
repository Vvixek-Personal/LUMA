package com.agon.app.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.Intent
import android.provider.MediaStore
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.agon.app.data.DateZoom
import com.agon.app.data.GridSize
import com.agon.app.data.MediaFilter
import com.agon.app.data.MediaPermissionStatus
import com.agon.app.data.Photo
import com.agon.app.data.SortOrder
import com.agon.app.ui.components.EmptyLibraryPane
import com.agon.app.ui.components.LumaWordmark
import com.agon.app.ui.components.rememberLumaHaptics
import com.agon.app.ui.components.ErrorPane
import com.agon.app.ui.components.LimitedAccessBanner
import com.agon.app.ui.components.LiquidGlassPill
import com.agon.app.ui.components.LiquidGlassSurface
import com.agon.app.ui.components.LoadingPane
import com.agon.app.ui.components.PhotoAction
import com.agon.app.ui.components.PhotoGrid
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.motion.lumaSpring
import com.agon.app.ui.theme.ShapeExtraLarge
import com.agon.app.viewmodel.GalleryUiState
import com.agon.app.viewmodel.GalleryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotosScreen(
    viewModel: GalleryViewModel,
    permissionStatus: MediaPermissionStatus,
    onManageLimitedAccess: () -> Unit,
    favoritesOnly: Boolean = false,
    onOpenSettings: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val gridSize by viewModel.gridSize.collectAsStateWithLifecycle()
    val dateZoom by viewModel.dateZoom.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectionMode by viewModel.selectionMode.collectAsStateWithLifecycle()
    val selectedKeys by viewModel.selectedKeys.collectAsStateWithLifecycle()
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val hidden by viewModel.hidden.collectAsStateWithLifecycle()
    val userAlbums by viewModel.userAlbums.collectAsStateWithLifecycle()
    val pinchDateZoom by viewModel.pinchDateZoom.collectAsStateWithLifecycle()
    val keepAspectRatio by viewModel.keepAspectRatio.collectAsStateWithLifecycle()
    val confirmDeletePref by viewModel.confirmDelete.collectAsStateWithLifecycle()
    val showDates by viewModel.showDates.collectAsStateWithLifecycle()
    val visiblePhotos = remember(photos, favorites, sortOrder, searchQuery, favoritesOnly, hidden, filter) {
        viewModel.visiblePhotos(favoritesOnly = favoritesOnly, applyTypeFilter = !favoritesOnly)
    }
    val gridState = rememberLazyGridState()
    val haptics = rememberLumaHaptics()
    var searchOpen by remember { mutableStateOf(false) }
    var confirmLegacyDelete by remember { mutableStateOf(false) }
    var createAlbumOpen by remember { mutableStateOf(false) }
    var addToAlbumOpen by remember { mutableStateOf(false) }
    var albumName by remember { mutableStateOf("") }
    val context = LocalContext.current
    val focus = LocalFocusManager.current

    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.clearSelection()
            viewModel.refresh()
        }
    }

    fun requestDelete() {
        if (confirmDeletePref) {
            confirmLegacyDelete = true
            return
        }
        val pending = viewModel.createDeleteRequest()
        if (pending != null) {
            deleteLauncher.launch(IntentSenderRequest.Builder(pending).build())
        } else {
            confirmLegacyDelete = true
        }
    }

    fun shareSelected() {
        val items = viewModel.selectedPhotos()
        if (items.isEmpty()) return
        val intent = if (items.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = if (items[0].isVideo) "video/*" else "image/*"
                putExtra(Intent.EXTRA_STREAM, items[0].uri)
                clipData = ClipData.newRawUri(items[0].name, items[0].uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(items.map { it.uri }))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        context.startActivity(Intent.createChooser(intent, "Share"))
    }

    BackHandler(enabled = selectionMode) { viewModel.clearSelection() }

    if (confirmLegacyDelete) {
        AlertDialog(
            onDismissRequest = { confirmLegacyDelete = false },
            title = { Text("Delete from device?") },
            text = { Text("This uses your device confirmation when available. Selected items will be removed from the library.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLegacyDelete = false
                        val pending = viewModel.createDeleteRequest()
                        if (pending != null) {
                            deleteLauncher.launch(IntentSenderRequest.Builder(pending).build())
                        } else {
                            viewModel.deleteLegacy()
                            viewModel.clearSelection()
                            viewModel.refresh()
                        }
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmLegacyDelete = false }) { Text("Cancel") }
            },
        )
    }

    if (createAlbumOpen) {
        AlertDialog(
            onDismissRequest = { createAlbumOpen = false },
            title = { Text("New album") },
            text = {
                OutlinedTextField(
                    value = albumName,
                    onValueChange = { albumName = it },
                    singleLine = true,
                    placeholder = { Text("Album name") },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createAlbumFromSelection(albumName)
                        createAlbumOpen = false
                    },
                    enabled = albumName.isNotBlank(),
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { createAlbumOpen = false }) { Text("Cancel") }
            },
        )
    }

    if (addToAlbumOpen) {
        AlertDialog(
            onDismissRequest = { addToAlbumOpen = false },
            title = { Text("Add to album") },
            text = {
                Column {
                    if (userAlbums.isEmpty()) {
                        Text("Create an album first, then add photos to it.")
                    } else {
                        userAlbums.forEach { album ->
                            TextButton(
                                onClick = {
                                    viewModel.addSelectionToAlbum("u:${album.id}")
                                    addToAlbumOpen = false
                                },
                            ) { Text(album.name) }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addToAlbumOpen = false }) { Text("Close") }
            },
        )
    }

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
                Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(
                        visible = selectionMode,
                        enter = slideInVertically(lumaSpring()) { -it / 2 } + fadeIn(lumaSpring()),
                        exit = slideOutVertically(lumaSpring()) { -it / 2 } + fadeOut(lumaSpring()),
                    ) {
                        SelectionBar(
                            count = selectedKeys.size,
                            onClose = { viewModel.clearSelection() },
                            onShare = { shareSelected() },
                            onDelete = { requestDelete() },
                            onCreateAlbum = {
                                albumName = ""
                                createAlbumOpen = true
                            },
                            onSelectAll = { viewModel.selectAll(visiblePhotos.map { it.key }) },
                            onInvert = { viewModel.invertSelection(visiblePhotos.map { it.key }) },
                            onHide = { viewModel.hideSelection() },
                            onAddToAlbum = { addToAlbumOpen = true },
                            onFavorite = { viewModel.favoriteSelection() },
                        )
                    }
                    if (visiblePhotos.isEmpty()) {
                        LumaWordmark(
                            subtitle = if (favoritesOnly) "Favorites" else "Library",
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
                        )
                        EmptyLibraryPane(
                            title = when {
                                favoritesOnly -> "No favorites yet"
                                filter == MediaFilter.Videos -> "No videos yet"
                                filter == MediaFilter.Photos -> "No photos yet"
                                searchQuery.isNotBlank() -> "No matches"
                                else -> "Nothing to show"
                            },
                            message = when {
                                favoritesOnly -> "Tap the heart on a photo or video to save it here."
                                searchQuery.isNotBlank() -> "Try a different name or date."
                                filter == MediaFilter.Videos -> "Videos saved on this device will appear here."
                                else -> "When you take or save photos and videos, they’ll appear here."
                            },
                        )
                    } else {
                        PhotoGrid(
                            photos = visiblePhotos,
                            onPhotoClick = { photo ->
                                viewModel.openViewer(photo.key, favoritesOnly = favoritesOnly)
                            },
                            onPhotoLongClick = { photo -> viewModel.enterSelection(photo.key) },
                            title = if (favoritesOnly) "Favorites" else "Library",
                            showWordmark = true,
                            state = gridState,
                            gridMinSize = gridSize.minDp.dp,
                            selectedKeys = selectedKeys,
                            selectionMode = selectionMode,
                            favoritedKeys = favorites,
                            dateZoom = dateZoom,
                            onDateZoomChange = viewModel::setDateZoom,
                            pinchEnabled = pinchDateZoom,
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
                                        context.startActivity(Intent.createChooser(intent, "Share"))
                                    }
                                    PhotoAction.Details -> viewModel.openViewer(photo.key, favoritesOnly = favoritesOnly)
                                    PhotoAction.Edit -> viewModel.openEditor(photo)
                                    PhotoAction.Select -> viewModel.enterSelection(photo.key)
                                    PhotoAction.AddToAlbum -> {
                                        viewModel.enterSelection(photo.key)
                                        addToAlbumOpen = true
                                    }
                                    PhotoAction.Hide -> viewModel.toggleHidden(photo.key)
                                    PhotoAction.Delete -> {
                                        viewModel.enterSelection(photo.key)
                                        requestDelete()
                                    }
                                }
                            },
                            header = {
                                Column {
                                    ToolbarRow(
                                        favoritesOnly = favoritesOnly,
                                        filter = filter,
                                        dateZoom = dateZoom,
                                        searchOpen = searchOpen,
                                        onFilterChange = {
                                            haptics.tick()
                                            viewModel.setFilter(it)
                                        },
                                        onCycleDateZoom = {
                                            haptics.tick()
                                            val next = when (dateZoom) {
                                                DateZoom.Days -> DateZoom.Months
                                                DateZoom.Months -> DateZoom.Years
                                                DateZoom.Years -> DateZoom.Days
                                            }
                                            viewModel.setDateZoom(next)
                                        },
                                        onToggleSearch = {
                                            haptics.tick()
                                            searchOpen = !searchOpen
                                            if (!searchOpen) {
                                                viewModel.setSearchQuery("")
                                                focus.clearFocus()
                                            }
                                        },
                                    )
                                    AnimatedVisibility(
                                        visible = searchOpen,
                                        enter = expandVertically(MotionTokens.gentleSpring()) +
                                            fadeIn(MotionTokens.fastEffectsSpec()),
                                        exit = shrinkVertically(MotionTokens.gentleSpring()) +
                                            fadeOut(MotionTokens.fastEffectsSpec()),
                                    ) {
                                        LiquidGlassSurface(
                                            shape = ShapeExtraLarge,
                                            shadowElevation = 6.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 6.dp),
                                        ) {
                                            OutlinedTextField(
                                                value = searchQuery,
                                                onValueChange = viewModel::setSearchQuery,
                                                modifier = Modifier.fillMaxWidth(),
                                                placeholder = { Text("Search name or date") },
                                                singleLine = true,
                                                shape = ShapeExtraLarge,
                                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                                keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                                                trailingIcon = {
                                                    if (searchQuery.isNotEmpty()) {
                                                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                                            Icon(Icons.Outlined.Close, contentDescription = "Clear")
                                                        }
                                                    }
                                                },
                                            )
                                        }
                                    }
                                    if (permissionStatus == MediaPermissionStatus.Partial) {
                                        LimitedAccessBanner(onManage = onManageLimitedAccess)
                                    }
                                }
                            },
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun ToolbarRow(
    favoritesOnly: Boolean,
    filter: MediaFilter,
    dateZoom: DateZoom,
    searchOpen: Boolean,
    onFilterChange: (MediaFilter) -> Unit,
    onCycleDateZoom: () -> Unit,
    onToggleSearch: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!favoritesOnly) {
            MediaFilter.entries.forEach { option ->
                val selected = filter == option
                LiquidGlassPill(
                    selected = selected,
                    onClick = { onFilterChange(option) },
                ) {
                    Text(
                        text = when (option) {
                            MediaFilter.All -> "All"
                            MediaFilter.Photos -> "Photos"
                            MediaFilter.Videos -> "Videos"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        LiquidGlassPill(
            onClick = onCycleDateZoom,
        ) {
            AnimatedContent(
                targetState = dateZoom,
                transitionSpec = { fadeIn(MotionTokens.fastEffectsSpec()) togetherWith fadeOut(MotionTokens.fastEffectsSpec()) },
                label = "date-zoom-label",
            ) { zoom ->
                Text(
                    text = when (zoom) {
                        DateZoom.Days -> "Days"
                        DateZoom.Months -> "Months"
                        DateZoom.Years -> "Years"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        LiquidGlassPill(
            selected = searchOpen,
            onClick = onToggleSearch,
        ) {
            Icon(
                imageVector = if (searchOpen) Icons.Outlined.Close else Icons.Outlined.Search,
                contentDescription = "Search",
                tint = if (searchOpen) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Composable
private fun SelectionBar(
    count: Int,
    onClose: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onCreateAlbum: () -> Unit = {},
    onSelectAll: () -> Unit = {},
    onInvert: () -> Unit = {},
    onHide: () -> Unit = {},
    onAddToAlbum: () -> Unit = {},
    onFavorite: () -> Unit = {},
) {
    LiquidGlassSurface(
        shape = ShapeExtraLarge,
        shadowElevation = 10.dp,
        accentHighlight = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Cancel")
            }
            Text(
                text = "$count selected",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            var more by remember { mutableStateOf(false) }
            Box {
                IconButton(onClick = { more = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = "More")
                }
                DropdownMenu(expanded = more, onDismissRequest = { more = false }) {
                    DropdownMenuItem(text = { Text("Select all") }, onClick = { more = false; onSelectAll() })
                    DropdownMenuItem(text = { Text("Invert") }, onClick = { more = false; onInvert() })
                    DropdownMenuItem(text = { Text("Hide") }, onClick = { more = false; onHide() })
                    DropdownMenuItem(text = { Text("Add to album") }, onClick = { more = false; onAddToAlbum() })
                    DropdownMenuItem(text = { Text("Favorite") }, onClick = { more = false; onFavorite() })
                    DropdownMenuItem(text = { Text("New album") }, onClick = { more = false; onCreateAlbum() })
                }
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Outlined.Share, contentDescription = "Share")
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.Delete, contentDescription = "Delete")
            }
        }
    }
}

/* unused filters removed for a cleaner library */

@Composable
private fun UnusedFilterRemoved(
    filter: MediaFilter,
    onFilterChange: (MediaFilter) -> Unit,
) {
    Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        MediaFilter.entries.forEach { option ->
            val selected = filter == option
            FilterChip(
                selected = selected,
                onClick = { onFilterChange(option) },
                label = {
                    AnimatedContent(
                        targetState = option,
                        transitionSpec = { fadeIn(lumaSpring()) togetherWith fadeOut(lumaSpring()) },
                        label = "chip-label",
                    ) {
                        Text(
                            text = when (it) {
                                MediaFilter.All -> "All"
                                MediaFilter.Photos -> "Photos"
                                MediaFilter.Videos -> "Videos"
                            },
                        )
                    }
                },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.onSurface,
                    selectedLabelColor = MaterialTheme.colorScheme.surface,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        }
    }
}

@Composable
private fun DateZoomRow(
    dateZoom: DateZoom,
    onChange: (DateZoom) -> Unit,
) {
    Row(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DateZoom.entries.forEach { option ->
            val selected = dateZoom == option
            FilterChip(
                selected = selected,
                onClick = { onChange(option) },
                label = {
                    Text(
                        text = when (option) {
                            DateZoom.Years -> "Years"
                            DateZoom.Months -> "Months"
                            DateZoom.Days -> "Days"
                        },
                    )
                },
                shape = CircleShape,
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    labelColor = MaterialTheme.colorScheme.onSurface,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.outlineVariant,
                    selectedBorderColor = MaterialTheme.colorScheme.primary,
                ),
            )
        }
    }
}
