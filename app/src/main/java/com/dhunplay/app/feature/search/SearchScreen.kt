package com.dhunplay.app.feature.search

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunSpacing
import com.dhunplay.app.core.designsystem.EmptyStateCard
import com.dhunplay.app.core.designsystem.LoadingCard
import com.dhunplay.app.core.designsystem.MediaItemRow
import com.dhunplay.app.core.designsystem.SectionHeader
import com.dhunplay.app.core.designsystem.dhunTextFieldColors
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.ProviderType

@Composable
fun SearchScreen(
    currentMediaId: String?,
    onOpenNowPlaying: () -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    onNavigateToUniversal: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val providers: List<Pair<String, ProviderType?>> = listOf(
        "All" to null,
        "Local" to ProviderType.LOCAL,
        "YouTube" to ProviderType.YOUTUBE,
        "Spotify" to ProviderType.SPOTIFY,
        "SoundCloud" to ProviderType.SOUNDCLOUD
    )

    val mediaTypes: List<Pair<String, MediaType?>> = listOf(
        "All Types" to null,
        "Songs" to MediaType.TRACK,
        "Videos" to MediaType.VIDEO,
        "Albums" to MediaType.ALBUM,
        "Artists" to MediaType.ARTIST,
        "Playlists" to MediaType.PLAYLIST
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = DhunSpacing.ScreenHorizontal,
            end = DhunSpacing.ScreenHorizontal,
            top = 18.dp,
            bottom = 160.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Search", style = MaterialTheme.typography.headlineMedium, color = DhunColors.TextPrimary)
                Text(
                    "Search your device audio, saved library, and connected providers.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DhunColors.TextSecondary
                )
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChanged,
                placeholder = { Text("Songs, artists, videos, playlists...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = DhunColors.VioletBright) },
                trailingIcon = {
                    if (state.query.isNotBlank()) {
                        IconButton(onClick = { viewModel.onQueryChanged("") }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Clear", tint = DhunColors.TextSecondary)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.executeSearch() }),
                colors = dhunTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Provider chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(providers) { (label, prov) ->
                    val selected = state.selectedProvider == prov
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectProvider(prov) },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DhunColors.VioletPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = DhunColors.SurfaceDark,
                            labelColor = DhunColors.TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = DhunColors.BorderSubtle,
                            selectedBorderColor = DhunColors.VioletBright
                        )
                    )
                }
            }
        }

        // Media type chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(mediaTypes) { (label, mType) ->
                    val selected = state.selectedMediaType == mType
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectMediaType(mType) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DhunColors.SurfaceElevated,
                            selectedLabelColor = DhunColors.VioletBright,
                            containerColor = Color.Transparent,
                            labelColor = DhunColors.TextMuted
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = DhunColors.BorderSubtle,
                            selectedBorderColor = DhunColors.VioletBright.copy(alpha = 0.5f)
                        )
                    )
                }
            }
        }

        // Loading state
        if (state.isSearching) {
            item { LoadingCard("Searching across selected providers...") }
        }

        // Provider notices (honest status when API key / OAuth is missing)
        if (!state.isSearching && state.providerMessages.isNotEmpty() && state.hasSearched) {
            item {
                DhunCard(
                    onClick = onNavigateToSettings,
                    backgroundColor = DhunColors.SurfaceElevated,
                    borderColor = DhunColors.BorderBright
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Info, contentDescription = null, tint = DhunColors.Info, modifier = Modifier.size(18.dp))
                            Text("Provider Availability", style = MaterialTheme.typography.titleSmall, color = DhunColors.TextPrimary)
                        }
                        state.providerMessages.forEach { (provider, msg) ->
                            Text(
                                text = "• ${provider.displayName}: $msg",
                                style = MaterialTheme.typography.bodySmall,
                                color = DhunColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Results
        if (!state.isSearching && state.hasSearched) {
            val filtered = state.filteredResults
            if (filtered.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Outlined.Search,
                        title = "No matching results",
                        message = "Try another query, switch providers, or paste a direct media link in the Universal tab.",
                        actionLabel = "Paste a Link",
                        onActionClick = onNavigateToUniversal
                    )
                }
            } else {
                item {
                    SectionHeader(title = "${filtered.size} Results")
                }
                items(filtered, key = { it.id }) { item ->
                    MediaItemRow(
                        item = item,
                        isFavourite = item.id in state.favouriteIds,
                        isCurrentlyPlaying = item.id == currentMediaId,
                        onClick = {
                            if (item.capabilities.canPlayNatively) {
                                viewModel.playLocal(item)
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

        // Recent searches when idle
        if (!state.hasSearched && state.recentSearches.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(title = "Recent Searches", modifier = Modifier.weight(1f))
                    TextButton(onClick = viewModel::clearRecentSearches) {
                        Text("Clear", color = DhunColors.TextSecondary)
                    }
                }
            }
            items(state.recentSearches, key = { it }) { query ->
                DhunCard(onClick = { viewModel.executeSearch(query) }, cornerRadius = 12.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.History, contentDescription = null, tint = DhunColors.TextMuted, modifier = Modifier.size(18.dp))
                        Text(query, style = MaterialTheme.typography.bodyLarge, color = DhunColors.TextPrimary, modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.deleteRecentSearch(query) }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = DhunColors.TextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        if (!state.hasSearched && state.recentSearches.isEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                EmptyStateCard(
                    icon = Icons.Outlined.Search,
                    title = "Unified search across providers",
                    message = "Local audio and saved items always work offline. Add a YouTube API key or connect Spotify in Settings for live cloud search."
                )
            }
        }
    }
}
