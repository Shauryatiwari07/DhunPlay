package com.dhunplay.app.providers.local

import com.dhunplay.app.domain.model.LocalAudioFile
import com.dhunplay.app.domain.model.LocalSortOrder
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.ProviderType
import org.junit.Assert.assertEquals
import org.junit.Test

class LocalLibraryOrganizerTest {

    private fun track(
        id: String,
        title: String,
        artist: String,
        album: String?,
        folder: String,
        dateAddedSec: Long,
        durationMs: Long
    ) = LocalAudioFile(
        media = MediaItem(
            id = id,
            provider = ProviderType.LOCAL,
            externalId = id,
            mediaType = MediaType.TRACK,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            sourceUrl = "content://media/$id",
            playbackUri = "content://media/$id",
            capabilities = PlaybackCapabilities.NATIVE_LOCAL
        ),
        folderName = folder,
        dateAddedSec = dateAddedSec
    )

    private val sample = listOf(
        track("1", "Zephyr", "Ravi", "Night", "Music", 100L, 180_000L),
        track("2", "Amber", "Asha", "Morning", "Downloads", 300L, 240_000L),
        track("3", "Breeze", "Asha", null, "Music", 200L, 120_000L)
    )

    @Test
    fun `sorts tracks by date added, title, artist, and duration`() {
        assertEquals(listOf("2", "3", "1"), LocalLibraryOrganizer.sortTracks(sample, LocalSortOrder.DATE_ADDED).map { it.media.id })
        assertEquals(listOf("2", "3", "1"), LocalLibraryOrganizer.sortTracks(sample, LocalSortOrder.TITLE).map { it.media.id })
        assertEquals(listOf("2", "3", "1"), LocalLibraryOrganizer.sortTracks(sample, LocalSortOrder.ARTIST).map { it.media.id })
        assertEquals(listOf("2", "1", "3"), LocalLibraryOrganizer.sortTracks(sample, LocalSortOrder.DURATION).map { it.media.id })
    }

    @Test
    fun `groups tracks accurately by artist, album, and folder`() {
        val artists = LocalLibraryOrganizer.groupByArtist(sample)
        assertEquals(2, artists.size)
        assertEquals("Asha", artists[0].name)
        assertEquals(2, artists[0].trackCount)

        val albums = LocalLibraryOrganizer.groupByAlbum(sample)
        assertEquals(listOf("Morning", "Night", "Singles"), albums.map { it.name })

        val folders = LocalLibraryOrganizer.groupByFolder(sample)
        assertEquals(listOf("Downloads", "Music"), folders.map { it.name })
        assertEquals(2, folders.first { it.name == "Music" }.trackCount)
    }
}
