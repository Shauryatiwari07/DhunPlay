package com.dhunplay.app.providers

import com.dhunplay.app.domain.model.ProviderType
import java.net.URI
import java.util.Locale

data class ValidatedUrl(
    val original: String,
    val normalized: String,
    val scheme: String,
    val host: String,
    val path: String,
    val query: String?,
    val provider: ProviderType
)

sealed class UrlValidationResult {
    data class Valid(val url: ValidatedUrl) : UrlValidationResult()
    data object InvalidFormat : UrlValidationResult()
    data class UnknownProvider(val host: String) : UrlValidationResult()
}

object UrlValidator {

    private val YOUTUBE_HOSTS = setOf(
        "youtube.com",
        "www.youtube.com",
        "m.youtube.com",
        "music.youtube.com",
        "youtu.be",
        "www.youtu.be"
    )

    private val SPOTIFY_HOSTS = setOf(
        "open.spotify.com",
        "play.spotify.com"
    )

    private val SOUNDCLOUD_HOSTS = setOf(
        "soundcloud.com",
        "www.soundcloud.com",
        "m.soundcloud.com",
        "on.soundcloud.com"
    )

    val ALLOWED_WEB_HOSTS: Set<String> = YOUTUBE_HOSTS + SPOTIFY_HOSTS + SOUNDCLOUD_HOSTS

    fun validate(rawInput: String): UrlValidationResult {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return UrlValidationResult.InvalidFormat

        // Handle Spotify native URIs: spotify:track:4iV5W9uYEdYUVa79Axb7Rh
        if (trimmed.startsWith("spotify:", ignoreCase = true)) {
            val parts = trimmed.split(":")
            if (parts.size >= 3 && parts[1].isNotBlank() && parts[2].isNotBlank()) {
                val type = parts[1].lowercase(Locale.US)
                val id = parts[2].substringBefore("?")
                val validTypes = setOf("track", "album", "playlist", "artist", "episode", "show")
                if (type in validTypes && id.matches(Regex("^[A-Za-z0-9]+$"))) {
                    val webUrl = "https://open.spotify.com/$type/$id"
                    return UrlValidationResult.Valid(
                        ValidatedUrl(
                            original = trimmed,
                            normalized = webUrl,
                            scheme = "https",
                            host = "open.spotify.com",
                            path = "/$type/$id",
                            query = null,
                            provider = ProviderType.SPOTIFY
                        )
                    )
                }
            }
            return UrlValidationResult.InvalidFormat
        }

        // Handle Android content:// URIs for local device audio only
        if (trimmed.startsWith("content://", ignoreCase = true)) {
            return runCatching {
                val uri = URI(trimmed)
                UrlValidationResult.Valid(
                    ValidatedUrl(
                        original = trimmed,
                        normalized = trimmed,
                        scheme = "content",
                        host = uri.host.orEmpty(),
                        path = uri.rawPath.orEmpty(),
                        query = uri.rawQuery,
                        provider = ProviderType.LOCAL
                    )
                )
            }.getOrElse { UrlValidationResult.InvalidFormat }
        }

        // Upgrade bare domain links (e.g. open.spotify.com/...) only if they contain a known host
        val candidate = if (!trimmed.contains("://") && !trimmed.contains(' ') && trimmed.contains('.')) {
            "https://$trimmed"
        } else {
            trimmed
        }

        val uri = runCatching { URI(candidate) }.getOrNull() ?: return UrlValidationResult.InvalidFormat
        val scheme = uri.scheme?.lowercase(Locale.US) ?: return UrlValidationResult.InvalidFormat
        if (scheme != "https" && scheme != "http") {
            return UrlValidationResult.InvalidFormat
        }

        val rawHost = uri.host?.lowercase(Locale.US)?.trimEnd('.') ?: return UrlValidationResult.InvalidFormat
        if (rawHost.isBlank() || !rawHost.contains('.')) {
            return UrlValidationResult.InvalidFormat
        }

        val provider = detectProviderByHost(rawHost)
        if (provider == ProviderType.UNKNOWN) {
            return UrlValidationResult.UnknownProvider(rawHost)
        }

        // Normalize http -> https for allowlisted media hosts
        val path = uri.rawPath.orEmpty()
        val query = uri.rawQuery
        val normalized = buildString {
            append("https://")
            append(rawHost)
            append(path)
            if (!query.isNullOrBlank()) {
                append('?')
                append(query)
            }
        }

        return UrlValidationResult.Valid(
            ValidatedUrl(
                original = trimmed,
                normalized = normalized,
                scheme = "https",
                host = rawHost,
                path = path,
                query = query,
                provider = provider
            )
        )
    }

    fun detectProviderByHost(host: String): ProviderType {
        val h = host.lowercase(Locale.US).trimEnd('.')
        return when {
            h in YOUTUBE_HOSTS -> ProviderType.YOUTUBE
            h in SPOTIFY_HOSTS -> ProviderType.SPOTIFY
            h in SOUNDCLOUD_HOSTS -> ProviderType.SOUNDCLOUD
            else -> ProviderType.UNKNOWN
        }
    }

    fun parseQueryParams(query: String?): Map<String, String> {
        if (query.isNullOrBlank()) return emptyMap()
        return query.split("&")
            .mapNotNull { pair ->
                val idx = pair.indexOf('=')
                if (idx <= 0) null
                else {
                    val key = pair.substring(0, idx)
                    val value = pair.substring(idx + 1)
                    key to value
                }
            }
            .toMap()
    }
}
