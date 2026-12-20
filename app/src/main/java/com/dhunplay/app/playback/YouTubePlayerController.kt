package com.dhunplay.app.playback

import com.dhunplay.app.domain.model.MediaItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

data class YouTubePlayerState(
    val activeMedia: MediaItem? = null,
    val videoId: String? = null,
    val playlistId: String? = null,
    val isReady: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionSec: Float = 0f,
    val durationSec: Float = 0f,
    val embeddingBlocked: Boolean = false,
    val errorCode: Int? = null,
    val errorMessage: String? = null
) {
    val isVisible: Boolean get() = activeMedia != null && (!videoId.isNullOrBlank() || !playlistId.isNullOrBlank())
    val progress: Float
        get() = if (durationSec > 0f) (positionSec / durationSec).coerceIn(0f, 1f) else 0f
}

/**
 * Reactive controller for the embedded WebView YouTube IFrame Player.
 * Keeps playback state synchronized across the embedded player sheet & mini-player.
 */
@Singleton
class YouTubePlayerController @Inject constructor() {

    private val _state = MutableStateFlow(YouTubePlayerState())
    val state: StateFlow<YouTubePlayerState> = _state.asStateFlow()

    // Pending command dispatched to the active WebView JS bridge
    private val _pendingJsCommand = MutableStateFlow<String?>(null)
    val pendingJsCommand: StateFlow<String?> = _pendingJsCommand.asStateFlow()

    fun openVideo(media: MediaItem, videoId: String) {
        _state.value = YouTubePlayerState(
            activeMedia = media,
            videoId = videoId,
            playlistId = null,
            isBuffering = true
        )
    }

    fun openPlaylist(media: MediaItem, playlistId: String) {
        _state.value = YouTubePlayerState(
            activeMedia = media,
            videoId = null,
            playlistId = playlistId,
            isBuffering = true
        )
    }

    fun close() {
        _state.value = YouTubePlayerState()
        _pendingJsCommand.value = null
    }

    fun onReady() {
        _state.update { it.copy(isReady = true, isBuffering = false) }
    }

    fun onPlayerStateChange(ytState: Int) {
        // YouTube IFrame states: -1 unstarted, 0 ended, 1 playing, 2 paused, 3 buffering, 5 cued
        _state.update {
            it.copy(
                isPlaying = ytState == 1,
                isBuffering = ytState == 3,
                embeddingBlocked = false
            )
        }
    }

    fun onProgressUpdate(currentSec: Float, durationSec: Float) {
        _state.update {
            it.copy(
                positionSec = currentSec.coerceAtLeast(0f),
                durationSec = durationSec.coerceAtLeast(0f)
            )
        }
    }

    fun onError(code: Int) {
        val (blocked, message) = when (code) {
            2 -> false to "Invalid YouTube video identifier."
            5 -> false to "Video playback error inside the embedded player."
            100 -> true to "This video is private, removed, or unavailable."
            101, 150 -> true to "The video owner disabled embedded playback. Open in the official YouTube app."
            else -> false to "YouTube player error ($code). Try opening in YouTube."
        }
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                embeddingBlocked = blocked,
                errorCode = code,
                errorMessage = message
            )
        }
    }

    fun togglePlayPause() {
        val command = if (_state.value.isPlaying) "pauseVideo()" else "playVideo()"
        _pendingJsCommand.value = command
    }

    fun seekToSeconds(seconds: Float) {
        val safe = seconds.coerceAtLeast(0f)
        _pendingJsCommand.value = "seekTo($safe, true)"
        _state.update { it.copy(positionSec = safe) }
    }

    fun consumeJsCommand() {
        _pendingJsCommand.value = null
    }
}
