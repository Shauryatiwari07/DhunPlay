package com.dhunplay.app.providers

import com.dhunplay.app.BuildConfig
import com.dhunplay.app.core.security.SecureStorage
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves optional provider API credentials from:
 * 1) Encrypted user-entered overrides in Android Keystore-backed SecureStorage
 * 2) BuildConfig fields injected at build time from local.properties / environment
 * Never hardcodes credentials in source code.
 */
@Singleton
class ProviderCredentials @Inject constructor(
    private val secureStorage: SecureStorage
) {
    fun getYouTubeApiKey(): String =
        secureStorage.getString(SecureStorage.KEY_YOUTUBE_API_KEY_OVERRIDE)
            ?.takeIf { it.isNotBlank() }
            ?: BuildConfig.YOUTUBE_API_KEY.trim()

    fun setYouTubeApiKeyOverride(key: String?) {
        secureStorage.putString(SecureStorage.KEY_YOUTUBE_API_KEY_OVERRIDE, key?.trim()?.ifBlank { null })
    }

    fun getSpotifyClientId(): String =
        secureStorage.getString(SecureStorage.KEY_SPOTIFY_CLIENT_ID_OVERRIDE)
            ?.takeIf { it.isNotBlank() }
            ?: BuildConfig.SPOTIFY_CLIENT_ID.trim()

    fun setSpotifyClientIdOverride(clientId: String?) {
        secureStorage.putString(SecureStorage.KEY_SPOTIFY_CLIENT_ID_OVERRIDE, clientId?.trim()?.ifBlank { null })
    }

    fun getSoundCloudClientId(): String =
        secureStorage.getString(SecureStorage.KEY_SOUNDCLOUD_CLIENT_ID_OVERRIDE)
            ?.takeIf { it.isNotBlank() }
            ?: BuildConfig.SOUNDCLOUD_CLIENT_ID.trim()

    fun setSoundCloudClientIdOverride(clientId: String?) {
        secureStorage.putString(SecureStorage.KEY_SOUNDCLOUD_CLIENT_ID_OVERRIDE, clientId?.trim()?.ifBlank { null })
    }

    fun getSpotifyRedirectUri(): String = BuildConfig.SPOTIFY_REDIRECT_URI
}
