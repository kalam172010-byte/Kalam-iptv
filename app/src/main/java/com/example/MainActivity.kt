package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.KalamDatabase
import com.example.data.preferences.AppPreferences
import com.example.data.repository.IptvRepository
import com.example.data.repository.LocalMediaRepository
import com.example.ui.navigation.Routes
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.LocalMediaPlayerScreen
import com.example.ui.screens.LocalMediaScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.KalamIptvTheme
import com.example.ui.theme.LocalKalamColors
import com.example.ui.viewmodel.IptvViewModel
import com.example.ui.viewmodel.IptvViewModelFactory
import com.example.ui.viewmodel.LocalMediaViewModel
import com.example.ui.viewmodel.LocalMediaViewModelFactory

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(
        route = Routes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelDestination(
        route = Routes.LIVE_TV,
        labelRes = R.string.nav_live_tv,
        selectedIcon = Icons.Filled.LiveTv,
        unselectedIcon = Icons.Outlined.LiveTv,
        testTag = "nav_live_tv"
    ),
    TopLevelDestination(
        route = Routes.LOCAL_MEDIA,
        labelRes = R.string.nav_local_media,
        selectedIcon = Icons.Filled.PermMedia,
        unselectedIcon = Icons.Outlined.PermMedia,
        testTag = "nav_local_media"
    ),
    TopLevelDestination(
        route = Routes.FAVORITES,
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_favorites"
    ),
    TopLevelDestination(
        route = Routes.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )

        val database = KalamDatabase.getInstance(applicationContext)
        val preferences = AppPreferences(applicationContext)
        val repository = IptvRepository(
            channelDao = database.channelDao(),
            preferences = preferences
        )
        val localMediaRepository = LocalMediaRepository(
            context = applicationContext,
            localMediaDao = database.localMediaDao()
        )
        val factory = IptvViewModelFactory(repository)
        val localMediaFactory = LocalMediaViewModelFactory(localMediaRepository)

        setContent {
            val viewModel: IptvViewModel = viewModel(factory = factory)
            val localMediaViewModel: LocalMediaViewModel = viewModel(factory = localMediaFactory)
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

            KalamIptvTheme(themeMode = themeMode) {
                KalamIptvApp(
                    viewModel = viewModel,
                    localMediaViewModel = localMediaViewModel
                )
            }
        }
    }
}

@Composable
fun KalamIptvApp(
    viewModel: IptvViewModel,
    localMediaViewModel: LocalMediaViewModel
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val kalam = LocalKalamColors.current

    val playlistState by viewModel.playlistState.collectAsStateWithLifecycle()
    val allChannels by viewModel.allChannels.collectAsStateWithLifecycle()
    val filteredLiveChannels by viewModel.filteredLiveChannels.collectAsStateWithLifecycle()
    val featuredChannels by viewModel.featuredChannels.collectAsStateWithLifecycle()
    val recentlyWatched by viewModel.recentlyWatched.collectAsStateWithLifecycle()
    val favoriteChannels by viewModel.favoriteChannels.collectAsStateWithLifecycle()
    val categoryCounts by viewModel.categoryCounts.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedLiveCategory by viewModel.selectedLiveCategory.collectAsStateWithLifecycle()
    val selectedCategoryTab by viewModel.selectedCategoryTab.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val lastSyncedAt by viewModel.lastSyncedAt.collectAsStateWithLifecycle()
    val activeStreamingUrl by viewModel.activeStreamingUrl.collectAsStateWithLifecycle()
    val customStreamTitle by viewModel.customStreamTitle.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val allLocalMedia by localMediaViewModel.allLocalMedia.collectAsStateWithLifecycle()
    val filteredLocalMedia by localMediaViewModel.filteredLocalMedia.collectAsStateWithLifecycle()
    val localSearchQuery by localMediaViewModel.searchQuery.collectAsStateWithLifecycle()
    val localSelectedType by localMediaViewModel.selectedType.collectAsStateWithLifecycle()
    val hasLocalPermission by localMediaViewModel.hasPermission.collectAsStateWithLifecycle()
    val isScanningLocalMedia by localMediaViewModel.isScanning.collectAsStateWithLifecycle()
    val localStatusMessage by localMediaViewModel.statusMessage.collectAsStateWithLifecycle()

    val startupPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) {
        localMediaViewModel.onPermissionResult()
    }
    val promptedOnLaunch = androidx.compose.runtime.saveable.rememberSaveable {
        androidx.compose.runtime.mutableStateOf(false)
    }

    LaunchedEffect(snackbarMessage) {
        val message = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeSnackbarMessage()
    }

    LaunchedEffect(localStatusMessage) {
        val message = localStatusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        localMediaViewModel.consumeStatusMessage()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    // Prompt for File/Media access as soon as the app opens onto Home so all phone files load automatically
    LaunchedEffect(currentRoute, hasLocalPermission) {
        if (currentRoute == Routes.HOME && !hasLocalPermission && !promptedOnLaunch.value) {
            promptedOnLaunch.value = true
            startupPermissionLauncher.launch(LocalMediaRepository.requiredPermissions())
        }
    }

    val showChrome = currentRoute != null &&
        currentRoute != Routes.SPLASH &&
        !currentRoute.startsWith(Routes.PLAYER_BASE) &&
        !currentRoute.startsWith(Routes.LOCAL_PLAYER_BASE)

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openChannelPlayer(channelId: String) {
        navController.navigate(Routes.playerRoute(channelId))
    }

    fun openLocalMediaPlayer(mediaId: String) {
        navController.navigate(Routes.localPlayerRoute(mediaId))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showChrome && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        TopLevelDestinations.forEach { dest ->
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
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = kalam.neonCyan,
                                    selectedTextColor = kalam.neonCyan,
                                    indicatorColor = kalam.neonPurple.copy(alpha = 0.24f),
                                    unselectedIconColor = kalam.subtleText,
                                    unselectedTextColor = kalam.subtleText
                                ),
                                modifier = Modifier.testTag(dest.testTag)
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
                if (showChrome && useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        TopLevelDestinations.forEach { dest ->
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
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = kalam.neonCyan,
                                    selectedTextColor = kalam.neonCyan,
                                    indicatorColor = kalam.neonPurple.copy(alpha = 0.24f),
                                    unselectedIconColor = kalam.subtleText,
                                    unselectedTextColor = kalam.subtleText
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(Color.Transparent)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.SPLASH,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(Routes.SPLASH) {
                            SplashScreen(
                                onFinished = {
                                    navController.navigate(Routes.HOME) {
                                        popUpTo(Routes.SPLASH) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable(Routes.HOME) {
                            HomeScreen(
                                playlistState = playlistState,
                                totalChannelsCount = allChannels.size,
                                localMediaCount = allLocalMedia.size,
                                featuredChannels = featuredChannels,
                                recentlyWatched = recentlyWatched,
                                categoryCounts = categoryCounts,
                                isRefreshing = isRefreshing,
                                onChannelClick = { channel -> openChannelPlayer(channel.id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onCategoryClick = { category ->
                                    viewModel.selectLiveCategory(category)
                                    navigateTopLevel(Routes.LIVE_TV)
                                },
                                onOpenAllCategories = {
                                    navController.navigate(Routes.CATEGORIES)
                                },
                                onOpenLocalMedia = {
                                    navigateTopLevel(Routes.LOCAL_MEDIA)
                                },
                                onOpenLiveTv = {
                                    viewModel.selectLiveCategory(null)
                                    navigateTopLevel(Routes.LIVE_TV)
                                },
                                onRefresh = { viewModel.refreshPlaylist(showFeedback = true) }
                            )
                        }

                        composable(Routes.LIVE_TV) {
                            LiveTvScreen(
                                playlistState = playlistState,
                                channels = filteredLiveChannels,
                                searchQuery = searchQuery,
                                selectedCategory = selectedLiveCategory,
                                isRefreshing = isRefreshing,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onSelectCategory = viewModel::selectLiveCategory,
                                onChannelClick = { channel -> openChannelPlayer(channel.id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRefresh = { viewModel.refreshPlaylist(showFeedback = true) }
                            )
                        }

                        composable(Routes.LOCAL_MEDIA) {
                            LocalMediaScreen(
                                mediaItems = filteredLocalMedia,
                                totalCount = allLocalMedia.size,
                                hasPermission = hasLocalPermission,
                                isScanning = isScanningLocalMedia,
                                searchQuery = localSearchQuery,
                                selectedType = localSelectedType,
                                onSearchQueryChange = localMediaViewModel::updateSearchQuery,
                                onSelectType = localMediaViewModel::selectMediaType,
                                onPermissionResult = localMediaViewModel::onPermissionResult,
                                onRefreshScan = {
                                    localMediaViewModel.refreshDeviceMedia(showFeedback = true)
                                },
                                onMediaClick = { item -> openLocalMediaPlayer(item.id) }
                            )
                        }

                        composable(Routes.CATEGORIES) {
                            CategoriesScreen(
                                playlistState = playlistState,
                                allChannels = allChannels,
                                selectedCategory = selectedCategoryTab,
                                categoryCounts = categoryCounts,
                                onSelectCategory = viewModel::selectCategoryTab,
                                onChannelClick = { channel -> openChannelPlayer(channel.id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRetry = { viewModel.refreshPlaylist(showFeedback = true) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.FAVORITES) {
                            FavoritesScreen(
                                favoriteChannels = favoriteChannels,
                                onChannelClick = { channel -> openChannelPlayer(channel.id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onBrowseLiveTv = { navigateTopLevel(Routes.LIVE_TV) }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                themeMode = themeMode,
                                activeStreamingUrl = activeStreamingUrl,
                                customStreamTitle = customStreamTitle,
                                channelCount = allChannels.size,
                                lastSyncedAt = lastSyncedAt,
                                isRefreshing = isRefreshing,
                                onSelectTheme = viewModel::setThemeMode,
                                onSaveStreamingLink = { url, customTitle ->
                                    viewModel.updateStreamingLink(
                                        url = url,
                                        customTitle = customTitle,
                                        onLoadedSuccess = {
                                            navigateTopLevel(Routes.HOME)
                                        }
                                    )
                                },
                                onResetDefaultTamilPlaylist = {
                                    viewModel.resetToDefaultTamilPlaylist(
                                        onLoadedSuccess = {
                                            navigateTopLevel(Routes.HOME)
                                        }
                                    )
                                },
                                onRefreshPlaylist = { viewModel.refreshPlaylist(showFeedback = true) },
                                onClearHistory = viewModel::clearWatchHistory
                            )
                        }

                        composable(
                            route = Routes.PLAYER_ROUTE,
                            arguments = listOf(
                                navArgument(Routes.PLAYER_ARG_CHANNEL_ID) {
                                    type = NavType.StringType
                                }
                            )
                        ) { entry ->
                            val channelId = entry.arguments
                                ?.getString(Routes.PLAYER_ARG_CHANNEL_ID)
                                .orEmpty()
                            VideoPlayerScreen(
                                initialChannelId = channelId,
                                allChannels = allChannels,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRecordWatched = viewModel::recordChannelWatched,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = Routes.LOCAL_PLAYER_ROUTE,
                            arguments = listOf(
                                navArgument(Routes.LOCAL_PLAYER_ARG_ID) {
                                    type = NavType.StringType
                                }
                            )
                        ) { entry ->
                            val mediaId = entry.arguments
                                ?.getString(Routes.LOCAL_PLAYER_ARG_ID)
                                .orEmpty()
                            LocalMediaPlayerScreen(
                                initialMediaId = mediaId,
                                allMediaItems = allLocalMedia,
                                onRecordPlayed = localMediaViewModel::recordPlayed,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
