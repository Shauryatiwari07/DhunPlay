package com.dhunplay.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhunplay.app.data.local.PreferencesManager
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.ThemeMode
import com.dhunplay.app.domain.model.UserPreferences
import com.dhunplay.app.playback.UnifiedPlayerManager
import com.dhunplay.app.providers.ProviderCredentials
import com.dhunplay.app.providers.spotify.SpotifyAuthManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val prefs: UserPreferences = UserPreferences(),
    val isSpotifyConnected: Boolean = false,
    val spotifyClientIdConfigured: Boolean = false,
    val youTubeKeyConfigured: Boolean = false,
    val soundCloudKeyConfigured: Boolean = false,
    val spotifyRedirectUri: String = ""
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesManager: PreferencesManager,
    private val libraryRepository: LibraryRepository,
    private val credentials: ProviderCredentials,
    private val spotifyAuthManager: SpotifyAuthManager,
    private val playerManager: UnifiedPlayerManager
) : ViewModel() {

    private val _refreshTick = MutableStateFlow(0)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesManager.preferencesFlow,
        spotifyAuthManager.isConnected,
        _refreshTick
    ) { prefs, spotifyConnected, _ ->
        SettingsUiState(
            prefs = prefs,
            isSpotifyConnected = spotifyConnected,
            spotifyClientIdConfigured = credentials.getSpotifyClientId().isNotBlank(),
            youTubeKeyConfigured = credentials.getYouTubeApiKey().isNotBlank(),
            soundCloudKeyConfigured = credentials.getSoundCloudClientId().isNotBlank(),
            spotifyRedirectUri = credentials.getSpotifyRedirectUri()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setDynamicAccents(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setDynamicAccents(enabled) }
    }

    fun setReducedAnimations(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setReducedAnimations(enabled) }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setAutoPlayNext(enabled) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch {
            preferencesManager.setDefaultPlaybackSpeed(speed)
            playerManager.setPlaybackSpeed(speed)
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setMediaNotificationsEnabled(enabled) }
    }

    fun setClearQueueOnExit(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setClearQueueOnExit(enabled) }
    }

    fun saveYouTubeApiKey(key: String) {
        credentials.setYouTubeApiKeyOverride(key)
        _refreshTick.value += 1
    }

    fun saveSpotifyClientId(clientId: String) {
        credentials.setSpotifyClientIdOverride(clientId)
        _refreshTick.value += 1
    }

    fun saveSoundCloudClientId(clientId: String) {
        credentials.setSoundCloudClientIdOverride(clientId)
        _refreshTick.value += 1
    }

    fun connectSpotify(): Result<Unit> = spotifyAuthManager.startAuthorization()

    fun disconnectSpotify() {
        spotifyAuthManager.disconnect()
        _refreshTick.value += 1
    }

    fun clearHistory() {
        viewModelScope.launch { libraryRepository.clearHistory() }
    }

    fun clearRecentLinks() {
        viewModelScope.launch { libraryRepository.clearRecentLinks() }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { libraryRepository.clearRecentSearches() }
    }

    fun resetOnboarding() {
        viewModelScope.launch { preferencesManager.setOnboardingCompleted(false) }
    }
}
