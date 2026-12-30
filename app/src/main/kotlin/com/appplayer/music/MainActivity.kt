package com.appplayer.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.appplayer.music.playback.PlayerConnection
import com.appplayer.music.ui.components.LiquidGlassSurface
import com.appplayer.music.ui.components.MiniPlayer
import com.appplayer.music.ui.navigation.Screen
import com.appplayer.music.ui.screens.BlendDetailScreen
import com.appplayer.music.ui.screens.HomeScreen
import com.appplayer.music.ui.screens.LibraryScreen
import com.appplayer.music.ui.screens.LoginScreen
import com.appplayer.music.ui.screens.NowPlayingScreen
import com.appplayer.music.ui.screens.OnboardingScreen
import com.appplayer.music.ui.screens.PlaylistDetailScreen
import com.appplayer.music.ui.screens.SearchScreen
import com.appplayer.music.ui.screens.SettingsScreen
import com.appplayer.music.ui.screens.YTMusicDetailScreen
import com.appplayer.music.ui.theme.*
import com.appplayer.music.utils.TokenManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var playerConnection: PlayerConnection
    @Inject lateinit var tokenManager: TokenManager
    @Inject lateinit var ytPlayerUtils: com.appplayer.music.utils.YTPlayerUtils
    @Inject lateinit var cacheManager: com.appplayer.music.data.cache.CacheManager
    @Inject lateinit var musicRepository: com.appplayer.music.data.repository.MusicRepository

    val deepLinkFlow = kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity = 1)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        playerConnection.connect()

        intent?.data?.toString()?.let { deepLinkFlow.tryEmit(it) }

        kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) {
            cacheManager.evictOldCacheFiles()
        }

        setContent {
            AppPlayerTheme {
                AppContent(
                    playerConnection = playerConnection,
                    isLoggedIn = tokenManager.isLoggedIn()
                )
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        intent.data?.toString()?.let { deepLinkFlow.tryEmit(it) }
    }

    override fun onDestroy() {
        playerConnection.disconnect()
        super.onDestroy()
    }
}

data class BottomNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContent(
    playerConnection: PlayerConnection,
    isLoggedIn: Boolean
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()

    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        (context as? MainActivity)?.deepLinkFlow?.collect { urlString ->
            try {
                val uri = android.net.Uri.parse(urlString)
                val pathSegments = uri.pathSegments
                if (pathSegments.isNotEmpty()) {
                    val type = pathSegments[0]
                    when (type) {
                        "p" -> {
                            if (pathSegments.size >= 2) {
                                navController.navigate(Screen.playlistDetail(pathSegments[1]))
                            }
                        }
                        "public" -> {
                            if (pathSegments.size >= 3 && pathSegments[1] == "playlist") {
                                navController.navigate(Screen.playlistDetail(pathSegments[2]))
                            }
                        }
                        "playlist" -> {
                            if (pathSegments.size >= 2) {
                                navController.navigate(Screen.playlistDetail(pathSegments[1]))
                            }
                        }
                        "blend", "blends" -> {
                            if (pathSegments.size >= 2) {
                                navController.navigate(Screen.blendDetail(pathSegments[1]))
                            }
                        }
                        "track" -> {
                            if (pathSegments.size >= 2) {
                                val id = pathSegments[1]
                                val repo = (context as? MainActivity)?.musicRepository
                                if (repo != null) {
                                    kotlinx.coroutines.GlobalScope.launch(Dispatchers.Main) {
                                        when (val res = repo.getTrackMetadata(id)) {
                                            is com.appplayer.music.data.repository.ApiResult.Success -> {
                                                val trackMetadata = res.data
                                                val track = com.appplayer.music.data.api.models.Track(
                                                    videoId = trackMetadata.videoId,
                                                    title = trackMetadata.title,
                                                    artist = trackMetadata.author?.name ?: "Unknown Artist",
                                                    thumbnail = trackMetadata.thumbnail?.url,
                                                    duration = trackMetadata.duration?.seconds
                                                )
                                                playerConnection.playQueue(listOf(track), 0)
                                                navController.navigate(Screen.NOW_PLAYING)
                                            }
                                            else -> {
                                                val track = com.appplayer.music.data.api.models.Track(
                                                    videoId = id,
                                                    title = "Track",
                                                    artist = "Unknown Artist",
                                                    thumbnail = null,
                                                    duration = null
                                                )
                                                playerConnection.playQueue(listOf(track), 0)
                                                navController.navigate(Screen.NOW_PLAYING)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    val currentDestination = navBackStackEntry?.destination
    val currentTrack by playerConnection.currentTrack.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackPosition by playerConnection.playbackPosition.collectAsState()
    val playbackDuration by playerConnection.playbackDuration.collectAsState()
    val miniProgress = if (playbackDuration > 0) {
        (playbackPosition.toFloat() / playbackDuration.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val bottomNavItems = listOf(
        BottomNavItem(Screen.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
        BottomNavItem(Screen.SEARCH, "Search", Icons.Filled.Search, Icons.Outlined.Search),
        BottomNavItem(Screen.LIBRARY, "Library", Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic)
    )

    val showBottomBar = currentDestination?.route in listOf(Screen.HOME, Screen.SEARCH, Screen.LIBRARY)
    val track = currentTrack
    val showMiniPlayer = track != null && currentDestination?.route != Screen.NOW_PLAYING

    // Reserve scroll clearance so content slides beneath the floating glass dock
    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomDockHeight = when {
        showBottomBar && showMiniPlayer -> 158.dp + navBarBottomInset
        showBottomBar -> 86.dp + navBarBottomInset
        showMiniPlayer -> 86.dp + navBarBottomInset
        else -> 16.dp + navBarBottomInset
    }

    val startDestination = if (isLoggedIn) Screen.HOME else Screen.LOGIN
    var requestedLibraryTab by remember { mutableStateOf<Int?>(null) }

    val navigateToOffline: () -> Unit = {
        requestedLibraryTab = 3
        navController.navigate(Screen.LIBRARY) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalBottomDockPadding provides bottomDockHeight) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AbyssNight)
        ) {
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Screen.LOGIN) {
                    LoginScreen(
                        onLoginSuccess = { needsOnboarding ->
                            if (needsOnboarding) {
                                navController.navigate(Screen.ONBOARDING) {
                                    popUpTo(Screen.LOGIN) { inclusive = true }
                                }
                            } else {
                                navController.navigate(Screen.HOME) {
                                    popUpTo(Screen.LOGIN) { inclusive = true }
                                }
                            }
                        },
                        onNavigateToRegister = {
                            navController.navigate(Screen.REGISTER)
                        }
                    )
                }

                composable(Screen.REGISTER) {
                    LoginScreen(
                        isRegisterMode = true,
                        onLoginSuccess = { needsOnboarding ->
                            if (needsOnboarding) {
                                navController.navigate(Screen.ONBOARDING) {
                                    popUpTo(Screen.REGISTER) { inclusive = true }
                                }
                            } else {
                                navController.navigate(Screen.HOME) {
                                    popUpTo(Screen.REGISTER) { inclusive = true }
                                }
                            }
                        },
                        onNavigateToRegister = { navController.popBackStack() }
                    )
                }

                composable(Screen.ONBOARDING) {
                    OnboardingScreen(
                        onOnboardingComplete = {
                            navController.navigate(Screen.HOME) {
                                popUpTo(Screen.ONBOARDING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Screen.HOME) {
                    HomeScreen(
                        playerConnection = playerConnection,
                        onNavigateToNowPlaying = { navController.navigate(Screen.NOW_PLAYING) },
                        onNavigateToSettings = { navController.navigate(Screen.SETTINGS) },
                        onNavigateToPlaylist = { id -> navController.navigate(Screen.playlistDetail(id)) },
                        onNavigateToBlend = { id -> navController.navigate(Screen.blendDetail(id)) },
                        onNavigateToLibrary = {
                            navController.navigate(Screen.LIBRARY) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateToOffline = navigateToOffline
                    )
                }

                composable(Screen.SEARCH) {
                    SearchScreen(
                        playerConnection = playerConnection,
                        onNavigateToNowPlaying = { navController.navigate(Screen.NOW_PLAYING) },
                        onNavigateToYTMusicDetail = { type, id -> navController.navigate(Screen.ytmusicDetail(type, id)) },
                        onNavigateToPlaylist = { id -> navController.navigate(Screen.playlistDetail(id)) },
                        onNavigateToOffline = navigateToOffline
                    )
                }

                composable(Screen.LIBRARY) {
                    LibraryScreen(
                        playerConnection = playerConnection,
                        onNavigateToPlaylist = { id -> navController.navigate(Screen.playlistDetail(id)) },
                        onNavigateToBlend = { id -> navController.navigate(Screen.blendDetail(id)) },
                        onNavigateToNowPlaying = { navController.navigate(Screen.NOW_PLAYING) },
                        requestedTab = requestedLibraryTab,
                        onRequestedTabConsumed = { requestedLibraryTab = null }
                    )
                }

                composable(Screen.NOW_PLAYING) {
                    NowPlayingScreen(
                        playerConnection = playerConnection,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.PLAYLIST_DETAIL) {
                    PlaylistDetailScreen(
                        playerConnection = playerConnection,
                        onBack = { navController.popBackStack() },
                        onNavigateToSearch = { navController.navigate(Screen.SEARCH) },
                        onNavigateToNowPlaying = { navController.navigate(Screen.NOW_PLAYING) },
                        onNavigateToOffline = navigateToOffline
                    )
                }

                composable(Screen.BLEND_DETAIL) {
                    BlendDetailScreen(
                        playerConnection = playerConnection,
                        onBack = { navController.popBackStack() },
                        onNavigateToNowPlaying = { navController.navigate(Screen.NOW_PLAYING) },
                        onNavigateToOffline = navigateToOffline
                    )
                }

                composable(Screen.YTMUSIC_DETAIL) {
                    YTMusicDetailScreen(
                        playerConnection = playerConnection,
                        onBack = { navController.popBackStack() },
                        onNavigateToNowPlaying = { navController.navigate(Screen.NOW_PLAYING) },
                        onNavigateToOffline = navigateToOffline
                    )
                }

                composable(Screen.SETTINGS) {
                    SettingsScreen(
                        onBack = { navController.popBackStack() },
                        onLogout = {
                            navController.navigate(Screen.LOGIN) {
                                popUpTo(Screen.HOME) { inclusive = true }
                            }
                        }
                    )
                }
            }

            // Floating Liquid Glass Dock (MiniPlayer + Pill Indicator Navigation Bar)
            if (showBottomBar || showMiniPlayer) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    AbyssNight.copy(alpha = 0.72f),
                                    AbyssNight.copy(alpha = 0.94f)
                                )
                            )
                        )
                        .navigationBarsPadding()
                        .padding(bottom = 10.dp, top = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(
                            visible = showMiniPlayer,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            if (track != null) {
                                MiniPlayer(
                                    track = track,
                                    isPlaying = isPlaying,
                                    progress = miniProgress,
                                    onPlayPause = { playerConnection.togglePlayPause() },
                                    onSkipNext = { playerConnection.skipToNext() },
                                    onClick = { navController.navigate(Screen.NOW_PLAYING) }
                                )
                            }
                        }

                        if (showBottomBar) {
                            DawnFmGlassNavBar(
                                items = bottomNavItems,
                                currentRoute = currentDestination?.route,
                                isDestinationSelected = { item ->
                                    currentDestination?.hierarchy?.any { it.route == item.route } == true
                                },
                                onItemClick = { item ->
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DawnFmGlassNavBar(
    items: List<BottomNavItem>,
    currentRoute: String?,
    isDestinationSelected: (BottomNavItem) -> Boolean,
    onItemClick: (BottomNavItem) -> Unit
) {
    LiquidGlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .height(64.dp),
        shape = RoundedCornerShape(28.dp),
        elevation = 18.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { item ->
                val selected = isDestinationSelected(item)
                val pillColor by animateColorAsState(
                    targetValue = if (selected) SilverGray.copy(alpha = 0.22f) else Color.Transparent,
                    animationSpec = tween(220),
                    label = "navPill"
                )
                val contentTint by animateColorAsState(
                    targetValue = if (selected) SilverGray else PaleMist.copy(alpha = 0.72f),
                    animationSpec = tween(220),
                    label = "navTint"
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(pillColor)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { onItemClick(item) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        tint = contentTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = contentTint,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
