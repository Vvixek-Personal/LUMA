package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PhotoAlbum
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.ErrorLibraryView
import com.example.ui.components.LoadingLibraryView
import com.example.ui.components.PermissionPromptView
import com.example.ui.gallery.GalleryUiState
import com.example.ui.gallery.GalleryViewModel
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.AlbumsScreen
import com.example.ui.screens.PhotoViewerScreen
import com.example.ui.screens.PhotosScreen
import com.example.ui.theme.LumaTheme
import com.example.util.MediaPermissions

private object LumaRoutes {
    const val PHOTOS = "photos"
    const val ALBUMS = "albums"
    const val ALBUM_DETAIL = "album/{bucketId}"
    const val VIEWER = "viewer/{source}/{bucketId}/{photoId}"

    fun albumDetail(bucketId: Long): String = "album/$bucketId"
    fun viewer(source: String, bucketId: Long, photoId: Long): String =
        "viewer/$source/$bucketId/$photoId"
}

private enum class TopLevelTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    PHOTOS(
        route = LumaRoutes.PHOTOS,
        labelRes = R.string.nav_photos,
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        testTag = "nav_tab_photos"
    ),
    ALBUMS(
        route = LumaRoutes.ALBUMS,
        labelRes = R.string.nav_albums,
        selectedIcon = Icons.Filled.PhotoAlbum,
        unselectedIcon = Icons.Outlined.PhotoAlbum,
        testTag = "nav_tab_albums"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val isDark = isSystemInDarkTheme()
            LumaTheme(darkTheme = isDark) {
                LumaApp(isDarkTheme = isDark)
            }
        }
    }
}

@Composable
fun LumaApp(isDarkTheme: Boolean) {
    val context = LocalContext.current
    val viewModel: GalleryViewModel = viewModel(factory = GalleryViewModel.Factory(context))
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.onPermissionRequestFinished(context)
    }

    LaunchedEffect(Unit) {
        viewModel.syncPermissionAndLoad(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.syncPermissionAndLoad(context)
    }

    val requestMediaAccess = {
        permissionLauncher.launch(MediaPermissions.requiredPermissions())
    }

    val openSettings = {
        context.startActivity(MediaPermissions.createAppSettingsIntent(context))
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        when (val state = uiState) {
            is GalleryUiState.PermissionRequired -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    PermissionPromptView(
                        wasDenied = state.wasDenied,
                        onGrantClick = requestMediaAccess,
                        onOpenSettingsClick = openSettings
                    )
                }
            }

            is GalleryUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    LoadingLibraryView()
                }
            }

            is GalleryUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    ErrorLibraryView(
                        message = state.message,
                        onRetry = { viewModel.retry(context) }
                    )
                }
            }

            is GalleryUiState.Loaded -> {
                GalleryNavigationShell(
                    state = state,
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onManageLimitedAccess = requestMediaAccess
                )
            }
        }
    }
}

@Composable
private fun GalleryNavigationShell(
    state: GalleryUiState.Loaded,
    viewModel: GalleryViewModel,
    isDarkTheme: Boolean,
    onManageLimitedAccess: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showTopLevelNav = currentRoute == LumaRoutes.PHOTOS || currentRoute == LumaRoutes.ALBUMS

    val navigateToTab: (TopLevelTab) -> Unit = { tab ->
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (currentRoute == LumaRoutes.VIEWER) {
                WindowInsets(0, 0, 0, 0)
            } else {
                WindowInsets.safeDrawing
            },
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    LumaBottomBar(
                        currentRoute = currentRoute,
                        onTabSelect = navigateToTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    LumaNavigationRail(
                        currentRoute = currentRoute,
                        onTabSelect = navigateToTab
                    )
                }

                NavHost(
                    navController = navController,
                    startDestination = LumaRoutes.PHOTOS,
                    modifier = Modifier.weight(1f),
                    enterTransition = { fadeIn() },
                    exitTransition = { fadeOut() },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { fadeOut() }
                ) {
                    composable(LumaRoutes.PHOTOS) {
                        PhotosScreen(
                            sections = state.sections,
                            totalPhotoCount = state.photos.size,
                            accessStatus = state.accessStatus,
                            onPhotoClick = { photo ->
                                navController.navigate(
                                    LumaRoutes.viewer(
                                        source = "all",
                                        bucketId = 0L,
                                        photoId = photo.id
                                    )
                                )
                            },
                            onManageLimitedAccess = onManageLimitedAccess,
                            onRefresh = { viewModel.refresh() }
                        )
                    }

                    composable(LumaRoutes.ALBUMS) {
                        AlbumsScreen(
                            albums = state.albums,
                            accessStatus = state.accessStatus,
                            onAlbumClick = { album ->
                                navController.navigate(LumaRoutes.albumDetail(album.bucketId))
                            },
                            onManageLimitedAccess = onManageLimitedAccess,
                            onRefresh = { viewModel.refresh() }
                        )
                    }

                    composable(
                        route = LumaRoutes.ALBUM_DETAIL,
                        arguments = listOf(navArgument("bucketId") { type = NavType.LongType })
                    ) { entry ->
                        val bucketId = entry.arguments?.getLong("bucketId") ?: 0L
                        val album = viewModel.albumForId(bucketId)
                        val albumSections = viewModel.sectionsForAlbum(bucketId)
                        val count = albumSections.sumOf { it.photos.size }

                        AlbumDetailScreen(
                            albumName = album?.name ?: stringResource(R.string.unknown_album),
                            photoCount = count,
                            sections = albumSections,
                            onBackClick = { navController.popBackStack() },
                            onPhotoClick = { photo ->
                                navController.navigate(
                                    LumaRoutes.viewer(
                                        source = "album",
                                        bucketId = bucketId,
                                        photoId = photo.id
                                    )
                                )
                            }
                        )
                    }

                    composable(
                        route = LumaRoutes.VIEWER,
                        arguments = listOf(
                            navArgument("source") { type = NavType.StringType },
                            navArgument("bucketId") { type = NavType.LongType },
                            navArgument("photoId") { type = NavType.LongType }
                        )
                    ) { entry ->
                        val source = entry.arguments?.getString("source") ?: "all"
                        val bucketId = entry.arguments?.getLong("bucketId") ?: 0L
                        val photoId = entry.arguments?.getLong("photoId") ?: 0L
                        val viewerPhotos = if (source == "album") {
                            viewModel.photosForAlbum(bucketId)
                        } else {
                            state.photos
                        }

                        PhotoViewerScreen(
                            photos = viewerPhotos,
                            initialPhotoId = photoId,
                            isAppDarkTheme = isDarkTheme,
                            onBackClick = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LumaBottomBar(
    currentRoute: String?,
    onTabSelect: (TopLevelTab) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        TopLevelTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = { onTabSelect(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
private fun LumaNavigationRail(
    currentRoute: String?,
    onTabSelect: (TopLevelTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxHeight()
    ) {
        Spacer(modifier = Modifier.weight(0.15f))
        TopLevelTab.entries.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationRailItem(
                selected = selected,
                onClick = { onTabSelect(tab) },
                modifier = Modifier.testTag(tab.testTag),
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.onBackground,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}
