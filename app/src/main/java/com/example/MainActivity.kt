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
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LiveTv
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
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.local.KalamDatabase
import com.example.data.preferences.AppPreferences
import com.example.data.repository.IptvRepository
import com.example.ui.navigation.CategoriesRoute
import com.example.ui.navigation.FavoritesRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LiveTvRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SplashRoute
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.FavoritesScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveTvScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.KalamIptvTheme
import com.example.ui.theme.LocalKalamColors
import com.example.ui.viewmodel.IptvViewModel
import com.example.ui.viewmodel.IptvViewModelFactory
import kotlin.reflect.KClass

private data class TopLevelDestination(
    val route: Any,
    val routeClass: KClass<*>,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TopLevelDestinations = listOf(
    TopLevelDestination(
        route = HomeRoute,
        routeClass = HomeRoute::class,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    TopLevelDestination(
        route = LiveTvRoute,
        routeClass = LiveTvRoute::class,
        labelRes = R.string.nav_live_tv,
        selectedIcon = Icons.Filled.LiveTv,
        unselectedIcon = Icons.Outlined.LiveTv,
        testTag = "nav_live_tv"
    ),
    TopLevelDestination(
        route = CategoriesRoute,
        routeClass = CategoriesRoute::class,
        labelRes = R.string.nav_categories,
        selectedIcon = Icons.Filled.Category,
        unselectedIcon = Icons.Outlined.Category,
        testTag = "nav_categories"
    ),
    TopLevelDestination(
        route = FavoritesRoute,
        routeClass = FavoritesRoute::class,
        labelRes = R.string.nav_favorites,
        selectedIcon = Icons.Filled.Favorite,
        unselectedIcon = Icons.Outlined.FavoriteBorder,
        testTag = "nav_favorites"
    ),
    TopLevelDestination(
        route = SettingsRoute,
        routeClass = SettingsRoute::class,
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
        val factory = IptvViewModelFactory(repository)

        setContent {
            val viewModel: IptvViewModel = viewModel(factory = factory)
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()

            KalamIptvTheme(themeMode = themeMode) {
                KalamIptvApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun KalamIptvApp(viewModel: IptvViewModel) {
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

    LaunchedEffect(snackbarMessage) {
        val message = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeSnackbarMessage()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val showChrome = currentDestination != null &&
        !currentDestination.hasRoute(SplashRoute::class) &&
        !currentDestination.hasRoute(PlayerRoute::class)

    fun navigateTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openChannelPlayer(channelId: String) {
        navController.navigate(PlayerRoute(channelId = channelId))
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
                            val selected = currentDestination?.hasRoute(dest.routeClass) == true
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
                            val selected = currentDestination?.hasRoute(dest.routeClass) == true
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
                        startDestination = SplashRoute,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable<SplashRoute> {
                            SplashScreen(
                                onFinished = {
                                    navController.navigate(HomeRoute) {
                                        popUpTo(SplashRoute) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }

                        composable<HomeRoute> {
                            HomeScreen(
                                playlistState = playlistState,
                                totalChannelsCount = allChannels.size,
                                featuredChannels = featuredChannels,
                                recentlyWatched = recentlyWatched,
                                categoryCounts = categoryCounts,
                                isRefreshing = isRefreshing,
                                onChannelClick = { channel -> openChannelPlayer(channel.id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onCategoryClick = { category ->
                                    viewModel.selectLiveCategory(category)
                                    navigateTopLevel(LiveTvRoute)
                                },
                                onOpenLiveTv = {
                                    viewModel.selectLiveCategory(null)
                                    navigateTopLevel(LiveTvRoute)
                                },
                                onRefresh = { viewModel.refreshPlaylist(showFeedback = true) }
                            )
                        }

                        composable<LiveTvRoute> {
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

                        composable<CategoriesRoute> {
                            CategoriesScreen(
                                playlistState = playlistState,
                                allChannels = allChannels,
                                selectedCategory = selectedCategoryTab,
                                categoryCounts = categoryCounts,
                                onSelectCategory = viewModel::selectCategoryTab,
                                onChannelClick = { channel -> openChannelPlayer(channel.id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRetry = { viewModel.refreshPlaylist(showFeedback = true) }
                            )
                        }

                        composable<FavoritesRoute> {
                            FavoritesScreen(
                                favoriteChannels = favoriteChannels,
                                onChannelClick = { channel -> openChannelPlayer(channel.id) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onBrowseLiveTv = { navigateTopLevel(LiveTvRoute) }
                            )
                        }

                        composable<SettingsRoute> {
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
                                            navigateTopLevel(HomeRoute)
                                        }
                                    )
                                },
                                onResetDefaultTamilPlaylist = {
                                    viewModel.resetToDefaultTamilPlaylist(
                                        onLoadedSuccess = {
                                            navigateTopLevel(HomeRoute)
                                        }
                                    )
                                },
                                onRefreshPlaylist = { viewModel.refreshPlaylist(showFeedback = true) },
                                onClearHistory = viewModel::clearWatchHistory
                            )
                        }

                        composable<PlayerRoute> { entry ->
                            val args = entry.toRoute<PlayerRoute>()
                            VideoPlayerScreen(
                                initialChannelId = args.channelId,
                                allChannels = allChannels,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onRecordWatched = viewModel::recordChannelWatched,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
