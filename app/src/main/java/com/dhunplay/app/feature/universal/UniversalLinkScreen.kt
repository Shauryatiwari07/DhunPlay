package com.dhunplay.app.feature.universal

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.PlaylistAdd
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.common.formatDuration
import com.dhunplay.app.core.designsystem.CapabilityBadge
import com.dhunplay.app.core.designsystem.DhunArtwork
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunOutlinedButton
import com.dhunplay.app.core.designsystem.DhunPrimaryButton
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.ErrorStateCard
import com.dhunplay.app.core.designsystem.LoadingCard
import com.dhunplay.app.core.designsystem.LocalDhunAccent
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.core.designsystem.dhunTextFieldColors
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.ProviderType

/**
 * Clean Universal Link Player:
 * - Paste or receive shared links (ACTION_SEND / ACTION_VIEW)
 * - Auto-validates and identifies provider & media type
 * - ALWAYS shows media preview + capability check BEFORE any playback or handoff
 * - Zero immediate redirects!
 */
@Composable
fun UniversalLinkScreen(
    initialUrl: String? = null,
    onConsumeInitialUrl: () -> Unit = {},
    onOpenNowPlaying: () -> Unit,
    onOpenFullPreview: (MediaItem) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: UniversalLinkViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val accent = LocalDhunAccent.current

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            viewModel.resolveUrl(initialUrl)
            onConsumeInitialUrl()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = DhunSpacing.ScreenHorizontal,
            end = DhunSpacing.ScreenHorizontal,
            top = 14.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Link Player", style = MaterialTheme.typography.headlineMedium, color = DhunColors.TextPrimary)
                Text(
                    "Paste a YouTube, Spotify, or SoundCloud link",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DhunColors.TextSecondary
                )
            }
        }

        // Input area
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.inputUrl,
                    onValueChange = viewModel::onInputChanged,
                    placeholder = { Text("https://open.spotify.com/track/...") },
                    leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null, tint = accent.light) },
                    trailingIcon = {
                        if (state.inputUrl.isNotBlank()) {
                            IconButton(onClick = viewModel::clearInput) {
                                Icon(Icons.Outlined.Clear, contentDescription = "Clear", tint = DhunColors.TextSecondary)
                            }
                        }
                    },
                    minLines = 2,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(onGo = { viewModel.resolveCurrentInput() }),
                    colors = dhunTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(visible = state.validationHint != null) {
                    val provider = state.detectedProvider
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (provider != null && provider != ProviderType.UNKNOWN) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DhunColors.Success, modifier = Modifier.size(16.dp))
                            ProviderBadge(provider, compact = true)
                        } else {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = DhunColors.Warning, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = state.validationHint.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (provider == ProviderType.UNKNOWN) DhunColors.Warning else DhunColors.TextSecondary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DhunOutlinedButton(
                        text = "Paste",
                        icon = Icons.Outlined.ContentPaste,
                        onClick = {
                            val text = clipboard.getText()?.text
                            if (text.isNullOrBlank()) {
                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                            } else {
                                viewModel.pasteAndResolve(text)
                            }
                        },
                        modifier = Modifier.weight(0.42f)
                    )
                    DhunPrimaryButton(
                        text = "Preview Link",
                        icon = Icons.Rounded.PlayArrow,
                        onClick = viewModel::resolveCurrentInput,
                        enabled = state.inputUrl.isNotBlank() && state.resolverState !is ResolverUiState.Resolving,
                        modifier = Modifier.weight(0.58f)
                    )
                }
            }
        }

        // Result Preview (explicit user choice before play or handoff)
        item {
            when (val res = state.resolverState) {
                is ResolverUiState.Idle -> Unit
                is ResolverUiState.Resolving -> LoadingCard("Fetching media preview...")
                is ResolverUiState.Resolved -> {
                    when (val result = res.result) {
                        is MediaResult.Playable -> {
                            LinkPreviewInlineCard(
                                item = result.media,
                                note = "Ready for native playback inside DhunPlay with background audio and lock-screen controls.",
                                isFavourite = result.media.id in state.favouriteIds,
                                onPrimaryAction = {
                                    viewModel.playItem(result.media)
                                    onOpenNowPlaying()
                                },
                                onOpenDetails = { onOpenFullPreview(result.media) },
                                onAddToQueue = {
                                    if (viewModel.addToQueue(result.media)) {
                                        Toast.makeText(context, "Added to queue", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onToggleFavourite = { viewModel.toggleFavourite(result.media) },
                                onAddToPlaylist = { onAddToPlaylist(result.media) },
                                onShare = { ExternalAppLauncher.shareLink(context, result.media.title, result.media.sourceUrl) }
                            )
                        }
                        is MediaResult.ExternalOnly -> {
                            LinkPreviewInlineCard(
                                item = result.media,
                                note = result.reason,
                                isFavourite = result.media.id in state.favouriteIds,
                                onPrimaryAction = {
                                    viewModel.recordExternalOpen(result.media)
                                    ExternalAppLauncher.openUrl(
                                        context,
                                        result.media.capabilities.externalOpenUrl ?: result.media.sourceUrl,
                                        result.media.capabilities.externalPackageName
                                    )
                                },
                                onOpenDetails = { onOpenFullPreview(result.media) },
                                onAddToQueue = null,
                                onToggleFavourite = { viewModel.toggleFavourite(result.media) },
                                onAddToPlaylist = { onAddToPlaylist(result.media) },
                                onShare = { ExternalAppLauncher.shareLink(context, result.media.title, result.media.sourceUrl) }
                            )
                        }
                        is MediaResult.AuthenticationRequired -> {
                            ErrorStateCard(
                                title = "Sign in required",
                                message = result.reason,
                                retryLabel = "Open Settings",
                                onRetry = onOpenSettings
                            )
                        }
                        is MediaResult.Unsupported -> {
                            ErrorStateCard(
                                title = result.error.userTitle,
                                message = result.error.userMessage,
                                retryLabel = null,
                                onRetry = null
                            )
                        }
                        is MediaResult.Unavailable -> {
                            ErrorStateCard(
                                title = result.error.userTitle,
                                message = result.error.userMessage,
                                retryLabel = "Open Original Link",
                                onRetry = { ExternalAppLauncher.openUrl(context, result.url) }
                            )
                        }
                        is MediaResult.Failed -> {
                            ErrorStateCard(
                                title = result.error.userTitle,
                                message = result.error.userMessage,
                                retryLabel = if (result.retryable) "Retry" else null,
                                onRetry = if (result.retryable) viewModel::resolveCurrentInput else null
                            )
                        }
                    }
                }
            }
        }

        // Recent Links
        if (state.recentLinks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Links", style = MaterialTheme.typography.titleLarge, color = DhunColors.TextPrimary)
                    TextButton(onClick = viewModel::clearRecentLinks) {
                        Text("Clear", color = DhunColors.TextSecondary)
                    }
                }
            }
            items(state.recentLinks, key = { it.id }) { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { viewModel.resolveUrl(entry.url) }
                        .padding(vertical = 6.dp),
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
                                color = DhunColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.deleteRecentLink(entry.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove", tint = DhunColors.TextMuted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LinkPreviewInlineCard(
    item: MediaItem,
    note: String,
    isFavourite: Boolean,
    onPrimaryAction: () -> Unit,
    onOpenDetails: () -> Unit,
    onAddToQueue: (() -> Unit)?,
    onToggleFavourite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit
) {
    val providerColor = DhunColors.forProvider(item.provider)
    DhunCard(
        onClick = onOpenDetails,
        backgroundColor = DhunColors.SurfaceDark,
        cornerRadius = 14.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                DhunArtwork(
                    url = item.artworkUrl,
                    contentDescription = item.title,
                    provider = item.provider,
                    mediaType = item.mediaType,
                    modifier = Modifier.size(84.dp),
                    cornerRadius = 8.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    ProviderBadge(item.provider, compact = true)
                    Text(
                        item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = DhunColors.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        buildString {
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

            CapabilityBadge(canPlayNatively = item.capabilities.canPlayNatively, provider = item.provider)

            Text(text = note, style = MaterialTheme.typography.bodySmall, color = DhunColors.TextSecondary)

            DhunPrimaryButton(
                text = if (item.capabilities.canPlayNatively) "Play Now" else "Open in ${item.provider.displayName}",
                icon = if (item.capabilities.canPlayNatively) Icons.Rounded.PlayArrow else Icons.AutoMirrored.Outlined.OpenInNew,
                containerColor = if (item.capabilities.canPlayNatively) LocalDhunAccent.current.primary else providerColor,
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                IconButton(onClick = onToggleFavourite) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Save to library",
                        tint = if (isFavourite) LocalDhunAccent.current.light else DhunColors.TextSecondary
                    )
                }
                IconButton(onClick = onAddToPlaylist) {
                    Icon(Icons.AutoMirrored.Outlined.PlaylistAdd, contentDescription = "Add to playlist", tint = DhunColors.TextSecondary)
                }
                if (onAddToQueue != null) {
                    IconButton(onClick = onAddToQueue) {
                        Icon(Icons.AutoMirrored.Outlined.QueueMusic, contentDescription = "Add to queue", tint = DhunColors.TextSecondary)
                    }
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = DhunColors.TextSecondary)
                }
                TextButton(onClick = onOpenDetails) {
                    Text("Full Preview", color = LocalDhunAccent.current.light)
                }
            }
        }
    }
}
