package com.dhunplay.app.core.network

import java.util.concurrent.ConcurrentHashMap

/**
 * Simple thread-safe in-memory TTL cache for provider discovery & metadata calls.
 * Helps protect API quotas (especially YouTube Data API v3) and improves navigation speed.
 */
class InMemoryCache<K : Any, V : Any>(
    private val defaultTtlMs: Long = 5 * 60 * 1000L,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) {
    private data class Entry<V>(val value: V, val expiresAtMs: Long)

    private val map = ConcurrentHashMap<K, Entry<V>>()

    fun get(key: K): V? {
        val entry = map[key] ?: return null
        if (clockMs() > entry.expiresAtMs) {
            map.remove(key)
            return null
        }
        return entry.value
    }

    fun put(key: K, value: V, ttlMs: Long = defaultTtlMs) {
        map[key] = Entry(value = value, expiresAtMs = clockMs() + ttlMs)
    }

    fun invalidate(key: K) {
        map.remove(key)
    }

    fun clear() {
        map.clear()
    }
}
