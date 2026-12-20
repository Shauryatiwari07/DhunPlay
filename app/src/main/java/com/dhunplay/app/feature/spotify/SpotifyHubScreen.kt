package com.dhunplay.app.feature.spotify

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.QueueMusic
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
import com.dhunplay.app.core.designsystem.DhunArtwork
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
import com.dhunplay.app.domain.model.SpotifyProfile
import com.dhunplay.app.providers.spotify.SpotifyAuthManager
import com.dhunplay.app.providers.spotify.SpotifyProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SpotifyHubUiState(
    val isClientIdConfigured: Boolean = false,
    val isConnected: Boolean = false,
    val profile: SpotifyProfile? = null,
    val playlists: List<MediaItem> = emptyList(),
    val savedItems: List<MediaItem> = emptyList(),
    val favouriteIds: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SpotifyHubViewModel @Inject constructor(
    private val authManager: SpotifyAuthManager,
    private val spotifyProvider: SpotifyProvider,
    private val libraryRepository: LibraryRepository
) : ViewModel() {

    private val _playlists = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _loading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    val uiState: StateFlow<SpotifyHubUiState> = combine(
        authManager.isConnected,
        authManager.profile,
        authManager.authError,
        libraryRepository.observeSavedByProvider(ProviderType.SPOTIFY),
        combine(libraryRepository.observeFavouriteIds(), _playlists, _loading, _error) { f, p, l, e ->
            Bundle(f, p, l, e)
        }
    ) { connected, profile, authErr, saved, bundle ->
        SpotifyHubUiState(
            isClientIdConfigured = authManager.isClientIdConfigured(),
            isConnected = connected,
            profile = profile,
            playlists = bundle.playlists,
            savedItems = saved,
            favouriteIds = bundle.favs,
            isLoading = bundle.loading,
            error = bundle.error ?: authErr
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SpotifyHubUiState())

    init {
        if (authManager.hasValidSession()) {
            loadAccountData()
        }
    }

    fun loadAccountData() {
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            authManager.fetchAndCacheProfile()
            spotifyProvider.getUserPlaylists()
                .onSuccess { _playlists.value = it }
                .onFailure { _error.value = it.message }
            _loading.value = false
        }
    }

    fun connectSpotify(): Result<Unit> = authManager.startAuthorization()

    fun disconnectSpotify() {
        authManager.disconnect()
        _playlists.value = emptyList()
    }

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    fun recordExternalOpen(item: MediaItem) {
        viewModelScope.launch { libraryRepository.recordHistory(item, "OPENED_EXTERNAL") }
    }

    private data class Bundle(
        val favs: Set<String>,
        val playlists: List<MediaItem>,
        val loading: Boolean,
        val error: String?
    )
}

@Composable
fun SpotifyHubScreen(
    onBack: () -> Unit,
    onNavigateToUniversal: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onAddToPlaylist: (MediaItem) -> Unit,
    viewModel: SpotifyHubViewModel = hiltViewModel()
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
            Text("Spotify Hub", style = MaterialTheme.typography.titleLarge, color = DhunColors.TextPrimary, modifier = Modifier.weight(1f))
            ProviderBadge(ProviderType.SPOTIFY, compact = true)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 160.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                DhunCard(borderColor = DhunColors.Spotify.copy(alpha = 0.35f)) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (state.isConnected) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                DhunArtwork(
                                    url = state.profile?.imageUrl,
                                    contentDescription = state.profile?.displayName,
                                    provider = ProviderType.SPOTIFY,
                                    modifier = Modifier.size(52.dp),
                                    cornerRadius = 26.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(state.profile?.displayName ?: "Spotify Connected", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        buildString {
                                            append(state.profile?.product?.replaceFirstChar { it.uppercase() } ?: "Account linked")
                                            state.profile?.email?.let { append(" • $it") }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DhunColors.TextSecondary
                                    )
                                }
                                IconButton(onClick = viewModel::disconnectSpotify) {
                                    Icon(Icons.Outlined.Logout, contentDescription = "Disconnect", tint = DhunColors.Error)
                                }
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Icon(Icons.Rounded.AccountCircle, contentDescription = null, tint = DhunColors.Spotify, modifier = Modifier.size(34.dp))
                                Column {
                                    Text("Official Spotify OAuth 2.0 (PKCE)", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Link previews work without sign-in. Connect your account for search & playlist browsing. Playback opens in Spotify to honor licensing & eligibility.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = DhunColors.TextSecondary
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (!state.isConnected) {
                                DhunPrimaryButton(
                                    text = if (state.isClientIdConfigured) "Connect Spotify" else "Configure ID",
                                    icon = if (state.isClientIdConfigured) Icons.Rounded.AccountCircle else Icons.Outlined.Settings,
                                    containerColor = DhunColors.Spotify,
                                    onClick = {
                                        if (state.isClientIdConfigured) {
                                            viewModel.connectSpotify().onFailure {
                                                Toast.makeText(context, it.message, Toast.LENGTH_LONG).show()
                                            }
                                        } else {
                                            onNavigateToSettings()
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            DhunOutlinedButton(
                                text = "Paste Link",
                                icon = Icons.Outlined.Link,
                                onClick = onNavigateToUniversal,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            if (state.error != null) {
                item { ErrorStateCard("Spotify Notice", state.error!!, onRetry = if (state.isConnected) viewModel::loadAccountData else null) }
            }

            if (state.isConnected) {
                item { SectionHeader(title = "Your Spotify Playlists") }
                when {
                    state.isLoading -> item { LoadingCard("Loading Spotify playlists...") }
                    state.playlists.isEmpty() -> item {
                        EmptyStateCard(
                            icon = Icons.Rounded.QueueMusic,
                            title = "No playlists returned",
                            message = "Your Spotify playlists will appear here once synced."
                        )
                    }
                    else -> items(state.playlists, key = { it.id }) { item ->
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

            if (state.savedItems.isNotEmpty()) {
                item { SectionHeader(title = "Saved Spotify Items") }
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
