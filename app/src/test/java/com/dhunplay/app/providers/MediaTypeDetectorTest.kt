package com.dhunplay.app.providers

import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.ProviderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaTypeDetectorTest {

    private fun detect(raw: String): DetectedMediaInfo {
        val valid = UrlValidator.validate(raw) as UrlValidationResult.Valid
        return MediaTypeDetector.detect(valid.url)
    }

    @Test
    fun `detects YouTube video, short, playlist, channel, and music track`() {
        val watch = detect("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertEquals(MediaType.VIDEO, watch.mediaType)
        assertEquals("dQw4w9WgXcQ", watch.externalId)

        val shortUrl = detect("https://youtu.be/dQw4w9WgXcQ")
        assertEquals(MediaType.VIDEO, shortUrl.mediaType)
        assertEquals("dQw4w9WgXcQ", shortUrl.externalId)

        val shorts = detect("https://www.youtube.com/shorts/dQw4w9WgXcQ")
        assertEquals(MediaType.VIDEO, shorts.mediaType)
        assertEquals("dQw4w9WgXcQ", shorts.externalId)

        val playlist = detect("https://www.youtube.com/playlist?list=PL1234567890")
        assertEquals(MediaType.PLAYLIST, playlist.mediaType)
        assertEquals("PL1234567890", playlist.externalId)

        val channel = detect("https://www.youtube.com/@GoogleDevelopers")
        assertEquals(MediaType.ARTIST, channel.mediaType)
        assertEquals("@GoogleDevelopers", channel.externalId)

        val musicTrack = detect("https://music.youtube.com/watch?v=dQw4w9WgXcQ")
        assertEquals(MediaType.TRACK, musicTrack.mediaType)
        assertTrue(musicTrack.isMusicSubtype)
    }

    @Test
    fun `detects Spotify track, album, playlist, artist, show, episode, and localized URLs`() {
        assertEquals(MediaType.TRACK, detect("https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT").mediaType)
        assertEquals("4cOdK2wGLETKBW3PvgPWqT", detect("https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT").externalId)
        assertEquals(MediaType.ALBUM, detect("https://open.spotify.com/album/1ATL5GLyefJaxhQzSPVrLX").mediaType)
        assertEquals(MediaType.PLAYLIST, detect("https://open.spotify.com/playlist/37i9dQZF1DXcBWIGoYBM5M").mediaType)
        assertEquals(MediaType.ARTIST, detect("https://open.spotify.com/artist/06HL4z0CvFAxyc27GXpf02").mediaType)
        assertEquals(MediaType.PODCAST, detect("https://open.spotify.com/show/2MAi0BvDc6GTFvKFPXnkCL").mediaType)
        assertEquals(MediaType.EPISODE, detect("https://open.spotify.com/episode/512ojhOuo1ktJprKbVcKyQ").mediaType)
        assertEquals(MediaType.TRACK, detect("https://open.spotify.com/intl-en/track/4cOdK2wGLETKBW3PvgPWqT").mediaType)
    }

    @Test
    fun `detects SoundCloud track, playlist set, and artist`() {
        val track = detect("https://soundcloud.com/lofi-girl/midnight-coffee")
        assertEquals(ProviderType.SOUNDCLOUD, track.provider)
        assertEquals(MediaType.TRACK, track.mediaType)
        assertEquals("lofi-girl/midnight-coffee", track.externalId)

        val set = detect("https://soundcloud.com/lofi-girl/sets/study-beats")
        assertEquals(MediaType.PLAYLIST, set.mediaType)
        assertEquals("lofi-girl/sets/study-beats", set.externalId)

        val artist = detect("https://soundcloud.com/lofi-girl")
        assertEquals(MediaType.ARTIST, artist.mediaType)
        assertEquals("lofi-girl", artist.externalId)
    }
}
