package com.dhunplay.app.feature.library

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.designsystem.CreatePlaylistDialog
import com.dhunplay.app.core.designsystem.DhunArtwork
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunOutlinedButton
import com.dhunplay.app.core.designsystem.DhunPrimaryButton
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.EmptyStateCard
import com.dhunplay.app.core.designsystem.LoadingCard
import com.dhunplay.app.core.designsystem.MediaItemRow
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.Playlist
import java.text.DateFormat
import java.util.Date

@Composable
fun LibraryScreen(
    initialTab: Int = 0,
    currentMediaId: String?,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onNavigateToUniversal: (String?) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.playPickedLocalUri(uri.toString())
            onOpenNowPlaying()
        }
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) viewModel.refreshLocalTracks()
    }

    val tabs = listOf("Playlists", "Favourites", "History", "Local Music", "Links")

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = DhunSpacing.ScreenHorizontal, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Library", style = MaterialTheme.typography.headlineMedium, color = DhunColors.TextPrimary)
                Text("Your unified playlists, favourites & device music", style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
            }
            IconButton(onClick = { showCreatePlaylist = true }) {
                Icon(Icons.Rounded.Add, contentDescription = "New playlist", tint = DhunColors.VioletBright)
            }
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = DhunColors.TextPrimary,
            edgePadding = DhunSpacing.ScreenHorizontal,
            indicator = { tabPositions ->
                if (selectedTab < tabPositions.size) {
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = DhunColors.VioletPrimary
                    )
                }
            },
            divider = {}
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Text(
                            label,
                            color = if (selectedTab == idx) DhunColors.VioletBright else DhunColors.TextSecondary,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        DhunPrimaryButton(
                            text = "Create New Playlist",
                            icon = Icons.Rounded.Add,
                            onClick = { showCreatePlaylist = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (state.playlists.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.QueueMusic,
                                title = "No custom playlists yet",
                                message = "Mix local songs and saved links from YouTube, Spotify, or SoundCloud in one playlist."
                            )
                        }
                    } else {
                        items(state.playlists, key = { it.id }) { playlist ->
                            PlaylistRowCard(
                                playlist = playlist,
                                onClick = { onOpenPlaylist(playlist.id) },
                                onDelete = { viewModel.deletePlaylist(playlist.id) }
                            )
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (state.favourites.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.FavoriteBorder,
                                title = "No favourites saved",
                                message = "Tap the heart icon on any track or resolved link to save it here."
                            )
                        }
                    } else {
                        items(state.favourites, key = { it.id }) { item ->
                            MediaItemRow(
                                item = item,
                                isFavourite = true,
                                isCurrentlyPlaying = item.id == currentMediaId,
                                onClick = {
                                    if (item.capabilities.canPlayNatively) {
                                        viewModel.playMedia(item, state.favourites)
                                        onOpenNowPlaying()
                                    } else {
                                        viewModel.recordExternalOpen(item)
                                        ExternalAppLauncher.openUrl(
                                            context,
                                            item.capabilities.externalOpenUrl ?: item.sourceUrl,
                                            item.capabilities.externalPackageName
                                        )
                                    }
                                },
                                onToggleFavourite = { viewModel.toggleFavourite(item) },
                                onAddToPlaylist = { onAddToPlaylist(item) }
                            )
                        }
                    }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (state.history.isNotEmpty()) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = viewModel::clearHistory) {
                                    Text("Clear History", color = DhunColors.TextSecondary)
                                }
                            }
                        }
                    }
                    if (state.history.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.History,
                                title = "No listening history yet",
                                message = "Local playback and opened provider links will appear here."
                            )
                        }
                    } else {
                        items(state.history, key = { it.id }) { entry ->
                            Column {
                                MediaItemRow(
                                    item = entry.media,
                                    isFavourite = entry.media.id in state.favouriteIds,
                                    isCurrentlyPlaying = entry.media.id == currentMediaId,
                                    onClick = {
                                        if (entry.media.capabilities.canPlayNatively) {
                                            viewModel.playMedia(entry.media, state.history.map { it.media })
                                            onOpenNowPlaying()
                                        } else {
                                            viewModel.recordExternalOpen(entry.media)
                                            ExternalAppLauncher.openUrl(
                                                context,
                                                entry.media.capabilities.externalOpenUrl ?: entry.media.sourceUrl,
                                                entry.media.capabilities.externalPackageName
                                            )
                                        }
                                    },
                                    onToggleFavourite = { viewModel.toggleFavourite(entry.media) },
                                    onAddToPlaylist = { onAddToPlaylist(entry.media) }
                                )
                                Text(
                                    text = "${if (entry.actionType == "PLAYED") "Played" else "Opened"} • ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(entry.playedAtMs))}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DhunColors.TextMuted,
                                    modifier = Modifier.padding(start = 74.dp, bottom = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            3 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            DhunOutlinedButton(
                                text = "Pick Audio File",
                                icon = Icons.Outlined.AudioFile,
                                onClick = { audioFilePicker.launch(arrayOf("audio/*")) },
                                modifier = Modifier.weight(1f)
                            )
                            DhunOutlinedButton(
                                text = "Rescan",
                                icon = Icons.Outlined.Refresh,
                                onClick = {
                                    if (hasAudioPermission) viewModel.refreshLocalTracks() else onRequestAudioPermission()
                                },
                                modifier = Modifier.weight(0.5f)
                            )
                        }
                    }
                    when {
                        !hasAudioPermission -> item {
                            EmptyStateCard(
                                icon = Icons.Rounded.GraphicEq,
                                title = "Audio permission needed",
                                message = "Allow DhunPlay to read audio files on your device for full native background playback, or use Pick Audio File above.",
                                actionLabel = "Grant Permission",
                                onActionClick = onRequestAudioPermission
                            )
                        }
                        state.isScanningLocal -> item { LoadingCard("Scanning device audio files...") }
                        state.localTracks.isEmpty() -> item {
                            EmptyStateCard(
                                icon = Icons.Outlined.MusicNote,
                                title = "No device audio files found",
                                message = "Copy audio files to your Music folder or tap Pick Audio File to play any file directly."
                            )
                        }
                        else -> {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${state.localTracks.size} Tracks", style = MaterialTheme.typography.titleMedium, color = DhunColors.TextSecondary)
                                    TextButton(onClick = {
                                        viewModel.playMedia(state.localTracks.first(), state.localTracks)
                                        onOpenNowPlaying()
                                    }) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = DhunColors.VioletBright, modifier = Modifier.size(18.dp))
                                        Text("Play All", color = DhunColors.VioletBright)
                                    }
                                }
                            }
                            items(state.localTracks, key = { it.id }) { track ->
                                MediaItemRow(
                                    item = track,
                                    isFavourite = track.id in state.favouriteIds,
                                    isCurrentlyPlaying = track.id == currentMediaId,
                                    onClick = {
                                        viewModel.playMedia(track, state.localTracks)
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

            4 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 160.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.recentLinks.isNotEmpty()) {
                        item {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = viewModel::clearRecentLinks) {
                                    Text("Clear Links", color = DhunColors.TextSecondary)
                                }
                            }
                        }
                    }
                    if (state.recentLinks.isEmpty()) {
                        item {
                            EmptyStateCard(
                                icon = Icons.Outlined.Link,
                                title = "No opened links yet",
                                message = "Links resolved in the Universal Link Player are saved here for quick access.",
                                actionLabel = "Paste a Link",
                                onActionClick = { onNavigateToUniversal(null) }
                            )
                        }
                    } else {
                        items(state.recentLinks, key = { it.id }) { entry ->
                            DhunCard(onClick = { onNavigateToUniversal(entry.url) }, cornerRadius = 14.dp) {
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
                                        modifier = Modifier.size(48.dp),
                                        cornerRadius = 10.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(entry.subtitle, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        ProviderBadge(entry.provider, compact = true)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        CreatePlaylistDialog(
            onDismiss = { showCreatePlaylist = false },
            onCreate = { name, desc ->
                showCreatePlaylist = false
                viewModel.createPlaylist(name, desc)
            }
        )
    }
}

@Composable
private fun PlaylistRowCard(
    playlist: Playlist,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    DhunCard(onClick = onClick, cornerRadius = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DhunArtwork(
                url = playlist.artworkUrl,
                contentDescription = playlist.name,
                mediaType = MediaType.PLAYLIST,
                modifier = Modifier.size(56.dp),
                cornerRadius = 12.dp
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (playlist.description.isNotBlank()) {
                    Text(playlist.description, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text("${playlist.itemCount} items", style = MaterialTheme.typography.labelSmall, color = DhunColors.VioletBright)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete playlist", tint = DhunColors.TextMuted)
            }
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    currentMediaId: String?,
    onBack: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val playlist by viewModel.observePlaylist(playlistId).collectAsStateWithLifecycle(initialValue = null)
    val items by viewModel.observePlaylistItems(playlistId).collectAsStateWithLifecycle(initialValue = emptyList())
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showEdit by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DhunColors.TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(playlist?.name ?: "Playlist", style = MaterialTheme.typography.titleLarge, color = DhunColors.TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${items.size} items", style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
            }
            if (playlist != null) {
                IconButton(onClick = { showEdit = true }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit playlist", tint = DhunColors.TextSecondary)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val playableItems = items.filter { it.capabilities.canPlayNatively }
            if (playableItems.isNotEmpty()) {
                item {
                    DhunPrimaryButton(
                        text = "Play Local Tracks (${playableItems.size})",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = {
                            viewModel.playMedia(playableItems.first(), playableItems)
                            onOpenNowPlaying()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            if (items.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.QueueMusic,
                        title = "Playlist is empty",
                        message = "Add local tracks or resolved links from Home, Search, or the Universal Link Player."
                    )
                }
            } else {
                items(items, key = { it.id }) { item ->
                    MediaItemRow(
                        item = item,
                        isFavourite = item.id in state.favouriteIds,
                        isCurrentlyPlaying = item.id == currentMediaId,
                        onClick = {
                            if (item.capabilities.canPlayNatively) {
                                viewModel.playMedia(item, playableItems)
                                onOpenNowPlaying()
                            } else {
                                viewModel.recordExternalOpen(item)
                                ExternalAppLauncher.openUrl(
                                    context,
                                    item.capabilities.externalOpenUrl ?: item.sourceUrl,
                                    item.capabilities.externalPackageName
                                )
                            }
                        },
                        onToggleFavourite = { viewModel.toggleFavourite(item) },
                        trailingAction = {
                            IconButton(onClick = { viewModel.removeFromPlaylist(playlistId, item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove from playlist", tint = DhunColors.TextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    )
                }
            }
        }
    }

    if (showEdit && playlist != null) {
        CreatePlaylistDialog(
            initialName = playlist!!.name,
            initialDescription = playlist!!.description,
            dialogTitle = "Edit Playlist",
            confirmLabel = "Save",
            onDismiss = { showEdit = false },
            onCreate = { name, desc ->
                showEdit = false
                viewModel.updatePlaylist(playlistId, name, desc)
            }
        )
    }
}
