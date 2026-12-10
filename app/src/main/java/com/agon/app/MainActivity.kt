package com.agon.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut

import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.agon.app.data.ThemeMode
import com.agon.app.data.hasAccess
import com.agon.app.data.rememberMediaPermissionState
import com.agon.app.ui.components.LocalHapticsEnabled
import com.agon.app.ui.components.LumaDock
import com.agon.app.ui.components.PermissionPane
import com.agon.app.ui.screens.AlbumDetailScreen
import com.agon.app.ui.screens.AlbumsScreen
import com.agon.app.ui.screens.PhotoEditorScreen
import com.agon.app.ui.screens.PhotoViewerScreen
import com.agon.app.ui.screens.PhotosScreen
import com.agon.app.ui.screens.ReelsPlayerScreen
import com.agon.app.ui.screens.SettingsScreen
import com.agon.app.ui.theme.AgonAppTheme
import com.agon.app.viewmodel.GalleryViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: GalleryViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val haptics by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
                ThemeMode.System -> isSystemInDarkTheme()
            }
            AgonAppTheme(darkTheme = darkTheme) {
                CompositionLocalProvider(LocalHapticsEnabled provides haptics) {
                    LumaApp(viewModel)
                }
            }
        }
    }
}

@Composable
fun LumaApp(viewModel: GalleryViewModel = viewModel()) {
    val permission = rememberMediaPermissionState()

    LaunchedEffect(permission.status) {
        if (permission.status.hasAccess()) {
            viewModel.startObserving()
        } else {
            viewModel.stopObserving()
        }
    }

    if (!permission.status.hasAccess()) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            PermissionPane(
                permanentlyDenied = permission.showSettingsHint,
                onGrant = permission.request,
                onOpenSettings = permission.openSettings,
                modifier = Modifier.padding(innerPadding),
            )
        }
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route.orEmpty()
    val viewerSession by viewModel.viewer.collectAsStateWithLifecycle()
    val reelsSession by viewModel.reelsSession.collectAsStateWithLifecycle()
    val editorPhoto by viewModel.editorPhoto.collectAsStateWithLifecycle()
    val selectionMode by viewModel.selectionMode.collectAsStateWithLifecycle()
    val showDock = viewerSession == null &&
        reelsSession == null &&
        editorPhoto == null &&
        !selectionMode &&
        (currentRoute == "photos" || currentRoute == "albums" || currentRoute == "favorites" || currentRoute == "settings")

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "photos",
                modifier = Modifier.padding(innerPadding),
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                composable("photos") {
                    PhotosScreen(
                        viewModel = viewModel,
                        permissionStatus = permission.status,
                        onManageLimitedAccess = permission.request,
                        onOpenSettings = { navController.navigate("settings") },
                    )
                }
                composable("albums") {
                    AlbumsScreen(
                        viewModel = viewModel,
                        permissionStatus = permission.status,
                        onManageLimitedAccess = permission.request,
                        onAlbumClick = { album ->
                            navController.navigate("album/${Uri.encode(album.id)}")
                        },
                    )
                }
                composable("favorites") {
                    PhotosScreen(
                        viewModel = viewModel,
                        permissionStatus = permission.status,
                        onManageLimitedAccess = permission.request,
                        favoritesOnly = true,
                        onOpenSettings = { navController.navigate("settings") },
                    )
                }
                composable("settings") {
                    SettingsScreen(viewModel = viewModel)
                }
                composable(
                    route = "album/{albumId}",
                    arguments = listOf(navArgument("albumId") { type = NavType.StringType }),
                ) { entry ->
                    val albumId = entry.arguments?.getString("albumId").orEmpty()
                    AlbumDetailScreen(
                        albumId = albumId,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() },
                        onPhotoClick = { photo ->
                            if (albumId == "s:reels" && photo.isReel()) {
                                viewModel.openReelsAt(photo.key)
                            } else {
                                viewModel.openViewer(photo.key, albumId)
                            }
                        },
                    )
                }
            }
        }

        if (showDock) {
            LumaDock(
                currentRoute = currentRoute,
                onTabSelected = { tab ->
                    if (currentRoute != tab.route) {
                        viewModel.clearSelection()
                    }
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = false
                        }
                        launchSingleTop = true
                        restoreState = false
                    }
                },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }

        viewerSession?.let { session ->
            PhotoViewerScreen(
                session = session,
                viewModel = viewModel,
                onBack = { viewModel.closeViewer() },
            )
        }

        reelsSession?.let { session ->
            ReelsPlayerScreen(
                session = session,
                viewModel = viewModel,
                onBack = { viewModel.closeReels() },
            )
        }

        editorPhoto?.let { photo ->
            PhotoEditorScreen(
                photo = photo,
                onClose = { viewModel.closeEditor() },
                onSaved = { viewModel.refresh() },
            )
        }
    }
}
