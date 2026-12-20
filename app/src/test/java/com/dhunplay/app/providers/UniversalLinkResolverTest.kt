package com.dhunplay.app.providers

import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaResult
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.ResolutionError
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class UniversalLinkResolverTest {

    @Test
    fun `returns invalid URL unsupported result for malformed input`() = runTest {
        val registry = ProviderRegistry(emptySet())
        val resolver = UniversalLinkResolver(registry)

        val result = resolver.resolve("not a link")
        assertTrue(result is MediaResult.Unsupported)
        assertEquals(ResolutionError.InvalidUrl, (result as MediaResult.Unsupported).error)
    }

    @Test
    fun `returns unknown provider unsupported result for non-allowlisted domain`() = runTest {
        val registry = ProviderRegistry(emptySet())
        val resolver = UniversalLinkResolver(registry)

        val result = resolver.resolve("https://unsupported-site.example/track/1")
        assertTrue(result is MediaResult.Unsupported)
        assertEquals(ResolutionError.UnknownProvider, (result as MediaResult.Unsupported).error)
    }

    @Test
    fun `routes valid Spotify URL to Spotify provider adapter`() = runTest {
        val fakeItem = MediaItem(
            id = "spotify:track:4cOdK2wGLETKBW3PvgPWqT",
            provider = ProviderType.SPOTIFY,
            externalId = "4cOdK2wGLETKBW3PvgPWqT",
            mediaType = MediaType.TRACK,
            title = "Sample Track",
            artist = "Sample Artist",
            sourceUrl = "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT",
            capabilities = PlaybackCapabilities.externalOnly(
                ProviderType.SPOTIFY,
                "https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT"
            )
        )
        val spotifyProvider = mockk<MediaProvider> {
            every { type } returns ProviderType.SPOTIFY
            every { canHandle(any()) } returns true
            coEvery { resolve(any()) } returns MediaResult.ExternalOnly(fakeItem, "Open in Spotify")
        }
        val resolver = UniversalLinkResolver(ProviderRegistry(setOf(spotifyProvider)))

        val result = resolver.resolve("https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT")
        assertTrue(result is MediaResult.ExternalOnly)
        assertEquals("Sample Track", (result as MediaResult.ExternalOnly).media.title)
    }

    @Test
    fun `maps IOException from provider into retryable network failure`() = runTest {
        val ytProvider = mockk<MediaProvider> {
            every { type } returns ProviderType.YOUTUBE
            every { canHandle(any()) } returns true
            coEvery { resolve(any()) } throws IOException("No route to host")
        }
        val resolver = UniversalLinkResolver(ProviderRegistry(setOf(ytProvider)))

        val result = resolver.resolve("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertTrue(result is MediaResult.Failed)
        val failed = result as MediaResult.Failed
        assertTrue(failed.retryable)
        assertTrue(failed.error is ResolutionError.NetworkError)
    }
}
