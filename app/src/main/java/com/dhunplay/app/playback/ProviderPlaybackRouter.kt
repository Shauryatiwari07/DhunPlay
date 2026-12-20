package com.dhunplay.app.playback

import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.MediaType
import com.dhunplay.app.domain.model.PlaybackRouteDecision
import com.dhunplay.app.domain.model.ProviderType

/**
 * Pure Kotlin provider-aware playback router.
 * Never forces Spotify/YouTube/SoundCloud protected streams through Media3.
 * Routes every MediaItem strictly to its authorized playback mechanism.
 */
object ProviderPlaybackRouter {

    fun route(
        item: MediaItem,
        isSpotifyAppInstalled: Boolean = false,
        isSpotifyPremium: Boolean = false
    ): PlaybackRouteDecision {
        return when (item.provider) {
            ProviderType.LOCAL -> {
                if (item.capabilities.canPlayNatively && !item.playbackUri.isNullOrBlank()) {
                    PlaybackRouteDecision.PlayMedia3Local(item)
                } else {
                    PlaybackRouteDecision.OpenExternally(
                        media = item,
                        url = item.sourceUrl,
                        packageName = null,
                        reason = "Local audio URI is not accessible for native playback."
                    )
                }
            }

            ProviderType.YOUTUBE -> {
                when (item.mediaType) {
                    MediaType.VIDEO, MediaType.TRACK -> {
                        if (item.externalId.matches(Regex("^[A-Za-z0-9_-]{11}$"))) {
                            PlaybackRouteDecision.PlayYouTubeEmbedded(
                                media = item,
                                videoId = item.externalId
                            )
                        } else {
                            PlaybackRouteDecision.OpenExternally(
                                media = item,
                                url = item.sourceUrl,
                                packageName = ProviderType.YOUTUBE.officialPackage,
                                reason = "Could not extract a valid YouTube video ID for embedded playback."
                            )
                        }
                    }
                    MediaType.PLAYLIST -> {
                        if (item.externalId.isNotBlank()) {
                            PlaybackRouteDecision.PlayYouTubeEmbedded(
                                media = item,
                                playlistId = item.externalId
                            )
                        } else {
                            PlaybackRouteDecision.OpenExternally(
                                media = item,
                                url = item.sourceUrl,
                                packageName = ProviderType.YOUTUBE.officialPackage,
                                reason = "Open this playlist in the official YouTube app."
                            )
                        }
                    }
                    else -> PlaybackRouteDecision.OpenExternally(
                        media = item,
                        url = item.sourceUrl,
                        packageName = ProviderType.YOUTUBE.officialPackage,
                        reason = "Channels and unsupported YouTube pages open in the official YouTube app."
                    )
                }
            }

            ProviderType.SPOTIFY -> {
                val segment = when (item.mediaType) {
                    MediaType.TRACK -> "track"
                    MediaType.ALBUM -> "album"
                    MediaType.PLAYLIST -> "playlist"
                    MediaType.ARTIST -> "artist"
                    MediaType.PODCAST -> "show"
                    MediaType.EPISODE -> "episode"
                    else -> null
                }
                val spotifyUri = if (segment != null && item.externalId.isNotBlank()) {
                    "spotify:$segment:${item.externalId}"
                } else {
                    item.sourceUrl
                }
                if (isSpotifyAppInstalled) {
                    val reason = if (isSpotifyPremium) {
                        "Plays directly through the installed Spotify app (eligible account)."
                    } else {
                        "Opens in the installed Spotify app (full on-demand track selection requires Spotify Premium)."
                    }
                    PlaybackRouteDecision.PlayViaSpotify(
                        media = item,
                        spotifyUri = spotifyUri,
                        reason = reason
                    )
                } else {
                    PlaybackRouteDecision.OpenExternally(
                        media = item,
                        url = item.sourceUrl,
                        packageName = null,
                        reason = "Spotify app is not installed on this device. Open in browser to continue."
                    )
                }
            }

            ProviderType.SOUNDCLOUD -> PlaybackRouteDecision.OpenExternally(
                media = item,
                url = item.sourceUrl,
                packageName = ProviderType.SOUNDCLOUD.officialPackage,
                reason = "SoundCloud direct streaming requires authorized partner API access. Open in SoundCloud to listen."
            )

            ProviderType.UNKNOWN -> PlaybackRouteDecision.OpenExternally(
                media = item,
                url = item.sourceUrl,
                packageName = null,
                reason = "This platform is not supported for in-app playback."
            )
        }
    }
}
