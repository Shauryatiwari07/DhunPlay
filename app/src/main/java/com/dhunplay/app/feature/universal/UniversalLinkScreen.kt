package com.dhunplay.app.feature.universal

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.core.designsystem.SectionHeader
import com.dhunplay.app.core.designsystem.dhunTextFieldColors
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.ProviderType

@Composable
fun UniversalLinkScreen(
    initialUrl: String? = null,
    onConsumeInitialUrl: () -> Unit = {},
    onOpenNowPlaying: () -> Unit,
    onOpenFullPreview: (MediaItem) -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: UniversalLinkViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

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
            top = 18.dp,
            bottom = 160.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Universal Link Player",
                    style = MaterialTheme.typography.headlineMedium,
                    color = DhunColors.TextPrimary
                )
                Text(
                    "Paste any supported link to identify the platform, fetch metadata, and check playback options.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DhunColors.TextSecondary
                )
            }
        }

        // Input Card
        item {
            DhunCard(borderColor = DhunColors.BorderBright, cornerRadius = 20.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = state.inputUrl,
                        onValueChange = viewModel::onInputChanged,
                        placeholder = { Text("https://open.spotify.com/track/... or YouTube URL") },
                        leadingIcon = {
                            Icon(Icons.Outlined.Link, contentDescription = null, tint = DhunColors.VioletBright)
                        },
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Live auto-detection feedback
                    AnimatedVisibility(visible = state.validationHint != null) {
                        val provider = state.detectedProvider
                        val isUnknown = provider == ProviderType.UNKNOWN || provider == null
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (provider != null && provider != ProviderType.UNKNOWN) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = DhunColors.Success, modifier = Modifier.size(16.dp))
                                ProviderBadge(provider, compact = true)
                            } else {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = if (isUnknown) DhunColors.Warning else DhunColors.Info, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = state.validationHint.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (provider == ProviderType.UNKNOWN) DhunColors.Warning else DhunColors.TextSecondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DhunOutlinedButton(
                            text = "Paste",
                            icon = Icons.Outlined.ContentPaste,
                            onClick = {
                                val text = clipboard.getText()?.text
                                if (text.isNullOrBlank()) {
                                    Toast.makeText(context, "Clipboard is empty.", Toast.LENGTH_SHORT).show()
                                } else {
                                    viewModel.pasteAndResolve(text)
                                }
                            },
                            modifier = Modifier.weight(0.45f)
                        )
                        DhunPrimaryButton(
                            text = "Resolve",
                            icon = Icons.Rounded.AutoFixHigh,
                            onClick = viewModel::resolveCurrentInput,
                            enabled = state.inputUrl.isNotBlank() && state.resolverState !is ResolverUiState.Resolving,
                            modifier = Modifier.weight(0.55f)
                        )
                    }

                    Text(
                        "Privacy: DhunPlay only reads your clipboard when you tap Paste.",
                        style = MaterialTheme.typography.labelSmall,
                        color = DhunColors.TextMuted
                    )
                }
            }
        }

        // Supported platforms chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Supported Platforms", style = MaterialTheme.typography.labelLarge, color = DhunColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProviderBadge(ProviderType.YOUTUBE)
                    ProviderBadge(ProviderType.SPOTIFY)
                    ProviderBadge(ProviderType.SOUNDCLOUD)
                    ProviderBadge(ProviderType.LOCAL, compact = true)
                }
            }
        }

        // Resolution Result
        item {
            when (val res = state.resolverState) {
                is ResolverUiState.Idle -> Unit
                is ResolverUiState.Resolving -> LoadingCard("Identifying platform and fetching metadata...")
                is ResolverUiState.Resolved -> {
                    when (val result = res.result) {
                        is MediaResult.Playable -> {
                            ResolvedMediaPreviewCard(
                                item = result.media,
                                note = "Ready for native playback with background audio, notification, and lock-screen controls.",
                                isFavourite = result.media.id in state.favouriteIds,
                                onPrimaryAction = {
                                    viewModel.playItem(result.media)
                                    onOpenNowPlaying()
                                },
                                onOpenFullPreview = { onOpenFullPreview(result.media) },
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
                            ResolvedMediaPreviewCard(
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
                                onOpenFullPreview = { onOpenFullPreview(result.media) },
                                onAddToQueue = null,
                                onToggleFavourite = { viewModel.toggleFavourite(result.media) },
                                onAddToPlaylist = { onAddToPlaylist(result.media) },
                                onShare = { ExternalAppLauncher.shareLink(context, result.media.title, result.media.sourceUrl) }
                            )
                        }
                        is MediaResult.AuthenticationRequired -> {
                            ErrorStateCard(
                                title = "Sign in required (${result.provider.displayName})",
                                message = result.reason,
                                retryLabel = "Open Settings",
                                onRetry = onNavigateToSettings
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
                                retryLabel = if (result.retryable) "Try Again" else null,
                                onRetry = if (result.retryable) viewModel::resolveCurrentInput else null
                            )
                        }
                    }
                }
            }
        }

        // Recently Resolved Links
        if (state.recentLinks.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(title = "Recently Resolved", modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::clearRecentLinks) {
                        Text("Clear", color = DhunColors.TextSecondary)
                    }
                }
            }
            items(state.recentLinks, key = { it.id }) { entry ->
                DhunCard(onClick = { viewModel.resolveUrl(entry.url) }, cornerRadius = 14.dp) {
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
                            Text(
                                entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = DhunColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                entry.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = DhunColors.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                ProviderBadge(entry.provider, compact = true)
                                Text(entry.statusLabel, style = MaterialTheme.typography.labelSmall, color = DhunColors.TextMuted)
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
}

@Composable
private fun ResolvedMediaPreviewCard(
    item: MediaItem,
    note: String,
    isFavourite: Boolean,
    onPrimaryAction: () -> Unit,
    onOpenFullPreview: () -> Unit,
    onAddToQueue: (() -> Unit)?,
    onToggleFavourite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShare: () -> Unit
) {
    val accent = DhunColors.forProvider(item.provider)
    DhunCard(
        onClick = onOpenFullPreview,
        borderColor = accent.copy(alpha = 0.45f),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                DhunArtwork(
                    url = item.artworkUrl,
                    contentDescription = item.title,
                    provider = item.provider,
                    mediaType = item.mediaType,
                    modifier = Modifier.size(88.dp),
                    cornerRadius = 14.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ProviderBadge(item.provider, compact = true)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DhunColors.SurfaceElevated
                        ) {
                            Text(
                                item.mediaType.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = DhunColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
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
                            if (item.durationMs > 0L) append(" • ${formatDuration(item.durationMs)}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = DhunColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            CapabilityBadge(canPlayNatively = item.capabilities.canPlayNatively, provider = item.provider)

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DhunColors.SurfaceElevated,
                border = BorderStroke(1.dp, DhunColors.BorderSubtle)
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodySmall,
                    color = DhunColors.TextSecondary,
                    modifier = Modifier.fillMaxWidth().padding(12.dp)
                )
            }

            DhunPrimaryButton(
                text = if (item.capabilities.canPlayNatively) "Play in DhunPlay" else "Open in ${item.provider.displayName}",
                icon = if (item.capabilities.canPlayNatively) Icons.Rounded.PlayArrow else Icons.Outlined.OpenInNew,
                containerColor = if (item.capabilities.canPlayNatively) DhunColors.VioletPrimary else accent,
                onClick = onPrimaryAction,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                IconButton(onClick = onToggleFavourite) {
                    Icon(
                        imageVector = if (isFavourite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favourite",
                        tint = if (isFavourite) DhunColors.VioletBright else DhunColors.TextSecondary
                    )
                }
                IconButton(onClick = onAddToPlaylist) {
                    Icon(Icons.Outlined.PlaylistAdd, contentDescription = "Add to playlist", tint = DhunColors.TextSecondary)
                }
                if (onAddToQueue != null) {
                    IconButton(onClick = onAddToQueue) {
                        Icon(Icons.Outlined.QueueMusic, contentDescription = "Add to queue", tint = DhunColors.TextSecondary)
                    }
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = DhunColors.TextSecondary)
                }
                TextButton(onClick = onOpenFullPreview) {
                    Text("Details", color = DhunColors.VioletBright)
                }
            }
        }
    }
}
