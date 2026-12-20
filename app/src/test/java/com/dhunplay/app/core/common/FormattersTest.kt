package com.dhunplay.app.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattersTest {

    @Test
    fun `formats durations accurately`() {
        assertEquals("0:00", formatDuration(0L))
        assertEquals("0:00", formatDuration(-500L))
        assertEquals("0:42", formatDuration(42_000L))
        assertEquals("3:05", formatDuration(185_000L))
        assertEquals("1:02:03", formatDuration(3_723_000L))
    }

    @Test
    fun `extracts first URL from shared text snippets`() {
        val shared = "Check out this song! https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT?si=xyz."
        assertEquals("https://open.spotify.com/track/4cOdK2wGLETKBW3PvgPWqT?si=xyz", extractFirstUrl(shared))
        assertEquals("spotify:track:4cOdK2wGLETKBW3PvgPWqT", extractFirstUrl("spotify:track:4cOdK2wGLETKBW3PvgPWqT"))
        assertNull(extractFirstUrl("No link here at all"))
    }
}
