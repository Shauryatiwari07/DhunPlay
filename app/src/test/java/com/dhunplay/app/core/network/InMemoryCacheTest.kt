package com.dhunplay.app.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class InMemoryCacheTest {

    @Test
    fun `returns cached value before TTL expires and evicts after expiry`() {
        var now = 1_000L
        val cache = InMemoryCache<String, String>(defaultTtlMs = 500L, clockMs = { now })

        cache.put("key", "value")
        assertEquals("value", cache.get("key"))

        now = 1_500L
        assertEquals("value", cache.get("key"))

        now = 1_501L
        assertNull(cache.get("key"))
    }

    @Test
    fun `invalidate and clear remove entries`() {
        val cache = InMemoryCache<String, Int>()
        cache.put("a", 1)
        cache.put("b", 2)
        cache.invalidate("a")
        assertNull(cache.get("a"))
        assertEquals(2, cache.get("b"))
        cache.clear()
        assertNull(cache.get("b"))
    }
}
