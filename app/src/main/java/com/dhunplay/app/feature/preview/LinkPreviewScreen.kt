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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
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
import com.dhunplay.app.core.designsystem.LocalDhunAccent
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackRouteDecision
import com.dhunplay.app.playback.ProviderPlaybackRouter

@Composable
fun LinkPreviewScreen(
    item: MediaItem,
    isFavourite: Boolean,
    isSpotifyAppInstalled: Boolean,
    isSpotifyPremium: Boolean,
    onBack: () -> Unit,
    onExecuteRoute: (PlaybackRouteDecision) -> Unit,
    onAddToQueue: (MediaItem) -> Boolean,
    onToggleFavourite: (MediaItem) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val providerColor = DhunColors.forProvider(item.provider)
    val aspect = if (item.mediaType == MediaType.VIDEO) 16f / 9f else 1.1f

    val route = ProviderPlaybackRouter.route(
        item = item,
        isSpotifyAppInstalled = isSpotifyAppInstalled,
        isSpotifyPremium = isSpotifyPremium
    )
    val playsInApp = route is PlaybackRouteDecision.PlayMedia3Local || route is PlaybackRouteDecision.PlayYouTubeEmbedded

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        providerColor.copy(alpha = 0.16f),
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
                .padding(top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DhunColors.TextPrimary)
                }
                Text("Preview", style = MaterialTheme.typography.titleMedium, color = DhunColors.TextPrimary)
                IconButton(onClick = { ExternalAppLauncher.shareLink(context, item.title, item.sourceUrl) }) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = DhunColors.TextPrimary)
                }
            }

            DhunArtwork(
                url = item.artworkUrl,
                contentDescription = item.title,
                provider = item.provider,
                mediaType = item.mediaType,
                modifier = Modifier.fillMaxWidth().aspectRatio(aspect),
                cornerRadius = 12.dp
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProviderBadge(item.provider)
                    Text(item.mediaType.displayName, style = MaterialTheme.typography.labelMedium, color = DhunColors.TextSecondary)
                    if (item.durationMs > 0L) {
                        Text("· ${formatDuration(item.durationMs)}", style = MaterialTheme.typography.labelMedium, color = DhunColors.TextMuted)
                    }
                }
                Text(item.title, style = MaterialTheme.typography.headlineMedium, color = DhunColors.TextPrimary)
                Text(item.artist, style = MaterialTheme.typography.titleMedium, color = DhunColors.TextSecondary)
                if (!item.album.isNullOrBlank()) {
                    Text(item.album, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextMuted)
                }
            }

            CapabilityBadge(canPlayNatively = playsInApp, provider = item.provider)

            // Primary provider-aware action (Play in DhunPlay / Play through Spotify / Open in <Provider>)
            DhunPrimaryButton(
                text = route.actionLabel,
                icon = if (playsInApp || route is PlaybackRouteDecision.PlayViaSpotify) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Outlined.OpenInNew,
                containerColor = if (route is PlaybackRouteDecision.PlayMedia3Local) LocalDhunAccent.current.primary else providerColor,
                onClick = { onExecuteRoute(route) },
                modifier = Modifier.fillMaxWidth()
            )

            // Secondary explicit "Open in <Provider>" when playing inside embedded YouTube player
            if (route is PlaybackRouteDecision.PlayYouTubeEmbedded) {
                DhunOutlinedButton(
                    text = "Open in YouTube",
                    icon = Icons.AutoMirrored.Outlined.OpenInNew,
                    onClick = {
                        ExternalAppLauncher.openUrl(context, item.sourceUrl, item.provider.officialPackage)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DhunOutlinedButton(
                    text = if (isFavourite) "Saved" else "Save",
                    icon = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                    onClick = { onToggleFavourite(item) },
                    modifier = Modifier.weight(1f)
                )
                DhunOutlinedButton(
                    text = "Playlist",
                    icon = Icons.AutoMirrored.Outlined.PlaylistAdd,
                    onClick = { onAddToPlaylist(item) },
                    modifier = Modifier.weight(1f)
                )
            }

            if (item.capabilities.canPlayNatively) {
                DhunOutlinedButton(
                    text = "Add to Queue",
                    icon = Icons.AutoMirrored.Outlined.QueueMusic,
                    onClick = {
                        if (onAddToQueue(item)) {
                            Toast.makeText(context, "Added to queue", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            DhunCard {
                Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Playback details", style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
                    Text(
                        when (route) {
                            is PlaybackRouteDecision.PlayMedia3Local -> item.capabilities.capabilitySummary
                            is PlaybackRouteDecision.PlayYouTubeEmbedded ->
                                "Plays inside DhunPlay via the official YouTube IFrame Player. If the owner blocks embedding, tap Open in YouTube."
                            is PlaybackRouteDecision.PlayViaSpotify -> route.reason
                            is PlaybackRouteDecision.OpenExternally -> route.reason
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DhunColors.TextSecondary
                    )
                    if (!item.description.isNullOrBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextMuted)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = item.sourceUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalDhunAccent.current.light,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(item.sourceUrl))
                            Toast.makeText(context, "Copied link", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", tint = DhunColors.TextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
