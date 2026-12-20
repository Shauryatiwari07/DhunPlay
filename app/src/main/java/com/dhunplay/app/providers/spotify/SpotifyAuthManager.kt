package com.dhunplay.app.providers.spotify

import android.content.Context
import android.net.Uri
import android.util.Base64
import androidx.browser.customtabs.CustomTabsIntent
import com.dhunplay.app.core.security.SecureStorage
import com.dhunplay.app.data.remote.SpotifyAuthApiService
import com.dhunplay.app.data.remote.SpotifyWebApiService
import com.dhunplay.app.domain.model.SpotifyProfile
import com.dhunplay.app.providers.ProviderCredentials
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Official Spotify OAuth 2.0 + PKCE manager.
 * Tokens, refresh tokens, and PKCE verifiers are stored strictly inside Android Keystore-backed
 * SecureStorage. No client secret is embedded anywhere in the app.
 */
@Singleton
class SpotifyAuthManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val secureStorage: SecureStorage,
    private val authApi: SpotifyAuthApiService,
    private val webApi: SpotifyWebApiService,
    private val credentials: ProviderCredentials
) {
    private val _isConnected = MutableStateFlow(hasValidSession())
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _profile = MutableStateFlow<SpotifyProfile?>(null)
    val profile: StateFlow<SpotifyProfile?> = _profile.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    fun isClientIdConfigured(): Boolean = credentials.getSpotifyClientId().isNotBlank()

    fun hasValidSession(): Boolean =
        !secureStorage.getString(SecureStorage.KEY_SPOTIFY_ACCESS_TOKEN).isNullOrBlank()

    fun startAuthorization(): Result<Unit> {
        val clientId = credentials.getSpotifyClientId()
        if (clientId.isBlank()) {
            return Result.failure(IllegalStateException("Spotify Client ID is required. Configure it in Settings or local.properties."))
        }
        return runCatching {
            val codeVerifier = generateCodeVerifier()
            val codeChallenge = generateCodeChallenge(codeVerifier)
            val state = generateRandomState()

            secureStorage.putString(SecureStorage.KEY_SPOTIFY_PKCE_VERIFIER, codeVerifier)
            secureStorage.putString(SecureStorage.KEY_SPOTIFY_OAUTH_STATE, state)
            _authError.value = null

            val authUri = Uri.parse("https://accounts.spotify.com/authorize").buildUpon()
                .appendQueryParameter("client_id", clientId)
                .appendQueryParameter("response_type", "code")
                .appendQueryParameter("redirect_uri", credentials.getSpotifyRedirectUri())
                .appendQueryParameter("code_challenge_method", "S256")
                .appendQueryParameter("code_challenge", codeChallenge)
                .appendQueryParameter("state", state)
                .appendQueryParameter("scope", OAUTH_SCOPES)
                .build()

            val customTabsIntent = CustomTabsIntent.Builder().build()
            customTabsIntent.intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            customTabsIntent.launchUrl(context, authUri)
        }
    }

    suspend fun handleAuthCallback(callbackUri: Uri): Result<SpotifyProfile?> {
        val errorParam = callbackUri.getQueryParameter("error")
        if (!errorParam.isNullOrBlank()) {
            clearPkceState()
            val msg = "Spotify authorization cancelled or denied: $errorParam"
            _authError.value = msg
            return Result.failure(IllegalStateException(msg))
        }

        val code = callbackUri.getQueryParameter("code")
        val returnedState = callbackUri.getQueryParameter("state")
        val expectedState = secureStorage.getString(SecureStorage.KEY_SPOTIFY_OAUTH_STATE)
        val verifier = secureStorage.getString(SecureStorage.KEY_SPOTIFY_PKCE_VERIFIER)
        val clientId = credentials.getSpotifyClientId()

        if (code.isNullOrBlank() || verifier.isNullOrBlank() || clientId.isBlank()) {
            clearPkceState()
            val msg = "Missing OAuth parameters from Spotify callback."
            _authError.value = msg
            return Result.failure(IllegalStateException(msg))
        }
        if (expectedState.isNullOrBlank() || returnedState != expectedState) {
            clearPkceState()
            val msg = "OAuth state mismatch. Please try connecting Spotify again."
            _authError.value = msg
            return Result.failure(IllegalStateException(msg))
        }

        return runCatching {
            val response = authApi.exchangeCode(
                code = code,
                redirectUri = credentials.getSpotifyRedirectUri(),
                clientId = clientId,
                codeVerifier = verifier
            )
            clearPkceState()

            if (!response.isSuccessful || response.body()?.accessToken.isNullOrBlank()) {
                throw IllegalStateException("Token exchange failed (HTTP ${response.code()}).")
            }
            val tokenBody = response.body()!!
            val expiryMs = System.currentTimeMillis() + (tokenBody.expiresIn * 1000L) - 60_000L
            secureStorage.putString(SecureStorage.KEY_SPOTIFY_ACCESS_TOKEN, tokenBody.accessToken)
            tokenBody.refreshToken?.let {
                secureStorage.putString(SecureStorage.KEY_SPOTIFY_REFRESH_TOKEN, it)
            }
            secureStorage.putString(SecureStorage.KEY_SPOTIFY_TOKEN_EXPIRY, expiryMs.toString())
            _isConnected.value = true
            _authError.value = null
            fetchAndCacheProfile()
        }.onFailure { err ->
            _authError.value = err.message ?: "Spotify connection failed."
        }
    }

    suspend fun getValidAccessToken(): String? {
        val accessToken = secureStorage.getString(SecureStorage.KEY_SPOTIFY_ACCESS_TOKEN) ?: return null
        val expiryMs = secureStorage.getString(SecureStorage.KEY_SPOTIFY_TOKEN_EXPIRY)?.toLongOrNull() ?: 0L
        if (System.currentTimeMillis() < expiryMs) {
            return accessToken
        }

        val refreshToken = secureStorage.getString(SecureStorage.KEY_SPOTIFY_REFRESH_TOKEN) ?: return null
        val clientId = credentials.getSpotifyClientId().takeIf { it.isNotBlank() } ?: return null

        val refreshed = runCatching {
            authApi.refreshToken(refreshToken = refreshToken, clientId = clientId)
        }.getOrNull()

        return if (refreshed != null && refreshed.isSuccessful && !refreshed.body()?.accessToken.isNullOrBlank()) {
            val body = refreshed.body()!!
            val newExpiry = System.currentTimeMillis() + (body.expiresIn * 1000L) - 60_000L
            secureStorage.putString(SecureStorage.KEY_SPOTIFY_ACCESS_TOKEN, body.accessToken)
            body.refreshToken?.let {
                secureStorage.putString(SecureStorage.KEY_SPOTIFY_REFRESH_TOKEN, it)
            }
            secureStorage.putString(SecureStorage.KEY_SPOTIFY_TOKEN_EXPIRY, newExpiry.toString())
            _isConnected.value = true
            body.accessToken
        } else {
            disconnect()
            null
        }
    }

    suspend fun fetchAndCacheProfile(): SpotifyProfile? {
        val token = getValidAccessToken() ?: return null
        val response = runCatching { webApi.getCurrentProfile("Bearer $token") }.getOrNull() ?: return null
        if (!response.isSuccessful) {
            if (response.code() == 401) disconnect()
            return null
        }
        val dto = response.body() ?: return null
        val profile = SpotifyProfile(
            id = dto.id.orEmpty(),
            displayName = dto.displayName ?: dto.id.orEmpty().ifBlank { "Spotify User" },
            email = dto.email,
            imageUrl = dto.images.firstOrNull()?.url,
            product = dto.product
        )
        _profile.value = profile
        return profile
    }

    fun disconnect() {
        secureStorage.remove(SecureStorage.KEY_SPOTIFY_ACCESS_TOKEN)
        secureStorage.remove(SecureStorage.KEY_SPOTIFY_REFRESH_TOKEN)
        secureStorage.remove(SecureStorage.KEY_SPOTIFY_TOKEN_EXPIRY)
        clearPkceState()
        _isConnected.value = false
        _profile.value = null
        _authError.value = null
    }

    private fun clearPkceState() {
        secureStorage.remove(SecureStorage.KEY_SPOTIFY_PKCE_VERIFIER)
        secureStorage.remove(SecureStorage.KEY_SPOTIFY_OAUTH_STATE)
    }

    private fun generateCodeVerifier(): String {
        val bytes = ByteArray(64)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun generateCodeChallenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    private fun generateRandomState(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    companion object {
        private const val OAUTH_SCOPES =
            "user-read-private user-read-email playlist-read-private playlist-read-collaborative"
    }
}
