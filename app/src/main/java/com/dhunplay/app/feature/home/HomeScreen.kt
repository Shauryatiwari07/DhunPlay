package com.dhunplay.app.feature.home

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
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhunplay.app.core.common.formatDuration
import com.dhunplay.app.core.designsystem.DhunArtwork
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunLogoMark
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.EmptyStateCard
import com.dhunplay.app.core.designsystem.LoadingCard
import com.dhunplay.app.core.designsystem.LocalDhunAccent
import com.dhunplay.app.core.designsystem.LocalDhunDensity
import com.dhunplay.app.core.designsystem.MediaItemRow
import com.dhunplay.app.core.designsystem.SectionHeader
import com.dhunplay.app.core.designsystem.VideoDiscoveryCard
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.RecentLinkEntry

/**
 * Clean Spotify + NewPipe inspired Home screen:
 * - Single top-bar Settings button (no duplicate tab or icons)
 * - Single search bar entry routing into Explore search
 * - No immediate external redirects: every external item opens LinkPreview first
 * - Real data only, honoring HomeSectionVisibility preferences
 */
@Composable
fun HomeScreen(
    currentMediaId: String?,
    onOpenExploreSearch: () -> Unit,
    onOpenLinkPlayer: (String?) -> Unit,
    onOpenLibraryTab: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPreview: (MediaItem) -> Unit,
    onOpenNowPlaying: () -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val accent = LocalDhunAccent.current
    val density = LocalDhunDensity.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 148.dp),
        verticalArrangement = Arrangement.spacedBy(density.sectionGap)
    ) {
        // Minimal top app bar (Logo + single Settings/Profile button)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DhunSpacing.ScreenHorizontal),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DhunLogoMark()
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(DhunColors.SurfaceElevated)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Settings",
                        tint = DhunColors.TextPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Single consistent search entry point
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DhunSpacing.ScreenHorizontal)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DhunColors.SurfaceElevated)
                    .clickable(onClick = onOpenExploreSearch)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = DhunColors.TextSecondary, modifier = Modifier.size(20.dp))
                Text(
                    text = "Search songs, artists, videos...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = DhunColors.TextSecondary
                )
            }
        }

        // Continue Listening (REAL persisted playback resume!)
        val continueItem = state.continueItem
        if (state.sections.showContinueListening && continueItem != null && continueItem.id != currentMediaId && continueItem.capabilities.canPlayNatively) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SectionHeader(title = "Continue Listening")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DhunColors.SurfaceDark)
                            .clickable {
                                viewModel.playLocal(continueItem, state.continuePositionMs)
                                onOpenNowPlaying()
                            }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DhunArtwork(
                            url = continueItem.artworkUrl,
                            contentDescription = continueItem.title,
                            provider = continueItem.provider,
                            modifier = Modifier.size(54.dp),
                            cornerRadius = 6.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = continueItem.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = DhunColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(continueItem.artist)
                                    if (state.continuePositionMs > 0L) {
                                        append(" · Resume at ${formatDuration(state.continuePositionMs)}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.light,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(accent.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }

        // Recently Played (Spotify square artwork carousel)
        if (state.sections.showRecentlyPlayed && state.recentlyPlayed.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Recently Played",
                        modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal),
                        actionLabel = "History",
                        onActionClick = { onOpenLibraryTab(2) }
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = DhunSpacing.ScreenHorizontal),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.recentlyPlayed, key = { it.id }) { item ->
                            Column(
                                modifier = Modifier
                                    .width(134.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        if (item.capabilities.canPlayNatively) {
                                            viewModel.playLocal(item)
                                            onOpenNowPlaying()
                                        } else {
                                            onOpenPreview(item)
                                        }
                                    }
                            ) {
                                DhunArtwork(
                                    url = item.artworkUrl,
                                    contentDescription = item.title,
                                    provider = item.provider,
                                    mediaType = item.mediaType,
                                    modifier = Modifier.size(134.dp),
                                    cornerRadius = 8.dp
                                )
                                Spacer(Modifier.height(6.dp))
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
                            }
                        }
                    }
                }
            }
        }

        // Popular Music / Discovery (NewPipe 16:9 cards — real data only!)
        if (state.sections.showDiscovery) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        title = "Popular Music",
                        modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal),
                        actionLabel = "Explore",
                        onActionClick = onOpenExploreSearch
                    )
                    when {
                        state.isLoadingTrending -> {
                            LoadingCard(
                                "Loading popular music...",
                                modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                            )
                        }
                        state.trendingMusic.isNotEmpty() -> {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = DhunSpacing.ScreenHorizontal),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(state.trendingMusic, key = { it.id }) { item ->
                                    VideoDiscoveryCard(
                                        item = item,
                                        onClick = { onOpenPreview(item) },
                                        modifier = Modifier.width(236.dp)
                                    )
                                }
                            }
                        }
                        !state.isYouTubeConfigured -> {
                            DhunCard(
                                onClick = { onOpenLinkPlayer(null) },
                                modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(Icons.Outlined.Link, contentDescription = null, tint = accent.light, modifier = Modifier.size(22.dp))
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("Charts unavailable in this build", style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
                                        Text(
                                            "Paste any YouTube, Spotify, or SoundCloud link in Link Player for instant preview.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DhunColors.TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                        state.trendingError != null -> {
                            Text(
                                text = state.trendingError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = DhunColors.Warning,
                                modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                            )
                        }
                    }
                }
            }
        }

        // On This Device
        if (state.sections.showDeviceMusic) {
            item {
                SectionHeader(
                    title = "On This Device",
                    modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal),
                    actionLabel = if (hasAudioPermission) "See All" else null,
                    onActionClick = { onOpenLibraryTab(3) }
                )
            }
            when {
                !hasAudioPermission -> item {
                    EmptyStateCard(
                        icon = Icons.Outlined.LibraryMusic,
                        title = "Access your device music",
                        message = "Grant audio permission to play local MP3, M4A, AAC, and FLAC files natively.",
                        actionLabel = "Allow Access",
                        onActionClick = onRequestAudioPermission,
                        modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                    )
                }
                state.localTracks.isEmpty() -> item {
                    EmptyStateCard(
                        icon = Icons.Outlined.LibraryMusic,
                        title = "No local audio found",
                        message = "Open Library to pick an audio file or browse a folder.",
                        actionLabel = "Open Library",
                        onActionClick = { onOpenLibraryTab(3) },
                        modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal)
                    )
                }
                else -> items(state.localTracks, key = { it.id }) { track ->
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

        // Recently Opened Links
        if (state.sections.showRecentLinks && state.recentLinks.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent Links",
                    modifier = Modifier.padding(horizontal = DhunSpacing.ScreenHorizontal),
                    actionLabel = "Link Player",
                    onActionClick = { onOpenLinkPlayer(null) }
                )
            }
            items(state.recentLinks, key = { "link_${it.id}" }) { entry ->
                CompactRecentLinkRow(
                    entry = entry,
                    onClick = { onOpenLinkPlayer(entry.url) }
                )
            }
        }
    }
}

@Composable
private fun CompactRecentLinkRow(
    entry: RecentLinkEntry,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = DhunSpacing.ScreenHorizontal, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DhunArtwork(
            url = entry.artworkUrl,
            contentDescription = entry.title,
            provider = entry.provider,
            mediaType = entry.mediaType,
            modifier = Modifier.size(44.dp),
            cornerRadius = 6.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                entry.title,
                style = MaterialTheme.typography.titleSmall,
                color = DhunColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(DhunColors.forProvider(entry.provider))
                )
                Text(
                    "${entry.provider.displayName} · ${entry.mediaType.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = DhunColors.TextSecondary,
                    maxLines = 1
                )
            }
        }
        Icon(Icons.Outlined.Link, contentDescription = null, tint = DhunColors.TextMuted, modifier = Modifier.size(18.dp))
    }
}
