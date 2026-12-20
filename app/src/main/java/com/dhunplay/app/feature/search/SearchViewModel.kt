package com.dhunplay.app.feature.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.data.repository.UnifiedSearchRepository
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.playback.UnifiedPlayerManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SearchUiState(
    val query: String = "",
    val selectedProvider: ProviderType? = null,
    val selectedMediaType: MediaType? = null,
    val results: List<MediaItem> = emptyList(),
    val providerMessages: Map<ProviderType, String> = emptyMap(),
    val recentSearches: List<String> = emptyList(),
    val favouriteIds: Set<String> = emptySet(),
    val isSearching: Boolean = false,
    val hasSearched: Boolean = false
) {
    val filteredResults: List<MediaItem>
        get() = if (selectedMediaType == null) results else results.filter { it.mediaType == selectedMediaType }
}

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchRepository: UnifiedSearchRepository,
    private val libraryRepository: LibraryRepository,
    private val playerManager: UnifiedPlayerManager
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _provider = MutableStateFlow<ProviderType?>(null)
    private val _mediaType = MutableStateFlow<MediaType?>(null)
    private val _results = MutableStateFlow<List<MediaItem>>(emptyList())
    private val _messages = MutableStateFlow<Map<ProviderType, String>>(emptyMap())
    private val _searching = MutableStateFlow(false)
    private val _hasSearched = MutableStateFlow(false)

    val uiState: StateFlow<SearchUiState> = combine(
        _query,
        _provider,
        _mediaType,
        combine(_results, _messages, _searching, _hasSearched) { r, m, s, h -> SearchBundle(r, m, s, h) },
        combine(libraryRepository.observeRecentSearches(12), libraryRepository.observeFavouriteIds()) { rs, favs -> rs to favs }
    ) { q, prov, mType, bundle, libPair ->
        SearchUiState(
            query = q,
            selectedProvider = prov,
            selectedMediaType = mType,
            results = bundle.results,
            providerMessages = bundle.messages,
            recentSearches = libPair.first,
            favouriteIds = libPair.second,
            isSearching = bundle.isSearching,
            hasSearched = bundle.hasSearched
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SearchUiState())

    fun onQueryChanged(value: String) {
        _query.value = value
        if (value.isBlank()) {
            _results.value = emptyList()
            _messages.value = emptyMap()
            _hasSearched.value = false
        }
    }

    fun selectProvider(provider: ProviderType?) {
        _provider.value = provider
        if (_query.value.isNotBlank()) executeSearch()
    }

    fun selectMediaType(mediaType: MediaType?) {
        _mediaType.value = mediaType
    }

    fun executeSearch(explicitQuery: String? = null) {
        val target = (explicitQuery ?: _query.value).trim()
        if (target.isBlank()) return
        _query.value = target
        viewModelScope.launch {
            _searching.value = true
            _hasSearched.value = true
            libraryRepository.recordSearch(target)
            val outcome = searchRepository.search(target, _provider.value)
            _results.value = outcome.items
            _messages.value = outcome.providerMessages
            _searching.value = false
        }
    }

    fun deleteRecentSearch(query: String) {
        viewModelScope.launch { libraryRepository.deleteSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { libraryRepository.clearRecentSearches() }
    }

    fun playLocal(item: MediaItem) {
        val playable = _results.value.filter { it.capabilities.canPlayNatively }
        playerManager.playItem(item, playable.ifEmpty { listOf(item) })
    }

    fun toggleFavourite(item: MediaItem) {
        viewModelScope.launch { libraryRepository.toggleFavourite(item) }
    }

    fun recordExternalOpen(item: MediaItem) {
        viewModelScope.launch { libraryRepository.recordHistory(item, "OPENED_EXTERNAL") }
    }

    private data class SearchBundle(
        val results: List<MediaItem>,
        val messages: Map<ProviderType, String>,
        val isSearching: Boolean,
        val hasSearched: Boolean
    )
}
