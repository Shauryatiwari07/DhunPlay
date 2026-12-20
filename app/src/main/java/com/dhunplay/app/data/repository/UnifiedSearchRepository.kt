package com.dhunplay.app.data.repository

import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.providers.local.LocalMediaProvider
import com.dhunplay.app.providers.spotify.SpotifyAuthManager
import com.dhunplay.app.providers.spotify.SpotifyProvider
import com.dhunplay.app.providers.youtube.YouTubeProvider
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import javax.inject.Inject
import javax.inject.Singleton

data class UnifiedSearchResult(
    val items: List<MediaItem>,
    val providerMessages: Map<ProviderType, String> = emptyMap()
)

@Singleton
class UnifiedSearchRepository @Inject constructor(
    private val localMediaProvider: LocalMediaProvider,
    private val libraryRepository: LibraryRepository,
    private val youTubeProvider: YouTubeProvider,
    private val spotifyProvider: SpotifyProvider,
    private val spotifyAuthManager: SpotifyAuthManager
) {
    suspend fun search(
        query: String,
        selectedProvider: ProviderType? = null
    ): UnifiedSearchResult = coroutineScope {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@coroutineScope UnifiedSearchResult(emptyList())

        val qLower = cleanQuery.lowercase()
        val messages = mutableMapOf<ProviderType, String>()
        val results = mutableListOf<MediaItem>()

        val includeLocal = selectedProvider == null || selectedProvider == ProviderType.LOCAL
        val includeYouTube = selectedProvider == null || selectedProvider == ProviderType.YOUTUBE
        val includeSpotify = selectedProvider == null || selectedProvider == ProviderType.SPOTIFY
        val includeSoundCloud = selectedProvider == ProviderType.SOUNDCLOUD

        val localDeferred = if (includeLocal) {
            async {
                val deviceTracks = localMediaProvider.scanDeviceAudio().filter {
                    it.title.lowercase().contains(qLower) ||
                        it.artist.lowercase().contains(qLower) ||
                        (it.album?.lowercase()?.contains(qLower) == true)
                }
                val savedTracks = libraryRepository.searchSaved(cleanQuery)
                (deviceTracks + savedTracks).distinctBy { it.id }
            }
        } else null

        val ytDeferred = if (includeYouTube) {
            async<Result<List<MediaItem>>> { youTubeProvider.search(cleanQuery) }
        } else null

        val spDeferred = if (includeSpotify) {
            async<Result<List<MediaItem>>> {
                if (spotifyAuthManager.hasValidSession()) {
                    spotifyProvider.search(cleanQuery)
                } else {
                    Result.failure(IllegalStateException("Connect Spotify in Settings or Spotify Hub to search Spotify."))
                }
            }
        } else null

        localDeferred?.await()?.let { results += it }

        ytDeferred?.await()?.onSuccess { results += it }?.onFailure {
            messages[ProviderType.YOUTUBE] = it.message ?: "YouTube API key not configured."
        }

        spDeferred?.await()?.onSuccess { results += it }?.onFailure {
            messages[ProviderType.SPOTIFY] = it.message ?: "Spotify account not connected."
        }

        if (includeSoundCloud) {
            val savedSc = libraryRepository.searchSaved(cleanQuery).filter { it.provider == ProviderType.SOUNDCLOUD }
            results += savedSc
            messages[ProviderType.SOUNDCLOUD] = "SoundCloud search API requires an authorized partner client ID. Paste any SoundCloud link in the Universal tab to preview it."
        }

        UnifiedSearchResult(
            items = results.distinctBy { it.id },
            providerMessages = messages
        )
    }
}
