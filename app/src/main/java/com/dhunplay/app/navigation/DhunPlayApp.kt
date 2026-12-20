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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Link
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
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.LocalDhunAccent
import com.dhunplay.app.core.designsystem.PlaylistPickerSheet
import com.dhunplay.app.data.local.PreferencesManager
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.PlaybackRouteDecision
import com.dhunplay.app.domain.model.PlaybackState
import com.dhunplay.app.domain.model.Playlist
import com.dhunplay.app.domain.model.UserPreferences
import com.dhunplay.app.feature.explore.ExploreScreen
import com.dhunplay.app.feature.home.HomeScreen
import com.dhunplay.app.feature.library.LibraryScreen
import com.dhunplay.app.feature.library.PlaylistDetailScreen
import com.dhunplay.app.feature.onboarding.OnboardingScreen
import com.dhunplay.app.feature.player.MiniPlayer
import com.dhunplay.app.feature.player.NowPlayingScreen
import com.dhunplay.app.feature.player.YouTubeEmbeddedPlayerSheet
import com.dhunplay.app.feature.preview.LinkPreviewScreen
import com.dhunplay.app.feature.settings.SettingsScreen
import com.dhunplay.app.feature.universal.UniversalLinkScreen
import com.dhunplay.app.playback.ProviderPlaybackRouter
import com.dhunplay.app.playback.SpotifyPlaybackCapabilities
import com.dhunplay.app.playback.SpotifyPlaybackController
import com.dhunplay.app.playback.UnifiedPlayerManager
import com.dhunplay.app.playback.YouTubePlayerController
import com.dhunplay.app.playback.YouTubePlayerState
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
    data object Explore : DhunRoute("explore")
    data object LinkPlayer : DhunRoute("link_player")
    data object Library : DhunRoute("library")
    data object Settings : DhunRoute("settings")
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
    BottomNavTab(DhunRoute.Explore.route, "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    BottomNavTab(DhunRoute.LinkPlayer.route, "Link Player", Icons.Rounded.Link, Icons.Outlined.Link),
    BottomNavTab(DhunRoute.Library.route, "Library", Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic)
)

@HiltViewModel
class AppShellViewModel @Inject constructor(
    val playerManager: UnifiedPlayerManager,
    val youTubePlayerController: YouTubePlayerController,
    val spotifyPlaybackController: SpotifyPlaybackController,
    private val preferencesManager: PreferencesManager,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val playbackState: StateFlow<PlaybackState> = playerManager.playbackState
    val youTubeState: StateFlow<YouTubePlayerState> = youTubePlayerController.state
    val youTubePendingCommand: StateFlow<String?> = youTubePlayerController.pendingJsCommand

    val playlists: StateFlow<List<Playlist>> = libraryRepository.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favouriteIds: StateFlow<Set<String>> = libraryRepository.observeFavouriteIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _previewItem = MutableStateFlow<MediaItem?>(null)
    val previewItem: StateFlow<MediaItem?> = _previewItem.asStateFlow()

    init {
        playerManager.ensureConnected()
    }

    fun spotifyCapabilities(): SpotifyPlaybackCapabilities =
        spotifyPlaybackController.checkCapabilities()

    fun executeRoute(
        decision: PlaybackRouteDecision,
        onOpenLocalPlayer: () -> Unit,
        onExternalFallback: (url: String, pkg: String?) -> Unit
    ) {
        when (decision) {
            is PlaybackRouteDecision.PlayMedia3Local -> {
                youTubePlayerController.close()
                playerManager.playItem(decision.media)
                onOpenLocalPlayer()
            }
            is PlaybackRouteDecision.PlayYouTubeEmbedded -> {
                // Pause local Media3 audio cleanly when starting embedded YouTube video
                if (playbackState.value.isPlaying) {
                    playerManager.togglePlayPause()
                }
                if (!decision.videoId.isNullOrBlank()) {
                    youTubePlayerController.openVideo(decision.media, decision.videoId)
                } else if (!decision.playlistId.isNullOrBlank()) {
                    youTubePlayerController.openPlaylist(decision.media, decision.playlistId)
                }
                viewModelScope.launch { libraryRepository.recordHistory(decision.media, "PLAYED") }
            }
            is PlaybackRouteDecision.PlayViaSpotify -> {
                spotifyPlaybackController.playOrOpen(decision.media, decision.spotifyUri)
                viewModelScope.launch { libraryRepository.recordHistory(decision.media, "OPENED_EXTERNAL") }
            }
            is PlaybackRouteDecision.OpenExternally -> {
                onExternalFallback(decision.url, decision.packageName)
                viewModelScope.launch { libraryRepository.recordHistory(decision.media, "OPENED_EXTERNAL") }
            }
        }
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
    val ytState by shellViewModel.youTubeState.collectAsStateWithLifecycle()
    val ytPendingCmd by shellViewModel.youTubePendingCommand.collectAsStateWithLifecycle()
    val playlists by shellViewModel.playlists.collectAsStateWithLifecycle()
    val favouriteIds by shellViewModel.favouriteIds.collectAsStateWithLifecycle()
    val previewItem by shellViewModel.previewItem.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    var showNowPlaying by remember { mutableStateOf(false) }
    var openQueueOnExpand by remember { mutableStateOf(false) }
    var pendingLinkUrl by remember { mutableStateOf<String?>(null) }
    var libraryInitialTab by remember { mutableIntStateOf(0) }
    var playlistPickerTarget by remember { mutableStateOf<MediaItem?>(null) }

    val spotifyCaps = remember(currentRoute) { shellViewModel.spotifyCapabilities() }

    fun navigateTopTab(route: String) {
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(DhunRoute.Home.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    fun handleRoute(decision: PlaybackRouteDecision) {
        shellViewModel.executeRoute(
            decision = decision,
            onOpenLocalPlayer = {
                openQueueOnExpand = false
                showNowPlaying = true
            },
            onExternalFallback = { url, pkg ->
                ExternalAppLauncher.openUrl(context, url, pkg)
            }
        )
    }

    LaunchedEffect(sharedUrl) {
        if (!sharedUrl.isNullOrBlank()) {
            pendingLinkUrl = sharedUrl
            onConsumeSharedUrl()
            navigateTopTab(DhunRoute.LinkPlayer.route)
        }
    }

    LaunchedEffect(openPlayerRequest) {
        if (openPlayerRequest) {
            openQueueOnExpand = false
            showNowPlaying = true
            onConsumeOpenPlayerRequest()
        }
    }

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
                    onOpenExploreSearch = { navigateTopTab(DhunRoute.Explore.route) },
                    onOpenLinkPlayer = { url ->
                        pendingLinkUrl = url
                        navigateTopTab(DhunRoute.LinkPlayer.route)
                    },
                    onOpenLibraryTab = { idx ->
                        libraryInitialTab = idx
                        navigateTopTab(DhunRoute.Library.route)
                    },
                    onOpenSettings = { navController.navigate(DhunRoute.Settings.route) },
                    onOpenPreview = { item ->
                        shellViewModel.setPreviewItem(item)
                        navController.navigate(DhunRoute.LinkPreview.route)
                    },
                    onOpenNowPlaying = {
                        openQueueOnExpand = false
                        showNowPlaying = true
                    },
                    onAddToPlaylist = { playlistPickerTarget = it },
                    hasAudioPermission = hasAudioPermission,
                    onRequestAudioPermission = onRequestAudioPermission
                )
            }

            composable(DhunRoute.Explore.route) {
                ExploreScreen(
                    currentMediaId = playbackState.currentMedia?.id,
                    onOpenPreview = { item ->
                        shellViewModel.setPreviewItem(item)
                        navController.navigate(DhunRoute.LinkPreview.route)
                    },
                    onPlayRoute = { item ->
                        handleRoute(
                            ProviderPlaybackRouter.route(
                                item = item,
                                isSpotifyAppInstalled = spotifyCaps.isAppInstalled,
                                isSpotifyPremium = spotifyCaps.isPremiumEligible
                            )
                        )
                    },
                    onOpenLinkPlayer = { navigateTopTab(DhunRoute.LinkPlayer.route) },
                    onAddToPlaylist = { playlistPickerTarget = it }
                )
            }

            composable(DhunRoute.LinkPlayer.route) {
                UniversalLinkScreen(
                    initialUrl = pendingLinkUrl,
                    isSpotifyAppInstalled = spotifyCaps.isAppInstalled,
                    isSpotifyPremium = spotifyCaps.isPremiumEligible,
                    onConsumeInitialUrl = { pendingLinkUrl = null },
                    onExecuteRoute = ::handleRoute,
                    onOpenFullPreview = { item ->
                        shellViewModel.setPreviewItem(item)
                        navController.navigate(DhunRoute.LinkPreview.route)
                    },
                    onAddToPlaylist = { playlistPickerTarget = it },
                    onOpenSettings = { navController.navigate(DhunRoute.Settings.route) }
                )
            }

            composable(DhunRoute.Library.route) {
                LibraryScreen(
                    initialTab = libraryInitialTab,
                    currentMediaId = playbackState.currentMedia?.id,
                    hasAudioPermission = hasAudioPermission,
                    onRequestAudioPermission = onRequestAudioPermission,
                    onOpenNowPlaying = {
                        openQueueOnExpand = false
                        showNowPlaying = true
                    },
                    onOpenPreview = { item ->
                        shellViewModel.setPreviewItem(item)
                        navController.navigate(DhunRoute.LinkPreview.route)
                    },
                    onOpenPlaylist = { id -> navController.navigate(DhunRoute.PlaylistDetail.create(id)) },
                    onOpenLinkPlayer = { url ->
                        pendingLinkUrl = url
                        navigateTopTab(DhunRoute.LinkPlayer.route)
                    },
                    onAddToPlaylist = { playlistPickerTarget = it }
                )
            }

            composable(DhunRoute.Settings.route) {
                SettingsScreen(
                    hasAudioPermission = hasAudioPermission,
                    onBack = { navController.popBackStack() },
                    onRequestAudioPermission = onRequestAudioPermission
                )
            }

            composable(DhunRoute.LinkPreview.route) {
                previewItem?.let { item ->
                    LinkPreviewScreen(
                        item = item,
                        isFavourite = item.id in favouriteIds,
                        isSpotifyAppInstalled = spotifyCaps.isAppInstalled,
                        isSpotifyPremium = spotifyCaps.isPremiumEligible,
                        onBack = { navController.popBackStack() },
                        onExecuteRoute = ::handleRoute,
                        onAddToQueue = { shellViewModel.playerManager.addToQueue(it) },
                        onToggleFavourite = shellViewModel::toggleFavourite,
                        onAddToPlaylist = { playlistPickerTarget = it }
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
                    onOpenPreview = { item ->
                        shellViewModel.setPreviewItem(item)
                        navController.navigate(DhunRoute.LinkPreview.route)
                    },
                    onOpenNowPlaying = {
                        openQueueOnExpand = false
                        showNowPlaying = true
                    }
                )
            }
        }

        // Persistent Mini-Player + 4-Tab Bottom Navigation Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            AnimatedVisibility(
                visible = playbackState.hasMedia && !showNowPlaying && !ytState.isVisible,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                Box(modifier = Modifier.padding(bottom = 6.dp)) {
                    MiniPlayer(
                        state = playbackState,
                        dynamicArtworkColors = prefs.dynamicArtworkColors,
                        onOpenFullPlayer = {
                            openQueueOnExpand = false
                            showNowPlaying = true
                        },
                        onTogglePlayPause = shellViewModel.playerManager::togglePlayPause,
                        onOpenQueue = {
                            openQueueOnExpand = true
                            showNowPlaying = true
                        }
                    )
                }
            }

            if (isPrimaryTab && !ytState.isVisible) {
                HorizontalDivider(color = DhunColors.BorderSubtle)
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.background,
                    tonalElevation = 0.dp
                ) {
                    val accent = LocalDhunAccent.current
                    BOTTOM_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(22.dp)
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
                                selectedIconColor = accent.light,
                                selectedTextColor = DhunColors.TextPrimary,
                                indicatorColor = Color.Transparent,
                                unselectedIconColor = DhunColors.TextMuted,
                                unselectedTextColor = DhunColors.TextMuted
                            )
                        )
                    }
                }
            }
        }

        // In-App Official YouTube IFrame Player Overlay
        AnimatedVisibility(
            visible = ytState.isVisible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            YouTubeEmbeddedPlayerSheet(
                state = ytState,
                pendingJsCommand = ytPendingCmd,
                controller = shellViewModel.youTubePlayerController,
                isFavourite = ytState.activeMedia?.id in favouriteIds,
                onToggleFavourite = shellViewModel::toggleFavourite,
                onClose = shellViewModel.youTubePlayerController::close
            )
        }

        // Full-screen Media3 Local Now Playing Overlay
        AnimatedVisibility(
            visible = showNowPlaying && !ytState.isVisible,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            NowPlayingScreen(
                state = playbackState,
                dynamicArtworkColors = prefs.dynamicArtworkColors,
                isFavourite = playbackState.currentMedia?.id in favouriteIds,
                openQueueInitially = openQueueOnExpand,
                onDismiss = {
                    showNowPlaying = false
                    openQueueOnExpand = false
                },
                onTogglePlayPause = shellViewModel.playerManager::togglePlayPause,
                onRetry = shellViewModel.playerManager::retryCurrent,
                onSeekTo = shellViewModel.playerManager::seekTo,
                onNext = shellViewModel.playerManager::next,
                onPrevious = shellViewModel.playerManager::previous,
                onToggleShuffle = shellViewModel.playerManager::toggleShuffle,
                onCycleRepeat = shellViewModel.playerManager::cycleRepeatMode,
                onSetSpeed = shellViewModel.playerManager::setPlaybackSpeed,
                onToggleFavourite = shellViewModel::toggleFavourite,
                onAddToPlaylist = { playlistPickerTarget = it },
                onJumpToQueueIndex = shellViewModel.playerManager::jumpToQueueIndex,
                onMoveQueueItem = shellViewModel.playerManager::moveQueueItem,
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
                Toast.makeText(context, "Created \"$name\"", Toast.LENGTH_SHORT).show()
            }
        )
    }
}
