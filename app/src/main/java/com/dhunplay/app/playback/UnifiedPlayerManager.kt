package com.dhunplay.app.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.dhunplay.app.data.repository.LibraryRepository
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.PlaybackState
import com.dhunplay.app.domain.model.RepeatMode
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UnifiedPlayerManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val libraryRepository: LibraryRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var progressJob: Job? = null
    private var lastRecordedMediaId: String? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val pendingActions = mutableListOf<(MediaController) -> Unit>()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncFromController()
            if (isPlaying) startProgressTicker() else stopProgressTicker()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            syncFromController()
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            syncFromController()
            val domain = MediaSessionManager.fromMedia3Item(mediaItem)
            if (domain != null && domain.id != lastRecordedMediaId) {
                lastRecordedMediaId = domain.id
                scope.launch { libraryRepository.recordHistory(domain, "PLAYED") }
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            syncFromController()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            syncFromController()
        }

        override fun onPlayerError(error: PlaybackException) {
            _playbackState.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.localizedMessage ?: "Unable to play this audio file."
                )
            }
        }
    }

    fun ensureConnected() {
        if (controller != null || controllerFuture != null) return
        val sessionToken = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }.onSuccess { mc ->
                    controller = mc
                    mc.addListener(playerListener)
                    syncFromController()
                    if (mc.isPlaying) startProgressTicker()
                    val actions = pendingActions.toList()
                    pendingActions.clear()
                    actions.forEach { it(mc) }
                }.onFailure {
                    controllerFuture = null
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    private fun withController(action: (MediaController) -> Unit) {
        val current = controller
        if (current != null) {
            action(current)
        } else {
            pendingActions += action
            ensureConnected()
        }
    }

    fun playItem(item: MediaItem, queue: List<MediaItem> = listOf(item)) {
        if (!item.capabilities.canPlayNatively) {
            _playbackState.update {
                it.copy(errorMessage = "This item opens in ${item.provider.displayName}. Native playback is only available for local/authorized audio.")
            }
            return
        }
        val playableQueue = queue.filter { it.capabilities.canPlayNatively }.ifEmpty { listOf(item) }
        val startIndex = playableQueue.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
        val media3Queue = playableQueue.mapNotNull { MediaSessionManager.toMedia3Item(it) }
        if (media3Queue.isEmpty()) return

        _playbackState.update { it.copy(errorMessage = null) }
        withController { mc ->
            mc.setMediaItems(media3Queue, startIndex, 0L)
            mc.prepare()
            mc.play()
            syncFromController()
        }

        lastRecordedMediaId = item.id
        scope.launch { libraryRepository.recordHistory(item, "PLAYED") }
    }

    fun addToQueue(item: MediaItem): Boolean {
        if (!item.capabilities.canPlayNatively) return false
        val media3Item = MediaSessionManager.toMedia3Item(item) ?: return false
        withController { mc ->
            mc.addMediaItem(media3Item)
            if (mc.playbackState == Player.STATE_IDLE) {
                mc.prepare()
            }
            syncFromController()
        }
        return true
    }

    fun removeFromQueue(index: Int) {
        withController { mc ->
            if (index in 0 until mc.mediaItemCount) {
                mc.removeMediaItem(index)
                syncFromController()
            }
        }
    }

    fun clearQueue() {
        withController { mc ->
            mc.stop()
            mc.clearMediaItems()
            syncFromController()
        }
    }

    fun jumpToQueueIndex(index: Int) {
        withController { mc ->
            if (index in 0 until mc.mediaItemCount) {
                mc.seekTo(index, 0L)
                mc.play()
                syncFromController()
            }
        }
    }

    fun togglePlayPause() {
        withController { mc ->
            if (mc.isPlaying) {
                mc.pause()
            } else {
                if (mc.playbackState == Player.STATE_ENDED) {
                    mc.seekTo(0L)
                }
                mc.play()
            }
            syncFromController()
        }
    }

    fun seekTo(positionMs: Long) {
        withController { mc ->
            mc.seekTo(positionMs.coerceAtLeast(0L))
            _playbackState.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
        }
    }

    fun next() {
        withController { mc ->
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
                mc.play()
            }
            syncFromController()
        }
    }

    fun previous() {
        withController { mc ->
            if (mc.currentPosition > 3_000L) {
                mc.seekTo(0L)
            } else if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
                mc.play()
            } else {
                mc.seekTo(0L)
            }
            syncFromController()
        }
    }

    fun toggleShuffle() {
        withController { mc ->
            mc.shuffleModeEnabled = !mc.shuffleModeEnabled
            syncFromController()
        }
    }

    fun cycleRepeatMode() {
        withController { mc ->
            val nextMode = when (mc.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            mc.repeatMode = nextMode
            syncFromController()
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safeSpeed = speed.coerceIn(0.5f, 2.0f)
        withController { mc ->
            mc.playbackParameters = PlaybackParameters(safeSpeed)
            _playbackState.update { it.copy(playbackSpeed = safeSpeed) }
        }
    }

    fun clearError() {
        _playbackState.update { it.copy(errorMessage = null) }
    }

    private fun syncFromController() {
        val mc = controller ?: return
        val items = (0 until mc.mediaItemCount).mapNotNull { idx ->
            MediaSessionManager.fromMedia3Item(mc.getMediaItemAt(idx))
        }
        val currentIdx = if (items.isEmpty()) -1 else mc.currentMediaItemIndex.coerceIn(0, items.lastIndex)
        val currentItem = items.getOrNull(currentIdx)
        val duration = mc.duration.takeIf { it > 0L } ?: currentItem?.durationMs ?: 0L
        val repeat = when (mc.repeatMode) {
            Player.REPEAT_MODE_ALL -> RepeatMode.ALL
            Player.REPEAT_MODE_ONE -> RepeatMode.ONE
            else -> RepeatMode.OFF
        }
        _playbackState.update {
            it.copy(
                currentMedia = currentItem,
                queue = items,
                currentIndex = currentIdx,
                isPlaying = mc.isPlaying,
                isBuffering = mc.playbackState == Player.STATE_BUFFERING,
                positionMs = mc.currentPosition.coerceAtLeast(0L),
                durationMs = duration,
                shuffleEnabled = mc.shuffleModeEnabled,
                repeatMode = repeat,
                playbackSpeed = mc.playbackParameters.speed
            )
        }
    }

    private fun startProgressTicker() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    val duration = mc.duration.takeIf { it > 0L } ?: _playbackState.value.durationMs
                    _playbackState.update {
                        it.copy(
                            positionMs = mc.currentPosition.coerceAtLeast(0L),
                            durationMs = duration
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }
}
