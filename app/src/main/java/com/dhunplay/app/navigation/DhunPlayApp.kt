package com.dhunplay.app.navigation

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.PlaylistPickerSheet
import com.dhunplay.app.data.local.PreferencesManager
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.PlaybackState
import com.dhunplay.app.domain.model.Playlist
import com.dhunplay.app.domain.model.UserPreferences
import com.dhunplay.app.feature.home.HomeScreen
import com.dhunplay.app.feature.library.LibraryScreen
import com.dhunplay.app.feature.library.PlaylistDetailScreen
import com.dhunplay.app.feature.onboarding.OnboardingScreen
import com.dhunplay.app.feature.player.MiniPlayer
import com.dhunplay.app.feature.player.NowPlayingScreen
import com.dhunplay.app.feature.preview.LinkPreviewScreen
import com.dhunplay.app.feature.search.SearchScreen
import com.dhunplay.app.feature.settings.SettingsScreen
import com.dhunplay.app.feature.spotify.SpotifyHubScreen
import com.dhunplay.app.feature.universal.UniversalLinkScreen
import com.dhunplay.app.feature.youtube.YouTubeHubScreen
import com.dhunplay.app.playback.UnifiedPlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class DhunRoute(val route: String) {
    data object Home : DhunRoute("home")
    data object Search : DhunRoute("search")
    data object Universal : DhunRoute("universal")
    data object Library : DhunRoute("library")
    data object Settings : DhunRoute("settings")
    data object YouTubeHub : DhunRoute("youtube_hub")
    data object SpotifyHub : DhunRoute("spotify_hub")
    data object LinkPreview : DhunRoute("link_preview")
    data object PlaylistDetail : DhunRoute("playlist/{playlistId}") {
        fun create(id: Long) = "playlist/$id"
    }
}

private data class BottomNavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val BOTTOM_TABS = listOf(
    BottomNavTab(DhunRoute.Home.route, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    BottomNavTab(DhunRoute.Search.route, "Search", Icons.Rounded.Search, Icons.Outlined.Search),
    BottomNavTab(DhunRoute.Universal.route, "Universal", Icons.Rounded.Link, Icons.Outlined.Link),
    BottomNavTab(DhunRoute.Library.route, "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic),
    BottomNavTab(DhunRoute.Settings.route, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings)
)

@HiltViewModel
class AppShellViewModel @Inject constructor(
    val playerManager: UnifiedPlayerManager,
    private val preferencesManager: PreferencesManager,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val playbackState: StateFlow<PlaybackState> = playerManager.playbackState

    val playlists: StateFlow<List<Playlist>> = libraryRepository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favouriteIds: StateFlow<Set<String>> = libraryRepository.observeFavouriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _previewItem = MutableStateFlow<MediaItem?>(null)
    val previewItem: StateFlow<MediaItem?> = _previewItem.asStateFlow()

    init {
        playerManager.ensureConnected()
    }

    fun setPreviewItem(item: MediaItem) {
        _previewItem.value = item
    }

    fun completeOnboarding() {
        viewModelScope.launch { preferencesManager.setOnboardingCompleted(true) }
    }

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    fun addToPlaylist(playlistId: Long, media: MediaItem) {
        viewModelScope.launch { libraryRepository.addToPlaylist(playlistId, media) }
    }

    fun createPlaylistAndAdd(name: String, media: MediaItem) {
        viewModelScope.launch {
            val id = libraryRepository.createPlaylist(name)
            libraryRepository.addToPlaylist(id, media)
        }
    }

    fun recordExternalOpen(item: MediaItem) {
        viewModelScope.launch { libraryRepository.recordHistory(item, "OPENED_EXTERNAL") }
    }
}

@Composable
fun DhunPlayApp(
    sharedUrl: String?,
    onConsumeSharedUrl: () -> Unit,
    openPlayerRequest: Boolean,
    onConsumeOpenPlayerRequest: () -> Unit,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    shellViewModel: AppShellViewModel = hiltViewModel()
) {
    val prefs by shellViewModel.preferences.collectAsStateWithLifecycle()
    val playbackState by shellViewModel.playbackState.collectAsStateWithLifecycle()
    val playlists by shellViewModel.playlists.collectAsStateWithLifecycle()
    val favouriteIds by shellViewModel.favouriteIds.collectAsStateWithLifecycle()
    val previewItem by shellViewModel.previewItem.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var showNowPlaying by remember { mutableStateOf(false) }
    var pendingUniversalUrl by remember { mutableStateOf<String?>(null) }
    var libraryInitialTab by remember { mutableIntStateOf(0) }
    var playlistPickerTarget by remember { mutableStateOf<MediaItem?>(null) }

    // Navigate straight to Universal tab when a link is shared into DhunPlay
    LaunchedEffect(sharedUrl) {
        if (!sharedUrl.isNullOrBlank()) {
            pendingUniversalUrl = sharedUrl
            onConsumeSharedUrl()
            navController.navigate(DhunRoute.Universal.route) {
                popUpTo(DhunRoute.Home.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    // Open Now Playing sheet if tapped from media notification
    LaunchedEffect(openPlayerRequest) {
        if (openPlayerRequest) {
            showNowPlaying = true
            onConsumeOpenPlayerRequest()
        }
    }

    // Surface playback errors cleanly
    LaunchedEffect(playbackState.errorMessage) {
        playbackState.errorMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            shellViewModel.playerManager.clearError()
        }
    }

    if (!prefs.onboardingCompleted) {
        OnboardingScreen(
            onRequestAudioPermission = onRequestAudioPermission,
            onFinish = shellViewModel::completeOnboarding
        )
        return
    }

    val isPrimaryTab = BOTTOM_TABS.any { it.route == currentRoute }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        NavHost(
            navController = navController,
            startDestination = DhunRoute.Home.route,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(DhunRoute.Home.route) {
                HomeScreen(
                    currentMediaId = playbackState.currentMedia?.id,
                    onNavigateToSearch = {
                        navController.navigate(DhunRoute.Search.route) {
                            popUpTo(DhunRoute.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToUniversal = { url ->
                        pendingUniversalUrl = url
                        navController.navigate(DhunRoute.Universal.route) {
                            popUpTo(DhunRoute.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToLibrary = { tabIdx ->
                        libraryInitialTab = tabIdx
                        navController.navigate(DhunRoute.Library.route) {
                            popUpTo(DhunRoute.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToSettings = {
                        navController.navigate(DhunRoute.Settings.route) {
                            popUpTo(DhunRoute.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToYouTubeHub = { navController.navigate(DhunRoute.YouTubeHub.route) },
                    onNavigateToSpotifyHub = { navController.navigate(DhunRoute.SpotifyHub.route) },
                    onOpenNowPlaying = { showNowPlaying = true },
                    onAddToPlaylist = { playlistPickerTarget = it },
                    hasAudioPermission = hasAudioPermission,
                    onRequestAudioPermission = onRequestAudioPermission
                )
            }

            composable(DhunRoute.Search.route) {
                SearchScreen(
                    currentMediaId = playbackState.currentMedia?.id,
                    onOpenNowPlaying = { showNowPlaying = true },
                    onAddToPlaylist = { playlistPickerTarget = it },
                    onNavigateToUniversal = {
                        navController.navigate(DhunRoute.Universal.route) { launchSingleTop = true }
                    },
                    onNavigateToSettings = {
                        navController.navigate(DhunRoute.Settings.route) { launchSingleTop = true }
                    }
                )
            }

            composable(DhunRoute.Universal.route) {
                UniversalLinkScreen(
                    initialUrl = pendingUniversalUrl,
                    onConsumeInitialUrl = { pendingUniversalUrl = null },
                    onOpenNowPlaying = { showNowPlaying = true },
                    onOpenFullPreview = { item ->
                        shellViewModel.setPreviewItem(item)
                        navController.navigate(DhunRoute.LinkPreview.route)
                    },
                    onAddToPlaylist = { playlistPickerTarget = it },
                    onNavigateToSettings = {
                        navController.navigate(DhunRoute.Settings.route) { launchSingleTop = true }
                    }
                )
            }

            composable(DhunRoute.Library.route) {
                LibraryScreen(
                    initialTab = libraryInitialTab,
                    currentMediaId = playbackState.currentMedia?.id,
                    hasAudioPermission = hasAudioPermission,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onOpenNowPlaying = { showNowPlaying = true },
                    onOpenPlaylist = { id -> navController.navigate(DhunRoute.PlaylistDetail.create(id)) },
                    onNavigateToUniversal = { url ->
                        pendingUniversalUrl = url
                        navController.navigate(DhunRoute.Universal.route) { launchSingleTop = true }
                    },
                    onAddToPlaylist = { playlistPickerTarget = it }
                )
            }

            composable(DhunRoute.Settings.route) {
                SettingsScreen(
                    hasAudioPermission = hasAudioPermission,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onNavigateToYouTubeHub = { navController.navigate(DhunRoute.YouTubeHub.route) },
                    onNavigateToSpotifyHub = { navController.navigate(DhunRoute.SpotifyHub.route) }
                )
            }

            composable(DhunRoute.YouTubeHub.route) {
                YouTubeHubScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToUniversal = {
                        navController.navigate(DhunRoute.Universal.route) { launchSingleTop = true }
                    },
                    onNavigateToSettings = {
                        navController.navigate(DhunRoute.Settings.route) { launchSingleTop = true }
                    },
                    onAddToPlaylist = { playlistPickerTarget = it }
                )
            }

            composable(DhunRoute.SpotifyHub.route) {
                SpotifyHubScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToUniversal = {
                        navController.navigate(DhunRoute.Universal.route) { launchSingleTop = true }
                    },
                    onNavigateToSettings = {
                        navController.navigate(DhunRoute.Settings.route) { launchSingleTop = true }
                    },
                    onAddToPlaylist = { playlistPickerTarget = it }
                )
            }

            composable(DhunRoute.LinkPreview.route) {
                previewItem?.let { item ->
                    LinkPreviewScreen(
                        item = item,
                        isFavourite = item.id in favouriteIds,
                        onBack = { navController.popBackStack() },
                        onPlayNative = { media ->
                            shellViewModel.playerManager.playItem(media)
                            showNowPlaying = true
                        },
                        onAddToQueue = { shellViewModel.playerManager.addToQueue(it) },
                        onToggleFavourite = shellViewModel::toggleFavourite,
                        onAddToPlaylist = { playlistPickerTarget = it },
                        onRecordExternalOpen = shellViewModel::recordExternalOpen
                    )
                }
            }

            composable(
                route = DhunRoute.PlaylistDetail.route,
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
            ) { entry ->
                val playlistId = entry.arguments?.getLong("playlistId") ?: 0L
                PlaylistDetailScreen(
                    playlistId = playlistId,
                    currentMediaId = playbackState.currentMedia?.id,
                    onBack = { navController.popBackStack() },
                    onOpenNowPlaying = { showNowPlaying = true }
                )
            }
        }

        // Persistent Mini-Player + 5-Tab Bottom Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            AnimatedVisibility(
                visible = playbackState.hasMedia && !showNowPlaying,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Box(modifier = Modifier.padding(bottom = 8.dp)) {
                    MiniPlayer(
                        state = playbackState,
                        onOpenFullPlayer = { showNowPlaying = true },
                        onTogglePlayPause = shellViewModel.playerManager::togglePlayPause,
                        onNext = shellViewModel.playerManager::next
                    )
                }
            }

            if (isPrimaryTab) {
                HorizontalDivider(color = DhunColors.BorderSubtle.copy(alpha = 0.7f))
                NavigationBar(
                    containerColor = DhunColors.AmoledBlack.copy(alpha = 0.96f),
                    tonalElevation = 0.dp
                ) {
                    BOTTOM_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != tab.route) {
                                    navController.navigate(tab.route) {
                                        popUpTo(DhunRoute.Home.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(23.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = DhunColors.VioletBright,
                                selectedTextColor = DhunColors.VioletBright,
                                indicatorColor = DhunColors.VioletGlow,
                                unselectedIconColor = DhunColors.TextMuted,
                                unselectedTextColor = DhunColors.TextMuted
                            )
                        )
                    }
                }
            }
        }

        // Full-screen Now Playing Player Overlay
        AnimatedVisibility(
            visible = showNowPlaying,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            NowPlayingScreen(
                state = playbackState,
                isFavourite = playbackState.currentMedia?.id in favouriteIds,
                onDismiss = { showNowPlaying = false },
                onTogglePlayPause = shellViewModel.playerManager::togglePlayPause,
                onSeekTo = shellViewModel.playerManager::seekTo,
                onNext = shellViewModel.playerManager::next,
                onPrevious = shellViewModel.playerManager::previous,
                onToggleShuffle = shellViewModel.playerManager::toggleShuffle,
                onCycleRepeat = shellViewModel.playerManager::cycleRepeatMode,
                onSetSpeed = shellViewModel.playerManager::setPlaybackSpeed,
                onToggleFavourite = shellViewModel::toggleFavourite,
                onAddToPlaylist = { playlistPickerTarget = it },
                onJumpToQueueIndex = shellViewModel.playerManager::jumpToQueueIndex,
                onRemoveFromQueue = shellViewModel.playerManager::removeFromQueue,
                onClearQueue = shellViewModel.playerManager::clearQueue
            )
        }
    }

    playlistPickerTarget?.let { target ->
        PlaylistPickerSheet(
            playlists = playlists,
            mediaTitle = target.title,
            onDismiss = { playlistPickerTarget = null },
            onSelectPlaylist = { playlist ->
                shellViewModel.addToPlaylist(playlist.id, target)
                playlistPickerTarget = null
                Toast.makeText(context, "Added to ${playlist.name}", Toast.LENGTH_SHORT).show()
            },
            onCreateNewPlaylist = { name ->
                shellViewModel.createPlaylistAndAdd(name, target)
                playlistPickerTarget = null
                Toast.makeText(context, "Created \"$name\" and added item", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
