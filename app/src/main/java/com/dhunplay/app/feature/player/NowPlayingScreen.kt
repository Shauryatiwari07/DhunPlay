package com.dhunplay.app.feature.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.common.formatDuration
import com.dhunplay.app.core.designsystem.DhunArtwork
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.EmptyStateCard
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.PlaybackState
import com.dhunplay.app.domain.model.RepeatMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(
    state: PlaybackState,
    isFavourite: Boolean,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onToggleFavourite: (MediaItem) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    onJumpToQueueIndex: (Int) -> Unit,
    onRemoveFromQueue: (Int) -> Unit,
    onClearQueue: () -> Unit
) {
    val context = LocalContext.current
    val media = state.currentMedia
    var showQueue by remember { mutableStateOf(false) }
    var showSpeedMenu by remember { mutableStateOf(false) }
    var isDragging by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(0f) }

    val targetAccent = if (media != null) DhunColors.forProvider(media.provider) else DhunColors.VioletPrimary
    val animatedAccent by animateColorAsState(targetAccent, label = "player_accent")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        animatedAccent.copy(alpha = 0.28f),
                        DhunColors.CharcoalBase,
                        DhunColors.AmoledBlack
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Close player", tint = DhunColors.TextPrimary, modifier = Modifier.size(30.dp))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("NOW PLAYING", style = MaterialTheme.typography.labelSmall, color = DhunColors.TextMuted)
                    if (media != null) {
                        Text(media.provider.displayName, style = MaterialTheme.typography.labelMedium, color = animatedAccent)
                    }
                }
                IconButton(onClick = { showQueue = true }) {
                    Icon(Icons.Outlined.QueueMusic, contentDescription = "Queue", tint = DhunColors.TextPrimary)
                }
            }

            if (media == null) {
                EmptyStateCard(
                    icon = Icons.Rounded.GraphicEq,
                    title = "Nothing playing right now",
                    message = "Select a local song from Home or Library to start listening with full background controls.",
                    actionLabel = "Close Player",
                    onActionClick = onDismiss
                )
                Spacer(Modifier.height(24.dp))
            } else {
                // Artwork
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    DhunArtwork(
                        url = media.artworkUrl,
                        contentDescription = media.title,
                        provider = media.provider,
                        mediaType = media.mediaType,
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .aspectRatio(1f),
                        cornerRadius = 26.dp
                    )
                }

                // Metadata + Favourite
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = media.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = DhunColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = media.artist,
                                style = MaterialTheme.typography.titleMedium,
                                color = DhunColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(2.dp))
                            ProviderBadge(media.provider, compact = true)
                        }
                        IconButton(onClick = { onToggleFavourite(media) }) {
                            Icon(
                                imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Toggle favourite",
                                tint = if (isFavourite) DhunColors.VioletBright else DhunColors.TextSecondary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    // Progress Slider
                    Column {
                        val sliderValue = if (isDragging) dragProgress else state.progress
                        Slider(
                            value = sliderValue,
                            onValueChange = {
                                isDragging = true
                                dragProgress = it
                            },
                            onValueChangeFinished = {
                                isDragging = false
                                onSeekTo((dragProgress * state.durationMs).toLong())
                            },
                            colors = SliderDefaults.colors(
                                thumbColor = animatedAccent,
                                activeTrackColor = animatedAccent,
                                inactiveTrackColor = DhunColors.BorderBright
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            val displayPos = if (isDragging) (dragProgress * state.durationMs).toLong() else state.positionMs
                            Text(formatDuration(displayPos), style = MaterialTheme.typography.labelSmall, color = DhunColors.TextSecondary)
                            Text(formatDuration(state.durationMs), style = MaterialTheme.typography.labelSmall, color = DhunColors.TextSecondary)
                        }
                    }

                    // Transport Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onToggleShuffle) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (state.shuffleEnabled) animatedAccent else DhunColors.TextMuted
                            )
                        }
                        IconButton(onClick = onPrevious, modifier = Modifier.size(54.dp)) {
                            Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = DhunColors.TextPrimary, modifier = Modifier.size(36.dp))
                        }
                        Surface(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onTogglePlayPause),
                            shape = CircleShape,
                            color = DhunColors.VioletPrimary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        IconButton(onClick = onNext, modifier = Modifier.size(54.dp)) {
                            Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = DhunColors.TextPrimary, modifier = Modifier.size(36.dp))
                        }
                        IconButton(onClick = onCycleRepeat) {
                            Icon(
                                imageVector = if (state.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                contentDescription = "Repeat mode",
                                tint = if (state.repeatMode != RepeatMode.OFF) animatedAccent else DhunColors.TextMuted
                            )
                        }
                    }

                    // Bottom Action Strip
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            TextButton(onClick = { showSpeedMenu = true }) {
                                Icon(Icons.Outlined.Speed, contentDescription = null, tint = DhunColors.TextSecondary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("${state.playbackSpeed}x", color = DhunColors.TextSecondary)
                            }
                            DropdownMenu(
                                expanded = showSpeedMenu,
                                onDismissRequest = { showSpeedMenu = false },
                                containerColor = DhunColors.SurfaceElevated
                            ) {
                                listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                                    DropdownMenuItem(
                                        text = { Text("${speed}x", color = DhunColors.TextPrimary) },
                                        onClick = {
                                            showSpeedMenu = false
                                            onSetSpeed(speed)
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { onAddToPlaylist(media) }) {
                            Icon(Icons.Outlined.PlaylistAdd, contentDescription = "Add to playlist", tint = DhunColors.TextSecondary)
                        }
                        IconButton(onClick = { showQueue = true }) {
                            Icon(Icons.Outlined.QueueMusic, contentDescription = "Open queue", tint = DhunColors.TextSecondary)
                        }
                        IconButton(onClick = { ExternalAppLauncher.shareLink(context, media.title, media.sourceUrl) }) {
                            Icon(Icons.Outlined.Share, contentDescription = "Share", tint = DhunColors.TextSecondary)
                        }
                    }
                }
            }
        }
    }

    if (showQueue) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            sheetState = sheetState,
            containerColor = DhunColors.SurfaceDark,
            contentColor = DhunColors.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Playback Queue (${state.queue.size})", style = MaterialTheme.typography.titleLarge)
                    if (state.queue.isNotEmpty()) {
                        TextButton(onClick = onClearQueue) {
                            Text("Clear", color = DhunColors.Error)
                        }
                    }
                }
                if (state.queue.isEmpty()) {
                    Text("Your queue is empty.", style = MaterialTheme.typography.bodyMedium, color = DhunColors.TextMuted)
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(state.queue) { index, item ->
                            val isCurrent = index == state.currentIndex
                            DhunCard(
                                onClick = { onJumpToQueueIndex(index) },
                                backgroundColor = if (isCurrent) DhunColors.VioletGlow else DhunColors.SurfaceElevated,
                                borderColor = if (isCurrent) DhunColors.VioletPrimary else DhunColors.BorderSubtle
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    DhunArtwork(
                                        url = item.artworkUrl,
                                        contentDescription = item.title,
                                        provider = item.provider,
                                        modifier = Modifier.size(42.dp),
                                        cornerRadius = 8.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isCurrent) DhunColors.VioletBright else DhunColors.TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            item.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DhunColors.TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onRemoveFromQueue(index) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Outlined.Close, contentDescription = "Remove from queue", tint = DhunColors.TextMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
