package com.dhunplay.app.data.remote.dto

import com.google.gson.annotations.SerializedName

data class OEmbedResponseDto(
    @SerializedName("title") val title: String? = null,
    @SerializedName("author_name") val authorName: String? = null,
    @SerializedName("author_url") val authorUrl: String? = null,
    @SerializedName("provider_name") val providerName: String? = null,
    @SerializedName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("type") val type: String? = null
)

// YouTube Data API v3 DTOs
data class YouTubeSearchResponseDto(
    @SerializedName("nextPageToken") val nextPageToken: String? = null,
    @SerializedName("items") val items: List<YouTubeSearchItemDto> = emptyList()
)

data class YouTubeSearchItemDto(
    @SerializedName("id") val id: YouTubeResourceIdDto? = null,
    @SerializedName("snippet") val snippet: YouTubeSnippetDto? = null
)

data class YouTubeResourceIdDto(
    @SerializedName("kind") val kind: String? = null,
    @SerializedName("videoId") val videoId: String? = null,
    @SerializedName("playlistId") val playlistId: String? = null,
    @SerializedName("channelId") val channelId: String? = null
)

data class YouTubeSnippetDto(
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("channelTitle") val channelTitle: String? = null,
    @SerializedName("thumbnails") val thumbnails: YouTubeThumbnailsDto? = null
)

data class YouTubeThumbnailsDto(
    @SerializedName("high") val high: YouTubeThumbnailDto? = null,
    @SerializedName("medium") val medium: YouTubeThumbnailDto? = null,
    @SerializedName("default") val defaultThumb: YouTubeThumbnailDto? = null
)

data class YouTubeThumbnailDto(
    @SerializedName("url") val url: String? = null
)

data class YouTubeVideosResponseDto(
    @SerializedName("nextPageToken") val nextPageToken: String? = null,
    @SerializedName("items") val items: List<YouTubeVideoItemDto> = emptyList()
)

data class YouTubeVideoItemDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("snippet") val snippet: YouTubeSnippetDto? = null,
    @SerializedName("contentDetails") val contentDetails: YouTubeContentDetailsDto? = null,
    @SerializedName("status") val status: YouTubeVideoStatusDto? = null
)

data class YouTubeContentDetailsDto(
    @SerializedName("duration") val duration: String? = null
)

data class YouTubeVideoStatusDto(
    @SerializedName("embeddable") val embeddable: Boolean? = true
)

// Spotify Web API DTOs
data class SpotifyTokenResponseDto(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("token_type") val tokenType: String? = null,
    @SerializedName("expires_in") val expiresIn: Long = 3600L,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("scope") val scope: String? = null
)

data class SpotifyProfileDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("display_name") val displayName: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("product") val product: String? = null,
    @SerializedName("images") val images: List<SpotifyImageDto> = emptyList()
)

data class SpotifyImageDto(
    @SerializedName("url") val url: String? = null
)

data class SpotifySearchResponseDto(
    @SerializedName("tracks") val tracks: SpotifyPagingDto<SpotifyTrackDto>? = null,
    @SerializedName("albums") val albums: SpotifyPagingDto<SpotifyAlbumDto>? = null,
    @SerializedName("artists") val artists: SpotifyPagingDto<SpotifyArtistDto>? = null,
    @SerializedName("playlists") val playlists: SpotifyPagingDto<SpotifyPlaylistDto>? = null
)

data class SpotifyNewReleasesResponseDto(
    @SerializedName("albums") val albums: SpotifyPagingDto<SpotifyAlbumDto>? = null
)

data class SpotifyPagingDto<T>(
    @SerializedName("items") val items: List<T?> = emptyList(),
    @SerializedName("next") val next: String? = null,
    @SerializedName("offset") val offset: Int = 0,
    @SerializedName("total") val total: Int = 0
)

data class SpotifyTrackDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("duration_ms") val durationMs: Long = 0L,
    @SerializedName("artists") val artists: List<SpotifySimpleArtistDto> = emptyList(),
    @SerializedName("album") val album: SpotifyAlbumDto? = null,
    @SerializedName("external_urls") val externalUrls: SpotifyExternalUrlsDto? = null
)

data class SpotifySimpleArtistDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null
)

data class SpotifyAlbumDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("images") val images: List<SpotifyImageDto> = emptyList(),
    @SerializedName("artists") val artists: List<SpotifySimpleArtistDto> = emptyList(),
    @SerializedName("external_urls") val externalUrls: SpotifyExternalUrlsDto? = null
)

data class SpotifyArtistDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("images") val images: List<SpotifyImageDto> = emptyList(),
    @SerializedName("external_urls") val externalUrls: SpotifyExternalUrlsDto? = null
)

data class SpotifyPlaylistDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("owner") val owner: SpotifyOwnerDto? = null,
    @SerializedName("images") val images: List<SpotifyImageDto> = emptyList(),
    @SerializedName("external_urls") val externalUrls: SpotifyExternalUrlsDto? = null
)

data class SpotifyOwnerDto(
    @SerializedName("display_name") val displayName: String? = null
)

data class SpotifyExternalUrlsDto(
    @SerializedName("spotify") val spotify: String? = null
)
