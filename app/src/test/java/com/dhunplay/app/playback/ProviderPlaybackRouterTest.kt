package com.dhunplay.app.playback

import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.PlaybackRouteDecision
import com.dhunplay.app.domain.model.ProviderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderPlaybackRouterTest {

    @Test
    fun `routes local track to Media3 native player`() {
        val local = MediaItem(
            id = "local:1",
            provider = ProviderType.LOCAL,
            externalId = "1",
            mediaType = MediaType.TRACK,
            title = "Local Song",
            artist = "Artist",
            sourceUrl = "content://media/external/audio/media/1",
            playbackUri = "content://media/external/audio/media/1",
            capabilities = PlaybackCapabilities.NATIVE_LOCAL
        )
        val route = ProviderPlaybackRouter.route(local)
        assertTrue(route is PlaybackRouteDecision.PlayMedia3Local)
        assertEquals("Play in DhunPlay", route.actionLabel)
    }

    @Test
    fun `routes YouTube video and playlist to embedded IFrame player`() {
        val video = MediaItem(
            id = "youtube:video:dQw4w9WgXcQ",
            provider = ProviderType.YOUTUBE,
            externalId = "dQw4w9WgXcQ",
            mediaType = MediaType.VIDEO,
            title = "Video",
            artist = "Channel",
            sourceUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
            capabilities = PlaybackCapabilities.externalOnly(ProviderType.YOUTUBE, "https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        )
        val videoRoute = ProviderPlaybackRouter.route(video)
        assertTrue(videoRoute is PlaybackRouteDecision.PlayYouTubeEmbedded)
        assertEquals("dQw4w9WgXcQ", (videoRoute as PlaybackRouteDecision.PlayYouTubeEmbedded).videoId)
        assertEquals("Play in DhunPlay", videoRoute.actionLabel)

        val playlist = video.copy(
            id = "youtube:playlist:PL123456",
            externalId = "PL123456",
            mediaType = MediaType.PLAYLIST,
            sourceUrl = "https://www.youtube.com/playlist?list=PL123456"
        )
        val playlistRoute = ProviderPlaybackRouter.route(playlist)
        assertTrue(playlistRoute is PlaybackRouteDecision.PlayYouTubeEmbedded)
        assertEquals("PL123456", (playlistRoute as PlaybackRouteDecision.PlayYouTubeEmbedded).playlistId)
    }

    @Test
    fun `routes Spotify track based on installed app and eligibility`() {
        val track = MediaItem(
            id = "spotify:track:4cOdK2wGLETKBW3PvgPWqT",
            provider = ProviderType.SPOTIFY,
            externalId = "4cOdK2wGLETKBW3PvgPWqT",
            mediaType = MediaType.TRACK,
            title = "Song",
            artist = "Artist",
            sourceUrl = "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT",
            capabilities = PlaybackCapabilities.externalOnly(ProviderType.SPOTIFY, "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT")
        )

        val installed = ProviderPlaybackRouter.route(track, isSpotifyAppInstalled = true, isSpotifyPremium = true)
        assertTrue(installed is PlaybackRouteDecision.PlayViaSpotify)
        assertEquals("Play through Spotify", installed.actionLabel)
        assertEquals("spotify:track:4cOdK2wGLETKBW3PvgPWqT", (installed as PlaybackRouteDecision.PlayViaSpotify).spotifyUri)

        val missing = ProviderPlaybackRouter.route(track, isSpotifyAppInstalled = false, isSpotifyPremium = false)
        assertTrue(missing is PlaybackRouteDecision.OpenExternally)
        assertEquals("Open in Spotify", missing.actionLabel)
    }

    @Test
    fun `routes SoundCloud strictly to external app handoff`() {
        val sc = MediaItem(
            id = "soundcloud:track:user/song",
            provider = ProviderType.SOUNDCLOUD,
            externalId = "user/song",
            mediaType = MediaType.TRACK,
            title = "Beat",
            artist = "DJ",
            sourceUrl = "https://soundcloud.com/user/song",
            capabilities = PlaybackCapabilities.externalOnly(ProviderType.SOUNDCLOUD, "https://soundcloud.com/user/song")
        )
        val route = ProviderPlaybackRouter.route(sc)
        assertTrue(route is PlaybackRouteDecision.OpenExternally)
        assertEquals("Open in SoundCloud", route.actionLabel)
    }
}
