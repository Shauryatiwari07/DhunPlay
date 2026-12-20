package com.dhunplay.app.playback

import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.RepeatMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PlaybackQueueTest {

    private fun localTrack(index: Int) = MediaItem(
        id = "local:$index",
        provider = ProviderType.LOCAL,
        externalId = "$index",
        mediaType = MediaType.TRACK,
        title = "Track $index",
        artist = "Artist $index",
        sourceUrl = "content://media/external/audio/media/$index",
        playbackUri = "content://media/external/audio/media/$index",
        capabilities = PlaybackCapabilities.NATIVE_LOCAL
    )

    private fun externalItem() = MediaItem(
        id = "spotify:track:1234567890",
        provider = ProviderType.SPOTIFY,
        externalId = "1234567890",
        mediaType = MediaType.TRACK,
        title = "External Track",
        artist = "Artist",
        sourceUrl = "https://open.spotify.com/track/1234567890",
        capabilities = PlaybackCapabilities.externalOnly(ProviderType.SPOTIFY, "https://open.spotify.com/track/1234567890")
    )

    @Test
    fun `filters out non-native external items when building playback queue`() {
        val queue = PlaybackQueue()
        queue.setQueue(listOf(localTrack(1), externalItem(), localTrack(2)), startIndex = 0)
        assertEquals(2, queue.items.size)
        assertEquals("local:1", queue.currentItem?.id)
    }

    @Test
    fun `respects repeat OFF, ALL, and ONE modes for nextIndex`() {
        val queue = PlaybackQueue()
        queue.setQueue(listOf(localTrack(1), localTrack(2)), startIndex = 1)

        // OFF at end -> null
        assertNull(queue.nextIndex())

        // ALL at end -> wraps to 0
        assertEquals(RepeatMode.ALL, queue.cycleRepeatMode())
        assertEquals(0, queue.nextIndex())

        // ONE -> stays at current index
        assertEquals(RepeatMode.ONE, queue.cycleRepeatMode())
        assertEquals(1, queue.nextIndex())

        // Cycle back to OFF
        assertEquals(RepeatMode.OFF, queue.cycleRepeatMode())
    }

    @Test
    fun `shuffle picks a different track when queue has multiple items`() {
        val queue = PlaybackQueue(random = Random(42))
        queue.setQueue(listOf(localTrack(1), localTrack(2), localTrack(3)), startIndex = 0)
        assertTrue(queue.toggleShuffle())
        val next = queue.nextIndex()
        assertTrue(next != null && next != 0 && next in 1..2)
    }

    @Test
    fun `handles removeAt and move correctly`() {
        val queue = PlaybackQueue()
        queue.setQueue(listOf(localTrack(1), localTrack(2), localTrack(3)), startIndex = 2)
        queue.move(2, 0)
        assertEquals("local:3", queue.items[0].id)
        assertEquals(0, queue.currentIndex)

        assertTrue(queue.removeAt(0))
        assertEquals(2, queue.items.size)
        assertFalse(queue.removeAt(10))
    }
}
