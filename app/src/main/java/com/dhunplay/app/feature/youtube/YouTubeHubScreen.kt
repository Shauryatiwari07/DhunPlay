package com.dhunplay.app.feature.youtube

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.core.designsystem.DhunCard
import com.dhunplay.app.core.designsystem.DhunColors
import com.dhunplay.app.core.designsystem.DhunOutlinedButton
import com.dhunplay.app.core.designsystem.DhunPrimaryButton
import com.dhunplay.app.core.designsystem.EmptyStateCard
import com.dhunplay.app.core.designsystem.ErrorStateCard
import com.dhunplay.app.core.designsystem.LoadingCard
import com.dhunplay.app.core.designsystem.MediaItemRow
import com.dhunplay.app.core.designsystem.ProviderBadge
import com.dhunplay.app.core.designsystem.SectionHeader
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.providers.ProviderCredentials
import com.dhunplay.app.providers.youtube.YouTubeProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class YouTubeHubUiState(
    val isApiConfigured: Boolean = false,
    val trending: List<MediaItem> = emptyList(),
    val savedItems: List<MediaItem> = emptyList(),
    val favouriteIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class YouTubeHubViewModel @Inject constructor(
    private val youTubeProvider: YouTubeProvider,
    private val libraryRepository: LibraryRepository,
    private val credentials: ProviderCredentials
) : ViewModel() {

    private val _trending = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _loading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<YouTubeHubUiState> = combine(
        _trending,
        libraryRepository.observeSavedByProvider(ProviderType.YOUTUBE),
        libraryRepository.observeFavouriteIds(),
        combine(_loading, _error) { l, e -> l to e }
    ) { trending, saved, favs, pair ->
        YouTubeHubUiState(
            isApiConfigured = credentials.getYouTubeApiKey().isNotBlank(),
            trending = trending,
            savedItems = saved,
            favouriteIds = favs,
            isLoading = pair.first,
            error = pair.second
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), YouTubeHubUiState())

    init {
        loadTrending()
    }

    fun loadTrending() {
        if (credentials.getYouTubeApiKey().isBlank()) return
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            youTubeProvider.fetchTrendingMusic(15)
                .onSuccess { _trending.value = it }
                .onFailure { _error.value = it.message }
            _loading.value = false
        }
    }

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    fun recordExternalOpen(item: MediaItem) {
        viewModelScope.launch { libraryRepository.recordHistory(item, "OPENED_EXTERNAL") }
    }
}

@Composable
fun YouTubeHubScreen(
    onBack: () -> Unit,
    onNavigateToUniversal: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    viewModel: YouTubeHubViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DhunColors.TextPrimary)
            }
            Text("YouTube Hub", style = MaterialTheme.typography.titleLarge, color = DhunColors.TextPrimary, modifier = Modifier.weight(1f))
            ProviderBadge(ProviderType.YOUTUBE, compact = true)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DhunCard(borderColor = DhunColors.YouTube.copy(alpha = 0.35f)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Official YouTube Integration", style = MaterialTheme.typography.titleMedium, color = DhunColors.TextPrimary)
                        Text(
                            "DhunPlay supports public oEmbed link previews without credentials and optional YouTube Data API v3 discovery. Playback opens in the official YouTube app—no ad blocking or unauthorized background audio extraction.",
                            style = MaterialTheme.typography.bodySmall,
                            color = DhunColors.TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DhunPrimaryButton(
                                text = "Paste Link",
                                icon = Icons.Outlined.Link,
                                containerColor = DhunColors.YouTube,
                                onClick = onNavigateToUniversal,
                                modifier = Modifier.weight(1f)
                            )
                            DhunOutlinedButton(
                                text = "API Key",
                                icon = Icons.Outlined.Settings,
                                onClick = onNavigateToSettings,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (state.isApiConfigured) {
                item { SectionHeader(title = "Trending Music on YouTube") }
                when {
                    state.isLoading -> item { LoadingCard("Loading YouTube Music charts...") }
                    state.error != null -> item { ErrorStateCard("YouTube Error", state.error!!, onRetry = viewModel::loadTrending) }
                    else -> items(state.trending, key = { it.id }) { item ->
                        MediaItemRow(
                            item = item,
                            isFavourite = item.id in state.favouriteIds,
                            onClick = {
                                viewModel.recordExternalOpen(item)
                                ExternalAppLauncher.openUrl(context, item.sourceUrl, item.capabilities.externalPackageName)
                            },
                            onToggleFavourite = { viewModel.toggleFavourite(item) },
                            onAddToPlaylist = { onAddToPlaylist(item) }
                        )
                    }
                }
            } else {
                item {
                    EmptyStateCard(
                        icon = Icons.Rounded.VideoLibrary,
                        title = "YouTube Data API not configured",
                        message = "Link previews already work via YouTube oEmbed. Add a YouTube Data API v3 key in Settings or local.properties to unlock search and trending music.",
                        actionLabel = "Configure in Settings",
                        onActionClick = onNavigateToSettings
                    )
                }
            }

            if (state.savedItems.isNotEmpty()) {
                item { SectionHeader(title = "Saved YouTube Items") }
                items(state.savedItems, key = { it.id }) { item ->
                    MediaItemRow(
                        item = item,
                        isFavourite = item.id in state.favouriteIds,
                        onClick = {
                            viewModel.recordExternalOpen(item)
                            ExternalAppLauncher.openUrl(context, item.sourceUrl, item.capabilities.externalPackageName)
                        },
                        onToggleFavourite = { viewModel.toggleFavourite(item) },
                        onAddToPlaylist = { onAddToPlaylist(item) }
                    )
                }
            }
        }
    }
}
