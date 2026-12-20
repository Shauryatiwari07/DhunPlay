package com.dhunplay.app.playback

import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.RepeatMode
import kotlin.random.Random

/**
 * Pure Kotlin playback queue manager supporting shuffle, repeat modes,
 * deterministic next/previous transitions, add/remove, and reordering.
 */
class PlaybackQueue(
    private val random: Random = Random.Default
) {
    private val _items = mutableListOf<MediaItem>()
    val items: List<MediaItem> get() = _items.toList()

    var currentIndex: Int = -1
        private set

    var shuffleEnabled: Boolean = false
        private set

    var repeatMode: RepeatMode = RepeatMode.OFF
        private set

    val currentItem: MediaItem?
        get() = _items.getOrNull(currentIndex)

    fun setQueue(newItems: List<MediaItem>, startIndex: Int = 0) {
        _items.clear()
        _items.addAll(newItems.filter { it.capabilities.canPlayNatively })
        currentIndex = if (_items.isEmpty()) -1 else startIndex.coerceIn(0, _items.lastIndex)
    }

    fun addItem(item: MediaItem) {
        if (!item.capabilities.canPlayNatively) return
        _items.add(item)
        if (currentIndex == -1) currentIndex = 0
    }

    fun removeAt(index: Int): Boolean {
        if (index !in _items.indices) return false
        _items.removeAt(index)
        currentIndex = when {
            _items.isEmpty() -> -1
            index < currentIndex -> currentIndex - 1
            index == currentIndex -> currentIndex.coerceAtMost(_items.lastIndex)
            else -> currentIndex
        }
        return true
    }

    fun clear() {
        _items.clear()
        currentIndex = -1
    }

    fun jumpTo(index: Int): MediaItem? {
        if (index !in _items.indices) return null
        currentIndex = index
        return _items[currentIndex]
    }

    fun move(fromIndex: Int, toIndex: Int) {
        if (fromIndex !in _items.indices || toIndex !in _items.indices || fromIndex == toIndex) return
        val item = _items.removeAt(fromIndex)
        _items.add(toIndex, item)
        currentIndex = when (currentIndex) {
            fromIndex -> toIndex
            in (fromIndex + 1)..toIndex -> currentIndex - 1
            in toIndex until fromIndex -> currentIndex + 1
            else -> currentIndex
        }
    }

    fun toggleShuffle(): Boolean {
        shuffleEnabled = !shuffleEnabled
        return shuffleEnabled
    }

    fun cycleRepeatMode(): RepeatMode {
        repeatMode = when (repeatMode) {
            RepeatMode.OFF -> RepeatMode.ALL
            RepeatMode.ALL -> RepeatMode.ONE
            RepeatMode.ONE -> RepeatMode.OFF
        }
        return repeatMode
    }

    fun nextIndex(): Int? {
        if (_items.isEmpty()) return null
        if (repeatMode == RepeatMode.ONE && currentIndex in _items.indices) return currentIndex
        if (shuffleEnabled && _items.size > 1) {
            val candidates = _items.indices.filter { it != currentIndex }
            return candidates[random.nextInt(candidates.size)]
        }
        val next = currentIndex + 1
        return when {
            next in _items.indices -> next
            repeatMode == RepeatMode.ALL -> 0
            else -> null
        }
    }

    fun previousIndex(): Int? {
        if (_items.isEmpty()) return null
        if (repeatMode == RepeatMode.ONE && currentIndex in _items.indices) return currentIndex
        val prev = currentIndex - 1
        return when {
            prev in _items.indices -> prev
            repeatMode == RepeatMode.ALL -> _items.lastIndex
            else -> 0
        }
    }
}
