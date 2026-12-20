package com.dhunplay.app.data.remote

import com.dhunplay.app.data.remote.dto.OEmbedResponseDto
import com.dhunplay.app.data.remote.dto.SpotifyAlbumDto
import com.dhunplay.app.data.remote.dto.SpotifyNewReleasesResponseDto
import com.dhunplay.app.data.remote.dto.SpotifyPagingDto
import com.dhunplay.app.data.remote.dto.SpotifyPlaylistDto
import com.dhunplay.app.data.remote.dto.SpotifyProfileDto
import com.dhunplay.app.data.remote.dto.SpotifySearchResponseDto
import com.dhunplay.app.data.remote.dto.SpotifyTokenResponseDto
import com.dhunplay.app.data.remote.dto.SpotifyTrackDto
import com.dhunplay.app.data.remote.dto.YouTubeSearchResponseDto
import com.dhunplay.app.data.remote.dto.YouTubeVideosResponseDto
import retrofit2.Response
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface OEmbedApiService {
    @GET
    suspend fun fetchOEmbed(@Url fullUrl: String): Response<OEmbedResponseDto>
}

interface YouTubeApiService {
    @GET("youtube/v3/search")
    suspend fun search(
        @Query("part") part: String = "snippet",
        @Query("q") query: String,
        @Query("type") type: String = "video,playlist,channel",
        @Query("maxResults") maxResults: Int = 15,
        @Query("videoCategoryId") videoCategoryId: String? = null,
        @Query("regionCode") regionCode: String? = null,
        @Query("pageToken") pageToken: String? = null,
        @Query("key") apiKey: String
    ): Response<YouTubeSearchResponseDto>

    @GET("youtube/v3/videos")
    suspend fun getVideos(
        @Query("part") part: String = "snippet,contentDetails,status",
        @Query("id") ids: String? = null,
        @Query("chart") chart: String? = null,
        @Query("videoCategoryId") videoCategoryId: String? = null,
        @Query("regionCode") regionCode: String? = null,
        @Query("maxResults") maxResults: Int = 12,
        @Query("pageToken") pageToken: String? = null,
        @Query("key") apiKey: String
    ): Response<YouTubeVideosResponseDto>
}

interface SpotifyAuthApiService {
    @FormUrlEncoded
    @POST("api/token")
    suspend fun exchangeCode(
        @Field("grant_type") grantType: String = "authorization_code",
        @Field("code") code: String,
        @Field("redirect_uri") redirectUri: String,
        @Field("client_id") clientId: String,
        @Field("code_verifier") codeVerifier: String
    ): Response<SpotifyTokenResponseDto>

    @FormUrlEncoded
    @POST("api/token")
    suspend fun refreshToken(
        @Field("grant_type") grantType: String = "refresh_token",
        @Field("refresh_token") refreshToken: String,
        @Field("client_id") clientId: String
    ): Response<SpotifyTokenResponseDto>
}

interface SpotifyWebApiService {
    @GET("v1/me")
    suspend fun getCurrentProfile(
        @Header("Authorization") bearer: String
    ): Response<SpotifyProfileDto>

    @GET("v1/me/playlists")
    suspend fun getUserPlaylists(
        @Header("Authorization") bearer: String,
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): Response<SpotifyPagingDto<SpotifyPlaylistDto>>

    @GET("v1/browse/new-releases")
    suspend fun getNewReleases(
        @Header("Authorization") bearer: String,
        @Query("country") country: String? = null,
        @Query("limit") limit: Int = 12,
        @Query("offset") offset: Int = 0
    ): Response<SpotifyNewReleasesResponseDto>

    @GET("v1/search")
    suspend fun search(
        @Header("Authorization") bearer: String,
        @Query("q") query: String,
        @Query("type") type: String = "track,album,artist,playlist",
        @Query("limit") limit: Int = 12,
        @Query("offset") offset: Int = 0
    ): Response<SpotifySearchResponseDto>

    @GET("v1/tracks/{id}")
    suspend fun getTrack(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    ): Response<SpotifyTrackDto>

    @GET("v1/albums/{id}")
    suspend fun getAlbum(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    ): Response<SpotifyAlbumDto>

    @GET("v1/playlists/{id}")
    suspend fun getPlaylist(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    ): Response<SpotifyPlaylistDto>
}
