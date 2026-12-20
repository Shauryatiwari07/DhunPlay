package com.dhunplay.app.providers

import com.dhunplay.app.domain.model.ProviderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlValidatorTest {

    @Test
    fun `validates standard YouTube watch URL`() {
        val result = UrlValidator.validate("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertTrue(result is UrlValidationResult.Valid)
        val valid = result as UrlValidationResult.Valid
        assertEquals(ProviderType.YOUTUBE, valid.url.provider)
        assertEquals("www.youtube.com", valid.url.host)
    }

    @Test
    fun `validates short youtu be URL and upgrades http to https`() {
        val result = UrlValidator.validate("http://youtu.be/dQw4w9WgXcQ")
        assertTrue(result is UrlValidationResult.Valid)
        val valid = result as UrlValidationResult.Valid
        assertEquals("https", valid.url.scheme)
        assertEquals(ProviderType.YOUTUBE, valid.url.provider)
        assertTrue(valid.url.normalized.startsWith("https://"))
    }

    @Test
    fun `validates Spotify web URL and native URI`() {
        val web = UrlValidator.validate("https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT?si=abc")
        assertTrue(web is UrlValidationResult.Valid)
        assertEquals(ProviderType.SPOTIFY, (web as UrlValidationResult.Valid).url.provider)

        val nativeUri = UrlValidator.validate("spotify:album:1ATL5GLyefJaxhQzSPVrLX")
        assertTrue(nativeUri is UrlValidationResult.Valid)
        val valid = nativeUri as UrlValidationResult.Valid
        assertEquals(ProviderType.SPOTIFY, valid.url.provider)
        assertEquals("https://open.spotify.com/album/1ATL5GLyefJaxhQzSPVrLX", valid.url.normalized)
    }

    @Test
    fun `validates SoundCloud URL`() {
        val result = UrlValidator.validate("https://soundcloud.com/artist-name/cool-track")
        assertTrue(result is UrlValidationResult.Valid)
        assertEquals(ProviderType.SOUNDCLOUD, (result as UrlValidationResult.Valid).url.provider)
    }

    @Test
    fun `validates local content URI`() {
        val result = UrlValidator.validate("content://media/external/audio/media/42")
        assertTrue(result is UrlValidationResult.Valid)
        assertEquals(ProviderType.LOCAL, (result as UrlValidationResult.Valid).url.provider)
    }

    @Test
    fun `rejects unknown provider host`() {
        val result = UrlValidator.validate("https://example.com/music/song.mp3")
        assertTrue(result is UrlValidationResult.UnknownProvider)
        assertEquals("example.com", (result as UrlValidationResult.UnknownProvider).host)
    }

    @Test
    fun `rejects blank, malformed, and dangerous schemes`() {
        assertTrue(UrlValidator.validate("") is UrlValidationResult.InvalidFormat)
        assertTrue(UrlValidator.validate("   ") is UrlValidationResult.InvalidFormat)
        assertTrue(UrlValidator.validate("not a url at all") is UrlValidationResult.InvalidFormat)
        assertTrue(UrlValidator.validate("javascript:alert(1)") is UrlValidationResult.InvalidFormat)
        assertTrue(UrlValidator.validate("file:///etc/passwd") is UrlValidationResult.InvalidFormat)
    }
}
