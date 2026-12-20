package com.dhunplay.app.feature.library

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhunplay.app.core.designsystem.CreatePlaylistDialog
import com.dhunplay.app.core.designsystem.DhunArtwork
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunOutlinedButton
import com.dhunplay.app.core.designsystem.DhunPrimaryButton
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.EmptyStateCard
import com.dhunplay.app.core.designsystem.LoadingCard
import com.dhunplay.app.core.designsystem.LocalDhunAccent
import com.dhunplay.app.core.designsystem.MediaItemRow
import com.dhunplay.app.core.designsystem.dhunTextFieldColors
import com.dhunplay.app.domain.model.LocalGroup
import com.dhunplay.app.domain.model.LocalSortOrder
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.Playlist
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibraryScreen(
    initialTab: Int = 0,
    currentMediaId: String?,
    hasAudioPermission: Boolean,
    onRequestAudioPermission: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenPreview: (MediaItem) -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenLinkPlayer: (String?) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val accent = LocalDhunAccent.current

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }
    var localSubTab by remember { mutableIntStateOf(0) } // 0=Songs, 1=Artists, 2=Albums, 3=Folders
    var activeGroup by remember { mutableStateOf<LocalGroup?>(null) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showCreateFromSelection by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }

    val audioFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.playPickedLocalUri(uri.toString())
            onOpenNowPlaying()
        }
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(treeUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            viewModel.scanSafFolder(treeUri)
            Toast.makeText(context, "Folder scanned", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) viewModel.refreshLocalTracks()
    }

    val tabs = listOf("Playlists", "Liked", "History", "On Device", "Links")

    Column(modifier = Modifier.fillMaxSize()) {
        // Header or multi-select bar
        if (selectedIds.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DhunColors.SurfaceElevated)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectedIds.clear() }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Cancel selection", tint = DhunColors.TextPrimary)
                }
                Text("${selectedIds.size} selected", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = {
                    val chosen = state.sortedLocalTracks.filter { it.id in selectedIds }
                    val added = viewModel.addAllToQueue(chosen)
                    selectedIds.clear()
                    Toast.makeText(context, "Added $added tracks to queue", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.AutoMirrored.Outlined.QueueMusic, contentDescription = "Add selected to queue", tint = accent.light)
                }
                IconButton(onClick = { showCreateFromSelection = true }) {
                    Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, contentDescription = "Save selection as playlist", tint = accent.light)
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = DhunSpacing.ScreenHorizontal, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", style = MaterialTheme.typography.headlineMedium, color = DhunColors.TextPrimary)
                IconButton(onClick = { showCreatePlaylist = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "New playlist", tint = DhunColors.TextPrimary)
                }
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
                        color = accent.primary
                    )
                }
            },
            divider = {}
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = {
                        selectedTab = idx
                        activeGroup = null
                    },
                    text = {
                        Text(
                            label,
                            color = if (selectedTab == idx) DhunColors.TextPrimary else DhunColors.TextSecondary,
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                )
            }
        }

        when (selectedTab) {
            // Playlists
            0 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 12.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (state.playlists.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.AutoMirrored.Outlined.QueueMusic,
                            title = "No playlists yet",
                            message = "Create a playlist to group local songs and saved links from YouTube, Spotify, or SoundCloud.",
                            actionLabel = "Create Playlist",
                            onActionClick = { showCreatePlaylist = true },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(state.playlists, key = { it.id }) { playlist ->
                        PlaylistRow(
                            playlist = playlist,
                            onClick = { onOpenPlaylist(playlist.id) },
                            onDelete = { viewModel.deletePlaylist(playlist.id) }
                        )
                    }
                }
            }

            // Liked Songs
            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 148.dp)
            ) {
                if (state.favourites.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.FavoriteBorder,
                            title = "No liked songs yet",
                            message = "Tap the heart icon on any track or link preview to save it here.",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                } else {
                    val playable = state.favourites.filter { it.capabilities.canPlayNatively }
                    if (playable.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                DhunPrimaryButton(
                                    text = "Play All",
                                    icon = Icons.Rounded.PlayArrow,
                                    onClick = {
                                        viewModel.playMedia(playable.first(), playable)
                                        onOpenNowPlaying()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                DhunOutlinedButton(
                                    text = "Shuffle",
                                    icon = Icons.Rounded.Shuffle,
                                    onClick = {
                                        viewModel.playAllShuffled(playable)
                                        onOpenNowPlaying()
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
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
                                    onOpenPreview(item)
                                }
                            },
                            onToggleFavourite = { viewModel.toggleFavourite(item) },
                            onAddToPlaylist = { onAddToPlaylist(item) }
                        )
                    }
                }
            }

            // History
            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 148.dp)
            ) {
                if (state.history.isNotEmpty()) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth().padding(end = 8.dp), horizontalArrangement = Arrangement.End) {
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
                            title = "No listening history",
                            message = "Played tracks and opened provider links appear here.",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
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
                                        onOpenPreview(entry.media)
                                    }
                                },
                                onToggleFavourite = { viewModel.toggleFavourite(entry.media) },
                                onAddToPlaylist = { onAddToPlaylist(entry.media) }
                            )
                            Text(
                                text = "${if (entry.actionType == "PLAYED") "Played" else "Opened"} · ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(entry.playedAtMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DhunColors.TextMuted,
                                modifier = Modifier.padding(start = 78.dp, bottom = 4.dp)
                            )
                        }
                    }
                }
            }

            // On This Device (Songs, Artists, Albums, Folders, Sort, Search, Multi-select, SAF!)
            3 -> {
                val subGroup = activeGroup
                if (subGroup != null) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { activeGroup = null }) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DhunColors.TextPrimary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(subGroup.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${subGroup.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
                            }
                            TextButton(onClick = {
                                viewModel.playAllShuffled(subGroup.tracks)
                                onOpenNowPlaying()
                            }) {
                                Text("Shuffle", color = accent.light)
                            }
                        }
                        LazyColumn(contentPadding = PaddingValues(bottom = 148.dp)) {
                            items(subGroup.tracks, key = { it.id }) { track ->
                                MediaItemRow(
                                    item = track,
                                    isFavourite = track.id in state.favouriteIds,
                                    isCurrentlyPlaying = track.id == currentMediaId,
                                    onClick = {
                                        viewModel.playMedia(track, subGroup.tracks)
                                        onOpenNowPlaying()
                                    },
                                    onToggleFavourite = { viewModel.toggleFavourite(track) },
                                    onAddToPlaylist = { onAddToPlaylist(track) }
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 10.dp, bottom = 148.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // SAF File / Folder Actions + Rescan
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    DhunOutlinedButton(
                                        text = "Pick File",
                                        icon = Icons.Outlined.AudioFile,
                                        onClick = { audioFilePicker.launch(arrayOf("audio/*")) }
                                    )
                                }
                                item {
                                    DhunOutlinedButton(
                                        text = "Pick Folder",
                                        icon = Icons.Outlined.FolderOpen,
                                        onClick = { folderPicker.launch(null) }
                                    )
                                }
                                item {
                                    DhunOutlinedButton(
                                        text = "Rescan",
                                        icon = Icons.Outlined.Refresh,
                                        onClick = {
                                            if (hasAudioPermission) viewModel.refreshLocalTracks() else onRequestAudioPermission()
                                        }
                                    )
                                }
                            }
                        }

                        // Sub-view chips: Songs / Artists / Albums / Folders
                        item {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(listOf("Songs", "Artists", "Albums", "Folders")) { i, label ->
                                    FilterChip(
                                        selected = localSubTab == i,
                                        onClick = { localSubTab = i },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = accent.primary,
                                            selectedLabelColor = Color.White,
                                            containerColor = DhunColors.SurfaceElevated,
                                            labelColor = DhunColors.TextSecondary
                                        ),
                                        border = null
                                    )
                                }
                            }
                        }

                        if (!hasAudioPermission && state.safFolderTracks.isEmpty()) {
                            item {
                                EmptyStateCard(
                                    icon = Icons.Rounded.GraphicEq,
                                    title = "Audio permission needed",
                                    message = "Allow audio access to scan device songs, artists, albums, and folders—or pick a file/folder above.",
                                    actionLabel = "Grant Permission",
                                    onActionClick = onRequestAudioPermission,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        } else if (state.isScanningLocal) {
                            item {
                                LoadingCard("Scanning device audio...", modifier = Modifier.padding(horizontal = 16.dp))
                            }
                        } else {
                            // Selected SAF folder tracks if any
                            if (state.safFolderTracks.isNotEmpty() && localSubTab == 0) {
                                item {
                                    Text(
                                        "Selected Folder (${state.safFolderTracks.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = accent.light,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                    )
                                }
                                items(state.safFolderTracks, key = { it.id }) { track ->
                                    MediaItemRow(
                                        item = track,
                                        isFavourite = track.id in state.favouriteIds,
                                        isCurrentlyPlaying = track.id == currentMediaId,
                                        onClick = {
                                            viewModel.playMedia(track, state.safFolderTracks)
                                            onOpenNowPlaying()
                                        },
                                        onToggleFavourite = { viewModel.toggleFavourite(track) },
                                        onAddToPlaylist = { onAddToPlaylist(track) }
                                    )
                                }
                            }

                            when (localSubTab) {
                                // Songs list with search, sort, Play All, Shuffle All, multi-select
                                0 -> {
                                    val songs = state.sortedLocalTracks
                                    item {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = state.localSearchQuery,
                                                onValueChange = viewModel::setLocalSearchQuery,
                                                placeholder = { Text("Filter local songs...") },
                                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                                trailingIcon = {
                                                    if (state.localSearchQuery.isNotBlank()) {
                                                        IconButton(onClick = { viewModel.setLocalSearchQuery("") }) {
                                                            Icon(Icons.Outlined.Clear, contentDescription = "Clear", modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                },
                                                singleLine = true,
                                                colors = dhunTextFieldColors(),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Box {
                                                IconButton(onClick = { showSortMenu = true }) {
                                                    Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort", tint = DhunColors.TextPrimary)
                                                }
                                                DropdownMenu(
                                                    expanded = showSortMenu,
                                                    onDismissRequest = { showSortMenu = false },
                                                    containerColor = DhunColors.SurfaceElevated
                                                ) {
                                                    LocalSortOrder.entries.forEach { order ->
                                                        DropdownMenuItem(
                                                            text = {
                                                                Text(
                                                                    order.displayName,
                                                                    color = if (state.localSortOrder == order) accent.light else DhunColors.TextPrimary
                                                                )
                                                            },
                                                            onClick = {
                                                                viewModel.setSortOrder(order)
                                                                showSortMenu = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (songs.isNotEmpty()) {
                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                DhunPrimaryButton(
                                                    text = "Play All (${songs.size})",
                                                    icon = Icons.Rounded.PlayArrow,
                                                    onClick = {
                                                        viewModel.playMedia(songs.first(), songs)
                                                        onOpenNowPlaying()
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                                DhunOutlinedButton(
                                                    text = "Shuffle",
                                                    icon = Icons.Rounded.Shuffle,
                                                    onClick = {
                                                        viewModel.playAllShuffled(songs)
                                                        onOpenNowPlaying()
                                                    },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        item {
                                            Text(
                                                "Long-press any song to multi-select for queue or playlist",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DhunColors.TextMuted,
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                        items(songs, key = { it.id }) { track ->
                                            val isSelected = track.id in selectedIds
                                            Box(
                                                modifier = Modifier.combinedClickable(
                                                    onClick = {
                                                        if (selectedIds.isNotEmpty()) {
                                                            if (isSelected) selectedIds.remove(track.id) else selectedIds.add(track.id)
                                                        } else {
                                                            viewModel.playMedia(track, songs)
                                                            onOpenNowPlaying()
                                                        }
                                                    },
                                                    onLongClick = {
                                                        if (isSelected) selectedIds.remove(track.id) else selectedIds.add(track.id)
                                                    }
                                                )
                                            ) {
                                                MediaItemRow(
                                                    item = track,
                                                    isFavourite = track.id in state.favouriteIds,
                                                    isCurrentlyPlaying = track.id == currentMediaId,
                                                    isSelected = isSelected,
                                                    onClick = {
                                                        if (selectedIds.isNotEmpty()) {
                                                            if (isSelected) selectedIds.remove(track.id) else selectedIds.add(track.id)
                                                        } else {
                                                            viewModel.playMedia(track, songs)
                                                            onOpenNowPlaying()
                                                        }
                                                    },
                                                    onToggleFavourite = { viewModel.toggleFavourite(track) },
                                                    onAddToPlaylist = { onAddToPlaylist(track) }
                                                )
                                            }
                                        }
                                    } else {
                                        item {
                                            EmptyStateCard(
                                                icon = Icons.Outlined.MusicNote,
                                                title = "No songs match",
                                                message = "Copy audio files to your phone or pick a file/folder above.",
                                                modifier = Modifier.padding(horizontal = 16.dp)
                                            )
                                        }
                                    }
                                }

                                // Artists
                                1 -> items(state.artists, key = { "art_${it.name}" }) { group ->
                                    LocalGroupRow(group = group, icon = Icons.Outlined.Person, onClick = { activeGroup = group })
                                }

                                // Albums
                                2 -> items(state.albums, key = { "alb_${it.name}" }) { group ->
                                    LocalGroupRow(group = group, icon = Icons.Outlined.Album, onClick = { activeGroup = group })
                                }

                                // Folders
                                3 -> items(state.folders, key = { "fld_${it.name}" }) { group ->
                                    LocalGroupRow(group = group, icon = Icons.Outlined.FolderOpen, onClick = { activeGroup = group })
                                }
                            }
                        }
                    }
                }
            }

            // Recent Links
            4 -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 148.dp)
            ) {
                if (state.recentLinks.isNotEmpty()) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth().padding(end = 8.dp), horizontalArrangement = Arrangement.End) {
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
                            message = "Links resolved in Link Player are saved here for quick access.",
                            actionLabel = "Open Link Player",
                            onActionClick = { onOpenLinkPlayer(null) },
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                    }
                } else {
                    items(state.recentLinks, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenLinkPlayer(entry.url) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DhunArtwork(
                                url = entry.artworkUrl,
                                contentDescription = entry.title,
                                provider = entry.provider,
                                mediaType = entry.mediaType,
                                modifier = Modifier.size(48.dp),
                                cornerRadius = 6.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                                        color = DhunColors.TextSecondary
                                    )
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

    if (showCreateFromSelection) {
        CreatePlaylistDialog(
            dialogTitle = "New Playlist (${selectedIds.size} tracks)",
            onDismiss = { showCreateFromSelection = false },
            onCreate = { name, _ ->
                val chosen = state.sortedLocalTracks.filter { it.id in selectedIds }
                viewModel.createPlaylistWithItems(name, chosen)
                selectedIds.clear()
                showCreateFromSelection = false
                Toast.makeText(context, "Playlist \"$name\" created", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun LocalGroupRow(
    group: LocalGroup,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = DhunSpacing.ScreenHorizontal, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!group.artworkUrl.isNullOrBlank()) {
            DhunArtwork(
                url = group.artworkUrl,
                contentDescription = group.name,
                modifier = Modifier.size(48.dp),
                cornerRadius = 6.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(DhunColors.SurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = DhunColors.TextSecondary, modifier = Modifier.size(22.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(group.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${group.trackCount} tracks", style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
        }
    }
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = DhunSpacing.ScreenHorizontal, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DhunArtwork(
            url = playlist.artworkUrl,
            contentDescription = playlist.name,
            mediaType = MediaType.PLAYLIST,
            modifier = Modifier.size(54.dp),
            cornerRadius = 6.dp
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${playlist.itemCount} items", style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete playlist", tint = DhunColors.TextMuted, modifier = Modifier.size(19.dp))
        }
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    currentMediaId: String?,
    onBack: () -> Unit,
    onOpenPreview: (MediaItem) -> Unit,
    onOpenNowPlaying: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val playlist by viewModel.observePlaylist(playlistId).collectAsStateWithLifecycle(initialValue = null)
    val items by viewModel.observePlaylistItems(playlistId).collectAsStateWithLifecycle(initialValue = emptyList())
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
                Text(playlist?.name ?: "Playlist", style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${items.size} items", style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
            }
            if (playlist != null) {
                IconButton(onClick = { showEdit = true }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit playlist", tint = DhunColors.TextSecondary)
                }
            }
        }

        LazyColumn(contentPadding = PaddingValues(bottom = 148.dp)) {
            val playableItems = items.filter { it.capabilities.canPlayNatively }
            if (playableItems.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DhunPrimaryButton(
                            text = "Play Local (${playableItems.size})",
                            icon = Icons.Rounded.PlayArrow,
                            onClick = {
                                viewModel.playMedia(playableItems.first(), playableItems)
                                onOpenNowPlaying()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        DhunOutlinedButton(
                            text = "Shuffle",
                            icon = Icons.Rounded.Shuffle,
                            onClick = {
                                viewModel.playAllShuffled(playableItems)
                                onOpenNowPlaying()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (items.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.AutoMirrored.Outlined.QueueMusic,
                        title = "Playlist is empty",
                        message = "Add local tracks or saved links from Home, Explore, or Link Player.",
                        modifier = Modifier.padding(horizontal = 16.dp)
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
                                onOpenPreview(item)
                            }
                        },
                        onToggleFavourite = { viewModel.toggleFavourite(item) },
                        trailingAction = {
                            IconButton(onClick = { viewModel.removeFromPlaylist(playlistId, item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = DhunColors.TextMuted, modifier = Modifier.size(18.dp))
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
