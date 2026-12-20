package com.dhunplay.app.feature.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.Coil
import com.dhunplay.app.core.security.SecureStorage
import com.dhunplay.app.data.local.PreferencesManager
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.AccentPalette
import com.dhunplay.app.domain.model.AudioEffectsStatus
import com.dhunplay.app.domain.model.HomeSectionVisibility
import com.dhunplay.app.domain.model.ThemeMode
import com.dhunplay.app.domain.model.UiDensity
import com.dhunplay.app.domain.model.UserPreferences
import com.dhunplay.app.playback.AudioEffectsManager
import com.dhunplay.app.playback.UnifiedPlayerManager
import com.dhunplay.app.providers.ProviderCredentials
import com.dhunplay.app.providers.local.LocalMediaProvider
import com.dhunplay.app.providers.spotify.SpotifyAuthManager
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class StorageStats(
    val localTrackCount: Int = 0,
    val localTotalBytes: Long = 0L,
    val cacheBytes: Long = 0L
)

data class SettingsUiState(
    val prefs: UserPreferences = UserPreferences(),
    val audioEffects: AudioEffectsStatus = AudioEffectsStatus(),
    val storage: StorageStats = StorageStats(),
    val isSpotifyConnected: Boolean = false,
    val isSpotifyConfigured: Boolean = false,
    val isYouTubeConfigured: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesManager: PreferencesManager,
    private val libraryRepository: LibraryRepository,
    private val localMediaProvider: LocalMediaProvider,
    private val secureStorage: SecureStorage,
    private val credentials: ProviderCredentials,
    private val spotifyAuthManager: SpotifyAuthManager,
    private val playerManager: UnifiedPlayerManager,
    private val audioEffectsManager: AudioEffectsManager
) : ViewModel() {

    private val _storage = MutableStateFlow(StorageStats())

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesManager.preferencesFlow,
        audioEffectsManager.status,
        _storage,
        spotifyAuthManager.isConnected
    ) { prefs, fx, storage, spConnected ->
        SettingsUiState(
            prefs = prefs,
            audioEffects = fx,
            storage = storage,
            isSpotifyConnected = spConnected,
            isSpotifyConfigured = credentials.getSpotifyClientId().isNotBlank(),
            isYouTubeConfigured = credentials.getYouTubeApiKey().isNotBlank()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    init {
        refreshStorageStats()
    }

    fun refreshStorageStats() {
        viewModelScope.launch {
            val local = localMediaProvider.scanDeviceAudioWithMeta()
            val cacheBytes = withContext(Dispatchers.IO) {
                directorySize(context.cacheDir)
            }
            _storage.value = StorageStats(
                localTrackCount = local.size,
                localTotalBytes = local.sumOf { it.sizeBytes },
                cacheBytes = cacheBytes
            )
        }
    }

    @Suppress("EXPERIMENTAL_API_USAGE")
    fun clearCache() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                runCatching { Coil.imageLoader(context).memoryCache?.clear() }
                runCatching { Coil.imageLoader(context).diskCache?.clear() }
                runCatching { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
            }
            refreshStorageStats()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesManager.setThemeMode(mode) }
    }

    fun setAccentPalette(palette: AccentPalette) {
        viewModelScope.launch { preferencesManager.setAccentPalette(palette) }
    }

    fun setDynamicArtworkColors(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setDynamicArtworkColors(enabled) }
    }

    fun setUiDensity(density: UiDensity) {
        viewModelScope.launch { preferencesManager.setUiDensity(density) }
    }

    fun setDefaultSpeed(speed: Float) {
        viewModelScope.launch {
            preferencesManager.setDefaultPlaybackSpeed(speed)
            playerManager.setPlaybackSpeed(speed)
        }
    }

    fun setAutoPlayNext(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setAutoPlayNext(enabled) }
    }

    fun setResumePlayback(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setResumePlayback(enabled) }
    }

    fun setSkipSilence(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setSkipSilenceEnabled(enabled) }
    }

    fun setPauseOnHeadphoneDisconnect(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setPauseOnHeadphoneDisconnect(enabled) }
    }

    fun setClearQueueOnExit(enabled: Boolean) {
        viewModelScope.launch { preferencesManager.setClearQueueOnExit(enabled) }
    }

    fun setEqPreset(index: Int) {
        audioEffectsManager.applyPreset(index)
        viewModelScope.launch { preferencesManager.setEqPresetIndex(index) }
    }

    fun setBassBoost(strength: Int) {
        audioEffectsManager.applyBassBoost(strength)
        viewModelScope.launch { preferencesManager.setBassBoostStrength(strength) }
    }

    fun setVirtualizer(strength: Int) {
        audioEffectsManager.applyVirtualizer(strength)
        viewModelScope.launch { preferencesManager.setVirtualizerStrength(strength) }
    }

    fun updateHomeSections(transform: (HomeSectionVisibility) -> HomeSectionVisibility) {
        viewModelScope.launch { preferencesManager.updateHomeSections(transform) }
    }

    fun connectSpotify(): Result<Unit> = spotifyAuthManager.startAuthorization()

    fun disconnectSpotify() {
        spotifyAuthManager.disconnect()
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

    fun clearAllAppData() {
        viewModelScope.launch {
            playerManager.clearQueue()
            spotifyAuthManager.disconnect()
            secureStorage.clearAll()
            libraryRepository.clearAllData()
            preferencesManager.clearAllPreferences()
            preferencesManager.setOnboardingCompleted(true)
            clearCache()
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch { preferencesManager.setOnboardingCompleted(false) }
    }

    private fun directorySize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var total = 0L
        dir.walkTopDown().forEach { f -> if (f.isFile) total += f.length() }
        return total
    }
}
