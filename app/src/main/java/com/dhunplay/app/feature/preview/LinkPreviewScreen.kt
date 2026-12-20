package com.dhunplay.app.feature.preview

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.common.formatDuration
import com.dhunplay.app.core.designsystem.CapabilityBadge
import com.dhunplay.app.core.designsystem.DhunArtwork
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunOutlinedButton
import com.dhunplay.app.core.designsystem.DhunPrimaryButton
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.domain.model.MediaItem

@Composable
fun LinkPreviewScreen(
    item: MediaItem,
    isFavourite: Boolean,
    onBack: () -> Unit,
    onPlayNative: (MediaItem) -> Unit,
    onAddToQueue: (MediaItem) -> Boolean,
    onToggleFavourite: (MediaItem) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    onRecordExternalOpen: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val accent = DhunColors.forProvider(item.provider)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.22f),
                        DhunColors.AmoledBlack,
                        DhunColors.AmoledBlack
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DhunColors.TextPrimary)
                }
                Text("Link Preview", style = MaterialTheme.typography.titleMedium, color = DhunColors.TextPrimary)
                IconButton(onClick = { ExternalAppLauncher.shareLink(context, item.title, item.sourceUrl) }) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = DhunColors.TextPrimary)
                }
            }

            DhunArtwork(
                url = item.artworkUrl,
                contentDescription = item.title,
                provider = item.provider,
                mediaType = item.mediaType,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.15f),
                cornerRadius = 24.dp
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProviderBadge(item.provider)
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DhunColors.SurfaceElevated
                    ) {
                        Text(
                            item.mediaType.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = DhunColors.TextSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    if (item.durationMs > 0L) {
                        Text(
                            formatDuration(item.durationMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = DhunColors.TextMuted
                        )
                    }
                }
                Text(item.title, style = MaterialTheme.typography.headlineMedium, color = DhunColors.TextPrimary)
                Text(item.artist, style = MaterialTheme.typography.titleMedium, color = DhunColors.TextSecondary)
                if (!item.album.isNullOrBlank()) {
                    Text("Album: ${item.album}", style = MaterialTheme.typography.bodyMedium, color = DhunColors.TextMuted)
                }
            }

            CapabilityBadge(canPlayNatively = item.capabilities.canPlayNatively, provider = item.provider)

            DhunPrimaryButton(
                text = if (item.capabilities.canPlayNatively) "Play in DhunPlay" else "Open in ${item.provider.displayName}",
                icon = if (item.capabilities.canPlayNatively) Icons.Rounded.PlayArrow else Icons.Outlined.OpenInNew,
                containerColor = if (item.capabilities.canPlayNatively) DhunColors.VioletPrimary else accent,
                onClick = {
                    if (item.capabilities.canPlayNatively) {
                        onPlayNative(item)
                    } else {
                        onRecordExternalOpen(item)
                        ExternalAppLauncher.openUrl(
                            context,
                            item.capabilities.externalOpenUrl ?: item.sourceUrl,
                            item.capabilities.externalPackageName
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DhunOutlinedButton(
                    text = if (isFavourite) "Saved" else "Favourite",
                    icon = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    onClick = { onToggleFavourite(item) },
                    modifier = Modifier.weight(1f)
                )
                DhunOutlinedButton(
                    text = "Playlist",
                    icon = Icons.Outlined.PlaylistAdd,
                    onClick = { onAddToPlaylist(item) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (item.capabilities.canPlayNatively) {
                DhunOutlinedButton(
                    text = "Add to Queue",
                    icon = Icons.Outlined.QueueMusic,
                    onClick = {
                        if (onAddToQueue(item)) {
                            Toast.makeText(context, "Added to queue", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            DhunCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Playback Capabilities", style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
                    Text(item.capabilities.capabilitySummary, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
                    if (!item.description.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Description", style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.sourceUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = DhunColors.VioletBright,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(item.sourceUrl))
                            Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy link", tint = DhunColors.TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
