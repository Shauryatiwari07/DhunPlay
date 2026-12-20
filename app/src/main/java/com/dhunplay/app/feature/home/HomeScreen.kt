package com.dhunplay.app.feature.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.designsystem.DhunArtwork
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunLogoMark
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.EmptyStateCard
import com.dhunplay.app.core.designsystem.LoadingCard
import com.dhunplay.app.core.designsystem.MediaItemRow
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.core.designsystem.SectionHeader
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.RecentLinkEntry
import java.util.Calendar

@Composable
fun HomeScreen(
    currentMediaId: String?,
    onNavigateToSearch: () -> Unit,
    onNavigateToUniversal: (String?) -> Unit,
    onNavigateToLibrary: (Int) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToYouTubeHub: () -> Unit,
    onNavigateToSpotifyHub: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Late night listening"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = DhunSpacing.ScreenHorizontal,
            end = DhunSpacing.ScreenHorizontal,
            top = 14.dp,
            bottom = 160.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DhunLogoMark()
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onNavigateToSearch) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search", tint = DhunColors.TextPrimary)
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = DhunColors.TextPrimary)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineMedium,
                color = DhunColors.TextPrimary
            )
            Text(
                text = "One link, every supported platform, one clean player.",
                style = MaterialTheme.typography.bodyMedium,
                color = DhunColors.TextSecondary
            )
        }

        // Flagship Universal Link Hero Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onNavigateToUniversal(null) },
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, DhunColors.VioletBright.copy(alpha = 0.35f)),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0xFF2C1B5B),
                                    Color(0xFF17112C),
                                    DhunColors.SurfaceDark
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(DhunColors.VioletPrimary.copy(alpha = 0.3f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = DhunColors.VioletBright, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Universal Link Player",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = DhunColors.TextPrimary
                                )
                                Text(
                                    "Paste YouTube, Spotify or SoundCloud links",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DhunColors.TextSecondary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = DhunColors.VioletPrimary
                            ) {
                                Text(
                                    "Paste",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ProviderBadge(ProviderType.YOUTUBE, compact = true)
                            ProviderBadge(ProviderType.SPOTIFY, compact = true)
                            ProviderBadge(ProviderType.SOUNDCLOUD, compact = true)
                            ProviderBadge(ProviderType.LOCAL, compact = true)
                        }
                    }
                }
            }
        }

        // Quick Search Bar Shortcut
        item {
            DhunCard(
                onClick = onNavigateToSearch,
                backgroundColor = DhunColors.SurfaceDark,
                cornerRadius = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = DhunColors.TextMuted, modifier = Modifier.size(20.dp))
                    Text(
                        "Search local library & connected providers...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DhunColors.TextMuted
                    )
                }
            }
        }

        // Provider Hubs Row
        item {
            SectionHeader(title = "Providers")
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    ProviderQuickTile(
                        title = "Local Audio",
                        subtitle = if (hasAudioPermission) "${state.localTracks.size} tracks" else "Grant access",
                        provider = ProviderType.LOCAL,
                        onClick = {
                            if (hasAudioPermission) onNavigateToLibrary(3) else onRequestAudioPermission()
                        }
                    )
                }
                item {
                    ProviderQuickTile(
                        title = "YouTube Hub",
                        subtitle = if (state.isYouTubeConfigured) "API connected" else "oEmbed preview",
                        provider = ProviderType.YOUTUBE,
                        onClick = onNavigateToYouTubeHub
                    )
                }
                item {
                    ProviderQuickTile(
                        title = "Spotify Hub",
                        subtitle = if (state.isSpotifyConnected) "Connected" else "Preview / OAuth",
                        provider = ProviderType.SPOTIFY,
                        onClick = onNavigateToSpotifyHub
                    )
                }
                item {
                    ProviderQuickTile(
                        title = "SoundCloud",
                        subtitle = "oEmbed preview",
                        provider = ProviderType.SOUNDCLOUD,
                        onClick = { onNavigateToUniversal(null) }
                    )
                }
            }
        }

        // Recently Played (real Room history)
        if (state.recentlyPlayed.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recently Played",
                    actionLabel = "History",
                    onActionClick = { onNavigateToLibrary(2) }
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(state.recentlyPlayed, key = { it.id }) { item ->
                        MediaCarouselCard(
                            item = item,
                            onClick = {
                                if (item.capabilities.canPlayNatively) {
                                    viewModel.playLocal(item)
                                    onOpenNowPlaying()
                                } else {
                                    viewModel.recordExternalOpen(item)
                                    ExternalAppLauncher.openUrl(
                                        context,
                                        item.capabilities.externalOpenUrl ?: item.sourceUrl,
                                        item.capabilities.externalPackageName
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        // Recently Opened Links (real Room links)
        if (state.recentLinks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent Links",
                    actionLabel = "Paste",
                    onActionClick = { onNavigateToUniversal(null) }
                )
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.recentLinks.take(4).forEach { link ->
                        RecentLinkCard(
                            entry = link,
                            onClick = { onNavigateToUniversal(link.url) }
                        )
                    }
                }
            }
        }

        // Trending / Popular Music (ONLY real YouTube Data API v3 results — never fabricated!)
        item {
            SectionHeader(
                title = "Trending Music",
                actionLabel = if (state.isYouTubeConfigured) "YouTube Hub" else "Configure",
                onActionClick = if (state.isYouTubeConfigured) onNavigateToYouTubeHub else onNavigateToSettings
            )
            Spacer(Modifier.height(10.dp))
            when {
                state.isLoadingTrending -> LoadingCard("Fetching trending music from YouTube...")
                state.trendingMusic.isNotEmpty() -> {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.trendingMusic, key = { it.id }) { item ->
                            MediaCarouselCard(
                                item = item,
                                onClick = {
                                    viewModel.recordExternalOpen(item)
                                    ExternalAppLauncher.openUrl(
                                        context,
                                        item.sourceUrl,
                                        item.capabilities.externalPackageName
                                    )
                                }
                            )
                        }
                    }
                }
                !state.isYouTubeConfigured -> {
                    DhunCard(
                        onClick = onNavigateToSettings,
                        borderColor = DhunColors.BorderBright
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(DhunColors.VioletGlow),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = DhunColors.VioletBright, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Live discovery needs API keys", style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
                                Text(
                                    "DhunPlay never shows fake trending tracks. Add a YouTube Data API key in Settings to load real music charts, or paste any link anytime.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = DhunColors.TextSecondary
                                )
                            }
                        }
                    }
                }
                state.trendingMessage != null -> {
                    Text(state.trendingMessage!!, style = MaterialTheme.typography.bodyMedium, color = DhunColors.Warning)
                }
            }
        }

        // Local Music on Device
        item {
            SectionHeader(
                title = "On Your Device",
                actionLabel = "All Local",
                onActionClick = { onNavigateToLibrary(3) }
            )
            Spacer(Modifier.height(8.dp))
            when {
                !hasAudioPermission -> {
                    EmptyStateCard(
                        icon = Icons.Outlined.LibraryMusic,
                        title = "Unlock native local playback",
                        message = "Grant audio permission to browse and play songs on your device with background audio, notifications, and lock-screen controls.",
                        actionLabel = "Allow Audio Access",
                        onActionClick = onRequestAudioPermission
                    )
                }
                state.localTracks.isEmpty() -> {
                    EmptyStateCard(
                        icon = Icons.Rounded.GraphicEq,
                        title = "No local audio files found",
                        message = "Add MP3, FLAC, M4A, or WAV files to your device, or pick a file from the Local Music tab."
                    )
                }
                else -> {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        state.localTracks.take(5).forEach { track ->
                            MediaItemRow(
                                item = track,
                                isFavourite = track.id in state.favouriteIds,
                                isCurrentlyPlaying = track.id == currentMediaId,
                                onClick = {
                                    viewModel.playLocal(track)
                                    onOpenNowPlaying()
                                },
                                onToggleFavourite = { viewModel.toggleFavourite(track) },
                                onAddToPlaylist = { onAddToPlaylist(track) }
                            )
                        }
                    }
                }
            }
        }

        if (state.recentlyPlayed.isEmpty() && state.recentLinks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Outlined.History,
                    title = "Your activity starts here",
                    message = "Resolve your first YouTube, Spotify, or SoundCloud link or play a local track to fill your personal dashboard.",
                    actionLabel = "Open Universal Player",
                    onActionClick = { onNavigateToUniversal(null) }
                )
            }
        }
    }
}

@Composable
private fun ProviderQuickTile(
    title: String,
    subtitle: String,
    provider: ProviderType,
    onClick: () -> Unit
) {
    val accent = DhunColors.forProvider(provider)
    DhunCard(
        onClick = onClick,
        modifier = Modifier.width(142.dp),
        borderColor = accent.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (provider) {
                        ProviderType.YOUTUBE -> Icons.Rounded.VideoLibrary
                        ProviderType.LOCAL -> Icons.Rounded.GraphicEq
                        else -> Icons.Rounded.PlayArrow
                    },
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary, maxLines = 1)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MediaCarouselCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    DhunCard(
        onClick = onClick,
        modifier = Modifier.width(152.dp),
        cornerRadius = 16.dp
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            DhunArtwork(
                url = item.artworkUrl,
                contentDescription = item.title,
                provider = item.provider,
                mediaType = item.mediaType,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp),
                cornerRadius = 12.dp
            )
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                color = DhunColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.artist,
                style = MaterialTheme.typography.bodySmall,
                color = DhunColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            ProviderBadge(provider = item.provider, compact = true)
        }
    }
}

@Composable
private fun RecentLinkCard(
    entry: RecentLinkEntry,
    onClick: () -> Unit
) {
    DhunCard(onClick = onClick, cornerRadius = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DhunArtwork(
                url = entry.artworkUrl,
                contentDescription = entry.title,
                provider = entry.provider,
                mediaType = entry.mediaType,
                modifier = Modifier.size(46.dp),
                cornerRadius = 8.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = DhunColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProviderBadge(entry.provider, compact = true)
                    Text(
                        entry.mediaType.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = DhunColors.TextMuted
                    )
                }
            }
            Icon(Icons.Outlined.Link, contentDescription = "Open link preview", tint = DhunColors.VioletBright, modifier = Modifier.size(18.dp))
        }
    }
}
