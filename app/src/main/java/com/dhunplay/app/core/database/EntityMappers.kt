package com.dhunplay.app.core.database

import com.dhunplay.app.core.database.entity.MediaEntity
import com.dhunplay.app.core.database.entity.RecentLinkEntity
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackCapabilities
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.domain.model.RecentLinkEntry

fun MediaItem.toEntity(): MediaEntity = MediaEntity(
    id = id,
    provider = provider.name,
    externalId = externalId,
    mediaType = mediaType.name,
    title = title,
    artist = artist,
    album = album,
    artworkUrl = artworkUrl,
    durationMs = durationMs,
    sourceUrl = sourceUrl,
    playbackUri = playbackUri,
    description = description,
    canPlayNatively = capabilities.canPlayNatively,
    supportsBackgroundAudio = capabilities.supportsBackgroundAudio,
    supportsQueue = capabilities.supportsQueue,
    supportsSeeking = capabilities.supportsSeeking,
    requiresAuth = capabilities.requiresAuth,
    externalOpenUrl = capabilities.externalOpenUrl,
    externalPackageName = capabilities.externalPackageName,
    capabilitySummary = capabilities.capabilitySummary,
    addedAtMs = addedAtMs
)

fun MediaEntity.toDomain(): MediaItem = MediaItem(
    id = id,
    provider = ProviderType.fromName(provider),
    externalId = externalId,
    mediaType = MediaType.fromName(mediaType),
    title = title,
    artist = artist,
    album = album,
    artworkUrl = artworkUrl,
    durationMs = durationMs,
    sourceUrl = sourceUrl,
    playbackUri = playbackUri,
    description = description,
    capabilities = PlaybackCapabilities(
        canPlayNatively = canPlayNatively,
        supportsBackgroundAudio = supportsBackgroundAudio,
        supportsQueue = supportsQueue,
        supportsSeeking = supportsSeeking,
        requiresAuth = requiresAuth,
        externalOpenUrl = externalOpenUrl,
        externalPackageName = externalPackageName,
        capabilitySummary = capabilitySummary
    ),
    addedAtMs = addedAtMs
)

fun RecentLinkEntity.toDomain(): RecentLinkEntry = RecentLinkEntry(
    id = id,
    url = url,
    provider = ProviderType.fromName(provider),
    mediaType = MediaType.fromName(mediaType),
    title = title,
    subtitle = subtitle,
    artworkUrl = artworkUrl,
    statusLabel = statusLabel,
    openedAtMs = openedAtMs
)
