package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.WallCraftViewModel
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.theme.WallCraftTheme

// Keep internal route hash codes (of "android-app://androidx.navigation/<route>") <= 0x00FFFFFF
// so Navigation's NavDestination.getDisplayName never passes a synthetic ID to Resources.getResourceName.
private const val ROUTE_EXPLORE = "explore_home"
private const val ROUTE_STUDIO = "studio"
private const val ROUTE_SAVED = "saved"
private const val ROUTE_PREVIEW_PREFIX = "detail/"
private const val ROUTE_PREVIEW = "${ROUTE_PREVIEW_PREFIX}{wallpaperId}"

private fun previewRoute(wallpaperId: String): String = "$ROUTE_PREVIEW_PREFIX$wallpaperId"

private data class TopDestination(
    val route: String,
    val testTagKey: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopDestinations = listOf(
    TopDestination(
        route = ROUTE_EXPLORE,
        testTagKey = "explore",
        labelRes = R.string.nav_explore,
        selectedIcon = Icons.Rounded.Explore,
        unselectedIcon = Icons.Outlined.Explore
    ),
    TopDestination(
        route = ROUTE_STUDIO,
        testTagKey = "studio",
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    ),
    TopDestination(
        route = ROUTE_SAVED,
        testTagKey = "saved",
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Rounded.CollectionsBookmark,
        unselectedIcon = Icons.Outlined.CollectionsBookmark
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WallCraftTheme {
                WallCraftApp()
            }
        }
    }
}

@Composable
fun WallCraftApp(
    viewModel: WallCraftViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val filteredExplore by viewModel.filteredExploreWallpapers.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val userWallpapers by viewModel.userWallpapers.collectAsStateWithLifecycle()
    val favoriteWallpapers by viewModel.favoriteWallpapers.collectAsStateWithLifecycle()
    val allWallpapers by viewModel.allWallpapers.collectAsStateWithLifecycle()
    val studioConfig by viewModel.studioConfig.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importGalleryPhoto(uri) { imported ->
                navController.navigate(previewRoute(imported.id))
            }
        }
    }

    fun launchGalleryPicker() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_EXPLORE) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isPreviewScreen = currentRoute?.startsWith(ROUTE_PREVIEW_PREFIX) == true

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 680.dp && !isPreviewScreen

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = if (isPreviewScreen) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isPreviewScreen && !useNavigationRail) {
                    NavigationBar {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.testTagKey}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail {
                        TopDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.testTagKey}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_EXPLORE,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_EXPLORE) {
                        ExploreScreen(
                            wallpapers = filteredExplore,
                            selectedCategory = selectedCategory,
                            onSelectCategory = viewModel::selectCategory,
                            onPickGalleryPhoto = ::launchGalleryPicker,
                            onOpenStudio = { navigateTopLevel(ROUTE_STUDIO) },
                            onWallpaperClick = { item ->
                                navController.navigate(previewRoute(item.id))
                            },
                            onToggleFavorite = viewModel::toggleFavorite
                        )
                    }

                    composable(ROUTE_STUDIO) {
                        StudioScreen(
                            config = studioConfig,
                            isBusy = isBusy,
                            onUpdateConfig = viewModel::updateStudioConfig,
                            onSaveOnly = {
                                viewModel.saveStudioWallpaper(openAfterSave = false)
                            },
                            onSaveAndPreview = {
                                viewModel.saveStudioWallpaper(openAfterSave = true) { item ->
                                    navController.navigate(previewRoute(item.id))
                                }
                            }
                        )
                    }

                    composable(ROUTE_SAVED) {
                        SavedScreen(
                            userWallpapers = userWallpapers,
                            favoriteWallpapers = favoriteWallpapers,
                            onPickGalleryPhoto = ::launchGalleryPicker,
                            onOpenStudio = { navigateTopLevel(ROUTE_STUDIO) },
                            onWallpaperClick = { item ->
                                navController.navigate(previewRoute(item.id))
                            },
                            onToggleFavorite = viewModel::toggleFavorite,
                            onDeleteUserWallpaper = viewModel::deleteUserWallpaper
                        )
                    }

                    composable(
                        route = ROUTE_PREVIEW,
                        arguments = listOf(navArgument("wallpaperId") { type = NavType.StringType })
                    ) { entry ->
                        val wallpaperId = entry.arguments?.getString("wallpaperId") ?: ""
                        val item = allWallpapers.firstOrNull { it.id == wallpaperId }
                        if (item != null) {
                            PreviewScreen(
                                item = item,
                                isBusy = isBusy,
                                onBack = { navController.popBackStack() },
                                onToggleFavorite = { viewModel.toggleFavorite(item.id) },
                                onApplyWallpaper = { params, target ->
                                    viewModel.applyWallpaper(item, params, target)
                                },
                                onSaveToPhotos = { params ->
                                    viewModel.saveWallpaperToPhotos(item, params)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
