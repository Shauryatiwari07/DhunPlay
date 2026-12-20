package com.dhunplay.app.providers

import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.ResolutionError

data class ProviderMetadata(
    val externalId: String,
    val title: String,
    val artist: String,
    val album: String? = null,
    val artworkUrl: String? = null,
    val durationMs: Long = 0L,
    val description: String? = null,
    val canonicalUrl: String
)

sealed class MetadataFetchResult {
    data class Success(val metadata: ProviderMetadata) : MetadataFetchResult()
    data class Error(val error: ResolutionError, val retryable: Boolean = true) : MetadataFetchResult()
}

interface MediaProvider {
    val type: ProviderType
    fun canHandle(url: String): Boolean
    suspend fun resolve(url: String): MediaResult
    suspend fun getMetadata(url: String): MetadataFetchResult
    fun getCapabilities(media: MediaItem): PlaybackCapabilities
}
