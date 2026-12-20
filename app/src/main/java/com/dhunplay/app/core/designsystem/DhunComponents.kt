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
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.rounded.Add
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
import androidx.compose.ui.graphics.Brush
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

@Composable
fun DhunCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color = DhunColors.SurfaceDark,
    borderColor: Color = DhunColors.BorderSubtle,
    cornerRadius: Dp = 18.dp,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    if (onClick != null) {
        Surface(
            modifier = modifier.clip(shape).clickable(onClick = onClick),
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(1.dp, borderColor),
            content = content
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(1.dp, borderColor),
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
    cornerRadius: Dp = 12.dp
) {
    val accent = DhunColors.forProvider(provider)
    val shape = RoundedCornerShape(cornerRadius)
    val fallbackIcon = when (mediaType) {
        MediaType.VIDEO -> Icons.Rounded.VideoLibrary
        MediaType.ALBUM -> Icons.Outlined.Album
        MediaType.PLAYLIST -> Icons.Outlined.QueueMusic
        else -> Icons.Outlined.MusicNote
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.25f),
                        DhunColors.SurfaceElevated
                    )
                )
            ),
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
                            tint = accent.copy(alpha = 0.55f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                },
                error = {
                    Box(
                        modifier = Modifier.matchParentSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = fallbackIcon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            )
        } else {
            Icon(
                imageVector = fallbackIcon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp)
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
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 3.dp),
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
}

@Composable
fun CapabilityBadge(
    canPlayNatively: Boolean,
    provider: ProviderType,
    modifier: Modifier = Modifier
) {
    val color = if (canPlayNatively) DhunColors.Success else DhunColors.Warning
    val icon = if (canPlayNatively) Icons.Rounded.GraphicEq else Icons.Outlined.OpenInNew
    val text = if (canPlayNatively) "Native Audio" else "Open in ${provider.displayName}"
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(12.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1
            )
        }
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
            TextButton(onClick = onActionClick, contentPadding = PaddingValues(horizontal = 8.dp)) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = DhunColors.VioletBright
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
    containerColor: Color = DhunColors.VioletPrimary
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = Color.White,
            disabledContainerColor = DhunColors.SurfaceElevated,
            disabledContentColor = DhunColors.TextMuted
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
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
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DhunColors.BorderBright),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = DhunColors.TextPrimary)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun MediaItemRow(
    item: MediaItem,
    isFavourite: Boolean,
    isCurrentlyPlaying: Boolean = false,
    onClick: () -> Unit,
    onToggleFavourite: (() -> Unit)? = null,
    onAddToPlaylist: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val bgColor = if (isCurrentlyPlaying) DhunColors.VioletGlow else Color.Transparent
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box {
            DhunArtwork(
                url = item.artworkUrl,
                contentDescription = item.title,
                provider = item.provider,
                mediaType = item.mediaType,
                modifier = Modifier.size(54.dp),
                cornerRadius = 10.dp
            )
            if (isCurrentlyPlaying) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Playing",
                        tint = DhunColors.VioletBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrentlyPlaying) DhunColors.VioletBright else DhunColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DhunColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (item.durationMs > 0L) {
                    Text(
                        text = "• ${formatDuration(item.durationMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = DhunColors.TextMuted,
                        maxLines = 1
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                ProviderBadge(provider = item.provider, compact = true)
                if (!item.capabilities.canPlayNatively) {
                    Text(
                        text = item.mediaType.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = DhunColors.TextMuted
                    )
                }
            }
        }
        if (onToggleFavourite != null) {
            IconButton(onClick = onToggleFavourite, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (isFavourite) "Remove favourite" else "Add favourite",
                    tint = if (isFavourite) DhunColors.VioletBright else DhunColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        if (onAddToPlaylist != null) {
            IconButton(onClick = onAddToPlaylist, modifier = Modifier.size(38.dp)) {
                Icon(
                    imageVector = Icons.Outlined.PlaylistAdd,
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
                imageVector = Icons.Outlined.OpenInNew,
                contentDescription = "Open externally",
                tint = DhunColors.TextMuted,
                modifier = Modifier.padding(end = 4.dp).size(18.dp)
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Play",
                tint = DhunColors.VioletBright,
                modifier = Modifier.padding(end = 2.dp).size(22.dp)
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
    DhunCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(DhunColors.VioletGlow),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = DhunColors.VioletBright, modifier = Modifier.size(28.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = DhunColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = DhunColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(Modifier.height(4.dp))
                DhunPrimaryButton(text = actionLabel, onClick = onActionClick)
            }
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
        borderColor = DhunColors.Error.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = DhunColors.Error, modifier = Modifier.size(22.dp))
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = DhunColors.TextPrimary)
            }
            Text(text = message, style = MaterialTheme.typography.bodyMedium, color = DhunColors.TextSecondary)
            if (onRetry != null && retryLabel != null) {
                Spacer(Modifier.height(4.dp))
                DhunOutlinedButton(text = retryLabel, onClick = onRetry)
            }
        }
    }
}

@Composable
fun LoadingCard(label: String, modifier: Modifier = Modifier) {
    DhunCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                color = DhunColors.VioletPrimary,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(24.dp)
            )
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = DhunColors.TextSecondary)
        }
    }
}

@Composable
fun dhunTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = DhunColors.VioletPrimary,
    unfocusedBorderColor = DhunColors.BorderSubtle,
    focusedContainerColor = DhunColors.SurfaceDark,
    unfocusedContainerColor = DhunColors.SurfaceDark,
    focusedTextColor = DhunColors.TextPrimary,
    unfocusedTextColor = DhunColors.TextPrimary,
    cursorColor = DhunColors.VioletBright,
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
            Text("Add to Playlist", style = MaterialTheme.typography.titleLarge)
            Text(
                text = mediaTitle,
                style = MaterialTheme.typography.bodyMedium,
                color = DhunColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            DhunCard(
                onClick = { showCreateDialog = true },
                backgroundColor = DhunColors.VioletGlow,
                borderColor = DhunColors.VioletPrimary.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = DhunColors.VioletBright)
                    Text("Create new playlist", style = MaterialTheme.typography.titleMedium, color = DhunColors.VioletBright)
                }
            }
            if (playlists.isEmpty()) {
                Text(
                    "No playlists yet. Create one to organize tracks and links across providers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DhunColors.TextMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(playlists, key = { it.id }) { playlist ->
                        DhunCard(onClick = { onSelectPlaylist(playlist) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                DhunArtwork(
                                    url = playlist.artworkUrl,
                                    contentDescription = playlist.name,
                                    mediaType = MediaType.PLAYLIST,
                                    modifier = Modifier.size(44.dp),
                                    cornerRadius = 8.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(playlist.name, style = MaterialTheme.typography.titleMedium)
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
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("Description (optional)") },
                    maxLines = 2,
                    colors = dhunTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name.trim(), description.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text(confirmLabel, color = DhunColors.VioletBright)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = DhunColors.TextSecondary)
            }
        }
    )
}

@Composable
fun DhunLogoMark(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(DhunColors.VioletPrimary, DhunColors.VioletDeep)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = "DhunPlay logo",
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Column {
            Text(
                text = "DhunPlay",
                style = MaterialTheme.typography.titleLarge,
                color = DhunColors.TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "All Your Music. One Experience.",
                style = MaterialTheme.typography.labelSmall,
                color = DhunColors.VioletBright
            )
        }
    }
}
