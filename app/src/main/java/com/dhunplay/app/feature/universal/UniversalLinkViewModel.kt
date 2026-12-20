package com.dhunplay.app.feature.universal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhunplay.app.core.common.extractFirstUrl
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.RecentLinkEntry
import com.dhunplay.app.playback.UnifiedPlayerManager
import com.dhunplay.app.providers.MediaTypeDetector
import com.dhunplay.app.providers.UniversalLinkResolver
import com.dhunplay.app.providers.UrlValidationResult
import com.dhunplay.app.providers.UrlValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ResolverUiState {
    data object Idle : ResolverUiState()
    data object Resolving : ResolverUiState()
    data class Resolved(val result: MediaResult) : ResolverUiState()
}

data class UniversalLinkUiState(
    val inputUrl: String = "",
    val detectedProvider: ProviderType? = null,
    val detectedMediaType: MediaType? = null,
    val validationHint: String? = null,
    val resolverState: ResolverUiState = ResolverUiState.Idle,
    val recentLinks: List<RecentLinkEntry> = emptyList(),
    val favouriteIds: Set<String> = emptySet(),
    val selectedPreviewItem: MediaItem? = null
)

@HiltViewModel
class UniversalLinkViewModel @Inject constructor(
    private val resolver: UniversalLinkResolver,
    private val libraryRepository: LibraryRepository,
    private val playerManager: UnifiedPlayerManager
) : ViewModel() {

    private val _inputUrl = MutableStateFlow("")
    private val _resolverState = MutableStateFlow<ResolverUiState>(ResolverUiState.Idle)
    private val _detectedProvider = MutableStateFlow<ProviderType?>(null)
    private val _detectedMediaType = MutableStateFlow<MediaType?>(null)
    private val _validationHint = MutableStateFlow<String?>(null)
    private val _previewItem = MutableStateFlow<MediaItem?>(null)

    val uiState: StateFlow<UniversalLinkUiState> = combine(
        _inputUrl,
        _resolverState,
        _detectedProvider,
        _detectedMediaType,
        combine(_validationHint, libraryRepository.observeRecentLinks(20), libraryRepository.observeFavouriteIds(), _previewItem) { hint, links, favs, preview ->
            Quad(hint, links, favs, preview)
        }
    ) { url, resState, prov, mType, quad ->
        UniversalLinkUiState(
            inputUrl = url,
            detectedProvider = prov,
            detectedMediaType = mType,
            validationHint = quad.hint,
            resolverState = resState,
            recentLinks = quad.links,
            favouriteIds = quad.favs,
            selectedPreviewItem = quad.preview
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UniversalLinkUiState())

    fun onInputChanged(raw: String) {
        _inputUrl.value = raw
        if (raw.isBlank()) {
            _detectedProvider.value = null
            _detectedMediaType.value = null
            _validationHint.value = null
            _resolverState.value = ResolverUiState.Idle
            return
        }
        val candidate = extractFirstUrl(raw) ?: raw.trim()
        when (val check = UrlValidator.validate(candidate)) {
            is UrlValidationResult.Valid -> {
                val detected = MediaTypeDetector.detect(check.url)
                _detectedProvider.value = check.url.provider
                _detectedMediaType.value = detected.mediaType
                _validationHint.value = "Detected ${check.url.provider.displayName} • ${detected.mediaType.displayName}"
            }
            is UrlValidationResult.UnknownProvider -> {
                _detectedProvider.value = ProviderType.UNKNOWN
                _detectedMediaType.value = null
                _validationHint.value = "Unsupported host: ${check.host}"
            }
            is UrlValidationResult.InvalidFormat -> {
                _detectedProvider.value = null
                _detectedMediaType.value = null
                _validationHint.value = if (raw.length > 8) "Enter a valid https:// link or spotify: URI" else null
            }
        }
    }

    fun pasteAndResolve(rawClipboard: String) {
        val extracted = extractFirstUrl(rawClipboard) ?: rawClipboard.trim()
        onInputChanged(extracted)
        if (extracted.isNotBlank()) {
            resolveCurrentInput()
        }
    }

    fun clearInput() {
        _inputUrl.value = ""
        _detectedProvider.value = null
        _detectedMediaType.value = null
        _validationHint.value = null
        _resolverState.value = ResolverUiState.Idle
    }

    fun resolveUrl(url: String) {
        onInputChanged(url)
        resolveCurrentInput()
    }

    fun resolveCurrentInput() {
        val raw = _inputUrl.value.trim()
        val candidate = extractFirstUrl(raw) ?: raw
        if (candidate.isBlank()) {
            _validationHint.value = "Paste a supported media link first."
            return
        }
        viewModelScope.launch {
            _resolverState.value = ResolverUiState.Resolving
            val result = resolver.resolve(candidate)
            _resolverState.value = ResolverUiState.Resolved(result)

            when (result) {
                is MediaResult.Playable -> {
                    libraryRepository.saveMedia(result.media)
                    libraryRepository.recordRecentLink(
                        url = result.media.sourceUrl,
                        provider = result.media.provider,
                        mediaType = result.media.mediaType,
                        title = result.media.title,
                        subtitle = result.media.artist,
                        artworkUrl = result.media.artworkUrl,
                        statusLabel = "Playable"
                    )
                    _previewItem.value = result.media
                }
                is MediaResult.ExternalOnly -> {
                    libraryRepository.saveMedia(result.media)
                    libraryRepository.recordRecentLink(
                        url = result.media.sourceUrl,
                        provider = result.media.provider,
                        mediaType = result.media.mediaType,
                        title = result.media.title,
                        subtitle = result.media.artist,
                        artworkUrl = result.media.artworkUrl,
                        statusLabel = "External app"
                    )
                    _previewItem.value = result.media
                }
                is MediaResult.AuthenticationRequired -> {
                    result.media?.let { libraryRepository.saveMedia(it) }
                }
                else -> Unit
            }
        }
    }

    fun playItem(item: MediaItem) {
        playerManager.playItem(item)
    }

    fun addToQueue(item: MediaItem): Boolean = playerManager.addToQueue(item)

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    fun recordExternalOpen(item: MediaItem) {
        viewModelScope.launch { libraryRepository.recordHistory(item, "OPENED_EXTERNAL") }
    }

    fun deleteRecentLink(id: Long) {
        viewModelScope.launch { libraryRepository.deleteRecentLink(id) }
    }

    fun clearRecentLinks() {
        viewModelScope.launch { libraryRepository.clearRecentLinks() }
    }

    private data class Quad(
        val hint: String?,
        val links: List<RecentLinkEntry>,
        val favs: Set<String>,
        val preview: MediaItem?
    )
}
