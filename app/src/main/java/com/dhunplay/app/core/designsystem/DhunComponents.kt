package com.dhunplay.app.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.dhunplay.app.core.common.formatDuration
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.Playlist
import com.dhunplay.app.domain.model.ProviderType

/** Clean, flat surface container inspired by Spotify / NewPipe (minimal borders, no glow). */
@Composable
fun DhunCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color = DhunColors.SurfaceDark,
    borderColor: Color? = null,
    cornerRadius: Dp = 12.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val border = borderColor?.let { BorderStroke(1.dp, it) }
    if (onClick != null) {
        Surface(
            modifier = modifier.clip(shape).clickable(onClick = onClick),
            shape = shape,
            color = backgroundColor,
            border = border,
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = backgroundColor,
            border = border,
            content = content
        )
    }
}

@Composable
fun DhunArtwork(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    provider: ProviderType = ProviderType.LOCAL,
    mediaType: MediaType = MediaType.TRACK,
    cornerRadius: Dp = 8.dp
) {
    val accent = DhunColors.forProvider(provider)
    val shape = RoundedCornerShape(cornerRadius)
    val fallbackIcon = when (mediaType) {
        MediaType.VIDEO -> Icons.Rounded.VideoLibrary
        MediaType.ALBUM -> Icons.Outlined.Album
        MediaType.PLAYLIST -> Icons.AutoMirrored.Outlined.QueueMusic
        else -> Icons.Outlined.MusicNote
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(DhunColors.SurfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        if (!url.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = url,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                loading = {
                    Box(
                        modifier = Modifier.matchParentSize().background(DhunColors.SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = fallbackIcon,
                            contentDescription = null,
                            tint = DhunColors.TextMuted.copy(alpha = 0.5f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                error = {
                    Box(
                        modifier = Modifier.matchParentSize().background(DhunColors.SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = fallbackIcon,
                            contentDescription = null,
                            tint = accent.copy(alpha = 0.85f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = accent.copy(alpha = 0.8f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** NewPipe-style 16:9 video card with crisp duration badge overlay. */
@Composable
fun VideoDiscoveryCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            DhunArtwork(
                url = item.artworkUrl,
                contentDescription = item.title,
                provider = item.provider,
                mediaType = item.mediaType,
                modifier = Modifier.matchParentSize(),
                cornerRadius = 10.dp
            )
            if (item.durationMs > 0L) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                    shape = RoundedCornerShape(4.dp),
                    color = Color.Black.copy(alpha = 0.82f)
                ) {
                    Text(
                        text = formatDuration(item.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            color = DhunColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(DhunColors.forProvider(item.provider))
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

@Composable
fun ProviderBadge(
    provider: ProviderType,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val color = DhunColors.forProvider(provider)
    val label = if (compact && provider == ProviderType.LOCAL) "Local" else provider.displayName
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun CapabilityBadge(
    canPlayNatively: Boolean,
    provider: ProviderType,
    modifier: Modifier = Modifier
) {
    val color = if (canPlayNatively) DhunColors.Success else DhunColors.Warning
    val icon = if (canPlayNatively) Icons.Rounded.GraphicEq else Icons.AutoMirrored.Outlined.OpenInNew
    val text = if (canPlayNatively) "In-app playback" else "Opens in ${provider.displayName}"
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(13.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = DhunColors.TextPrimary
        )
        if (actionLabel != null && onActionClick != null) {
            TextButton(onClick = onActionClick, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalDhunAccent.current.light
                )
            }
        }
    }
}

@Composable
fun DhunPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = LocalDhunAccent.current.primary
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(999.dp), // Spotify-style pill primary CTA
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
            disabledContainerColor = DhunColors.SurfaceElevated,
            disabledContentColor = DhunColors.TextMuted
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun DhunOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(46.dp),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, DhunColors.BorderBright),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = DhunColors.TextPrimary)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

/** Spotify-style clean, dense, borderless media list row. */
@Composable
fun MediaItemRow(
    item: MediaItem,
    isFavourite: Boolean,
    isCurrentlyPlaying: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onToggleFavourite: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalDhunAccent.current
    val density = LocalDhunDensity.current
    val bgColor = when {
        isSelected -> accent.container
        isCurrentlyPlaying -> DhunColors.SurfaceDark
        else -> Color.Transparent
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = DhunSpacing.ScreenHorizontal, vertical = density.rowVerticalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            DhunArtwork(
                url = item.artworkUrl,
                contentDescription = item.title,
                provider = item.provider,
                mediaType = item.mediaType,
                modifier = Modifier.size(density.artworkSize),
                cornerRadius = 6.dp
            )
            if (isCurrentlyPlaying) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Playing",
                        tint = accent.light,
                        modifier = Modifier.size(20.dp)
                    )
                }
            } else if (isSelected) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = accent.light,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrentlyPlaying) accent.light else DhunColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(DhunColors.forProvider(item.provider))
                )
                Text(
                    text = buildString {
                        append(item.artist)
                        if (item.durationMs > 0L) append(" · ${formatDuration(item.durationMs)}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DhunColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (onToggleFavourite != null) {
            IconButton(onClick = onToggleFavourite, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavourite) "Remove favourite" else "Add favourite",
                    tint = if (isFavourite) accent.light else DhunColors.TextMuted,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        if (onAddToPlaylist != null) {
            IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.PlaylistAdd,
                    contentDescription = "Add to playlist",
                    tint = DhunColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (trailingAction != null) {
            trailingAction()
        } else if (!item.capabilities.canPlayNatively) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = "Preview / Open externally",
                tint = DhunColors.TextMuted,
                modifier = Modifier.padding(start = 4.dp).size(16.dp)
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(DhunColors.SurfaceDark)
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = DhunColors.TextMuted, modifier = Modifier.size(30.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = DhunColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = DhunColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(Modifier.height(6.dp))
            DhunPrimaryButton(text = actionLabel, onClick = onActionClick)
        }
    }
}

@Composable
fun ErrorStateCard(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    retryLabel: String? = "Retry",
    onRetry: (() -> Unit)? = null
) {
    DhunCard(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = DhunColors.Error.copy(alpha = 0.08f),
        borderColor = DhunColors.Error.copy(alpha = 0.3f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = DhunColors.Error, modifier = Modifier.size(20.dp))
                Text(text = title, style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
            }
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
            if (onRetry != null && retryLabel != null) {
                DhunOutlinedButton(text = retryLabel, onClick = onRetry)
            }
        }
    }
}

@Composable
fun LoadingCard(label: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DhunColors.SurfaceDark)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(
            color = LocalDhunAccent.current.primary,
            strokeWidth = 2.dp,
            modifier = Modifier.size(20.dp)
        )
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = DhunColors.TextSecondary)
    }
}

@Composable
fun dhunTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LocalDhunAccent.current.primary,
    unfocusedBorderColor = Color.Transparent,
    focusedContainerColor = DhunColors.SurfaceElevated,
    unfocusedContainerColor = DhunColors.SurfaceElevated,
    focusedTextColor = DhunColors.TextPrimary,
    unfocusedTextColor = DhunColors.TextPrimary,
    cursorColor = LocalDhunAccent.current.light,
    focusedPlaceholderColor = DhunColors.TextMuted,
    unfocusedPlaceholderColor = DhunColors.TextMuted
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistPickerSheet(
    playlists: List<Playlist>,
    mediaTitle: String,
    onDismiss: () -> Unit,
    onSelectPlaylist: (Playlist) -> Unit,
    onCreateNewPlaylist: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showCreateDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
            Text("Add to playlist", style = MaterialTheme.typography.titleLarge)
            Text(
                text = mediaTitle,
                style = MaterialTheme.typography.bodySmall,
                color = DhunColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DhunColors.SurfaceElevated)
                    .clickable { showCreateDialog = true }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = LocalDhunAccent.current.light)
                Text("New playlist", style = MaterialTheme.typography.titleMedium, color = LocalDhunAccent.current.light)
            }
            if (playlists.isNotEmpty()) {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(playlists, key = { it.id }) { playlist ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectPlaylist(playlist) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DhunArtwork(
                                url = playlist.artworkUrl,
                                contentDescription = playlist.name,
                                mediaType = MediaType.PLAYLIST,
                                modifier = Modifier.size(44.dp),
                                cornerRadius = 6.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(playlist.name, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${playlist.itemCount} items",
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

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { name, _ ->
                showCreateDialog = false
                onCreateNewPlaylist(name)
            }
        )
    }
}

@Composable
fun CreatePlaylistDialog(
    initialName: String = "",
    initialDescription: String = "",
    dialogTitle: String = "New Playlist",
    confirmLabel: String = "Create",
    onDismiss: () -> Unit,
    onCreate: (name: String, description: String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DhunColors.SurfaceElevated,
        titleContentColor = DhunColors.TextPrimary,
        textContentColor = DhunColors.TextSecondary,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("Playlist name") },
                    singleLine = true,
                    colors = dhunTextFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("Description (optional)") },
                    maxLines = 2,
                    colors = dhunTextFieldColors(),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name.trim(), description.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text(confirmLabel, color = LocalDhunAccent.current.light)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = DhunColors.TextSecondary)
            }
        }
    )
}

/** Compact, clean Spotify-style DhunPlay wordmark. */
@Composable
fun DhunLogoMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(LocalDhunAccent.current.primary),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = "DhunPlay",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = "DhunPlay",
            style = MaterialTheme.typography.titleLarge,
            color = DhunColors.TextPrimary,
            fontWeight = FontWeight.Bold
        )
    }
}
