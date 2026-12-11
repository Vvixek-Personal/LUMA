package com.agon.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.agon.app.ui.components.DockTab
import com.agon.app.ui.components.FloatingGalleryBackground
import com.agon.app.ui.components.LocalHapticsEnabled
import com.agon.app.ui.components.LumaDock
import com.agon.app.ui.components.PermissionsFlow
import com.agon.app.ui.motion.MotionTokens
import com.agon.app.ui.screens.AlbumDetailScreen
import com.agon.app.ui.screens.AlbumsScreen
import com.agon.app.ui.screens.PhotoEditorScreen
import com.agon.app.ui.screens.PhotoViewerScreen
import com.agon.app.ui.screens.PhotosScreen
import com.agon.app.ui.screens.ReelsPlayerScreen
import com.agon.app.ui.screens.SettingsScreen
import com.agon.app.ui.theme.AgonAppTheme
import com.agon.app.ui.theme.LumaStudioTheme
import com.agon.app.viewmodel.GalleryViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val viewModel: GalleryViewModel = viewModel()
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val colorPreset by viewModel.colorPreset.collectAsStateWithLifecycle()
            val amoledBlack by viewModel.amoledBlack.collectAsStateWithLifecycle()
            val standardMotion by viewModel.standardMotion.collectAsStateWithLifecycle()
            val haptics by viewModel.hapticsEnabled.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
                ThemeMode.System -> isSystemInDarkTheme()
            }
            AgonAppTheme(
                darkTheme = darkTheme,
                colorPresetName = colorPreset,
                useAmoledBlack = amoledBlack,
                standardMotion = standardMotion,
            ) {
                CompositionLocalProvider(LocalHapticsEnabled provides haptics) {
                    LumaApp(viewModel)
                }
            }
        }
    }
}

private fun tabIndexForRoute(route: String?): Int {
    return DockTab.entries.indexOfFirst { route?.startsWith(it.route) == true }.coerceAtLeast(0)
}

@Composable
fun LumaApp(viewModel: GalleryViewModel = viewModel()) {
    val permission = rememberMediaPermissionState()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val colorPreset by viewModel.colorPreset.collectAsStateWithLifecycle()
    val amoledBlack by viewModel.amoledBlack.collectAsStateWithLifecycle()

    LaunchedEffect(permission.status) {
        if (permission.status.hasAccess()) {
            viewModel.startObserving()
        } else {
            viewModel.stopObserving()
        }
    }

    if (!permission.status.hasAccess()) {
        PermissionsFlow(
            permanentlyDenied = permission.showSettingsHint,
            themeMode = themeMode,
            colorPreset = colorPreset,
            amoledBlack = amoledBlack,
            onThemeModeChange = viewModel::setThemeMode,
            onColorPresetChange = viewModel::setColorPreset,
            onAmoledChange = viewModel::setAmoledBlack,
            onGrant = permission.request,
            onOpenSettings = permission.openSettings,
        )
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

    val tabEnter: (Boolean) -> androidx.compose.animation.EnterTransition = { forward ->
        val offsetPct = 0.12f
        slideInHorizontally(MotionTokens.snappySpring()) { width ->
            if (forward) (width * offsetPct).toInt() else -(width * offsetPct).toInt()
        } + scaleIn(initialScale = 0.98f, animationSpec = MotionTokens.snappySpring()) +
            fadeIn(MotionTokens.fastEffectsSpec())
    }
    val tabExit: (Boolean) -> androidx.compose.animation.ExitTransition = { forward ->
        val offsetPct = 0.12f
        slideOutHorizontally(MotionTokens.snappySpring()) { width ->
            if (forward) -(width * offsetPct).toInt() else (width * offsetPct).toInt()
        } + scaleOut(targetScale = 0.98f, animationSpec = MotionTokens.snappySpring()) +
            fadeOut(MotionTokens.fastEffectsSpec())
    }

    Box(modifier = Modifier.fillMaxSize()) {
        FloatingGalleryBackground(intensity = 0.36f)

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = "photos",
                modifier = Modifier.padding(innerPadding),
                enterTransition = {
                    val fromIdx = tabIndexForRoute(initialState.destination.route)
                    val toIdx = tabIndexForRoute(targetState.destination.route)
                    if (initialState.destination.route?.startsWith("album/") == true ||
                        targetState.destination.route?.startsWith("album/") == true
                    ) {
                        slideInHorizontally(
                            tween(MotionTokens.Durations.Long, easing = MotionTokens.EmphasizedEasing),
                        ) { (it * 0.25f).toInt() } +
                            scaleIn(
                                initialScale = 0.94f,
                                animationSpec = tween(MotionTokens.Durations.Long, easing = MotionTokens.EmphasizedDecelerateEasing),
                            ) +
                            fadeIn(
                                tween(MotionTokens.Durations.Medium, easing = MotionTokens.EmphasizedDecelerateEasing),
                            )
                    } else {
                        tabEnter(toIdx >= fromIdx)
                    }
                },
                exitTransition = {
                    val fromIdx = tabIndexForRoute(initialState.destination.route)
                    val toIdx = tabIndexForRoute(targetState.destination.route)
                    if (targetState.destination.route?.startsWith("album/") == true) {
                        slideOutHorizontally(
                            tween(MotionTokens.Durations.Long, easing = MotionTokens.EmphasizedEasing),
                        ) { -(it * 0.12f).toInt() } +
                            scaleOut(targetScale = 0.96f, animationSpec = MotionTokens.sharedElementSpring()) +
                            fadeOut(tween(MotionTokens.Durations.Short))
                    } else {
                        tabExit(toIdx >= fromIdx)
                    }
                },
                popEnterTransition = {
                    if (initialState.destination.route?.startsWith("album/") == true) {
                        slideInHorizontally(
                            tween(MotionTokens.Durations.Long, easing = MotionTokens.EmphasizedEasing),
                        ) { -(it * 0.12f).toInt() } +
                            scaleIn(initialScale = 0.96f, animationSpec = MotionTokens.sharedElementSpring()) +
                            fadeIn(tween(MotionTokens.Durations.Medium, easing = MotionTokens.EmphasizedDecelerateEasing))
                    } else {
                        val fromIdx = tabIndexForRoute(initialState.destination.route)
                        val toIdx = tabIndexForRoute(targetState.destination.route)
                        tabEnter(toIdx >= fromIdx)
                    }
                },
                popExitTransition = {
                    if (initialState.destination.route?.startsWith("album/") == true) {
                        slideOutHorizontally(
                            tween(MotionTokens.Durations.Long, easing = MotionTokens.EmphasizedEasing),
                        ) { (it * 0.25f).toInt() } +
                            scaleOut(targetScale = 0.92f, animationSpec = MotionTokens.sharedElementSpring()) +
                            fadeOut(tween(MotionTokens.Durations.Short))
                    } else {
                        val fromIdx = tabIndexForRoute(initialState.destination.route)
                        val toIdx = tabIndexForRoute(targetState.destination.route)
                        tabExit(toIdx >= fromIdx)
                    }
                },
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

        AnimatedVisibility(
            visible = showDock,
            enter = fadeIn(MotionTokens.fastEffectsSpec()) +
                scaleIn(initialScale = 0.92f, animationSpec = MotionTokens.snappySpring()),
            exit = fadeOut(MotionTokens.fastEffectsSpec()) +
                scaleOut(targetScale = 0.92f, animationSpec = MotionTokens.fastEffectsSpec()),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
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
            )
        }

        AnimatedVisibility(
            visible = viewerSession != null,
            enter = fadeIn(MotionTokens.fastEffectsSpec()) +
                scaleIn(initialScale = 0.93f, animationSpec = MotionTokens.sharedElementSpring()),
            exit = fadeOut(tween(180)) +
                scaleOut(targetScale = 0.94f, animationSpec = MotionTokens.sharedElementSpring()),
        ) {
            viewerSession?.let { session ->
                LumaStudioTheme {
                    PhotoViewerScreen(
                        session = session,
                        viewModel = viewModel,
                        onBack = { viewModel.closeViewer() },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = reelsSession != null,
            enter = fadeIn(MotionTokens.fastEffectsSpec()) +
                scaleIn(initialScale = 0.94f, animationSpec = MotionTokens.sharedElementSpring()),
            exit = fadeOut(tween(180)) +
                scaleOut(targetScale = 0.94f, animationSpec = MotionTokens.sharedElementSpring()),
        ) {
            reelsSession?.let { session ->
                LumaStudioTheme {
                    ReelsPlayerScreen(
                        session = session,
                        viewModel = viewModel,
                        onBack = { viewModel.closeReels() },
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = editorPhoto != null,
            enter = fadeIn(MotionTokens.fastEffectsSpec()) +
                scaleIn(initialScale = 0.94f, animationSpec = MotionTokens.sharedElementSpring()),
            exit = fadeOut(tween(180)) +
                scaleOut(targetScale = 0.94f, animationSpec = MotionTokens.sharedElementSpring()),
        ) {
            editorPhoto?.let { photo ->
                LumaStudioTheme {
                    PhotoEditorScreen(
                        photo = photo,
                        onClose = { viewModel.closeEditor() },
                        onSaved = { viewModel.refresh() },
                    )
                }
            }
        }
    }
}
