package com.dhunplay.app.playback

import android.content.Context
import android.content.pm.PackageManager
import com.dhunplay.app.core.common.ExternalAppLauncher
import com.dhunplay.app.domain.model.MediaItem
import com.dhunplay.app.domain.model.ProviderType
import com.dhunplay.app.providers.spotify.SpotifyAuthManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class SpotifyPlaybackCapabilities(
    val isAppInstalled: Boolean,
    val isAuthenticated: Boolean,
    val isPremiumEligible: Boolean,
    val isAppRemoteSdkBundled: Boolean = false,
    val statusSummary: String
)

/**
 * Provider-aware Spotify playback controller.
 * - Detects installed Spotify app, OAuth login state, and Premium/product eligibility.
 * - Never extracts protected Spotify audio and never pretends tracks play through Media3.
 * - Uses official spotify: URIs to play through Spotify. Direct in-session IPC controls
 *   activate once the developer places spotify-app-remote-release-*.aar into app/libs/.
 */
@Singleton
class SpotifyPlaybackController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authManager: SpotifyAuthManager
) {
    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    fun isSpotifyInstalled(): Boolean = runCatching {
        context.packageManager.getPackageInfo(ProviderType.SPOTIFY.officialPackage!!, PackageManager.PackageInfoFlags.of(0))
        true
    }.getOrElse {
        @Suppress("DEPRECATION")
        runCatching {
            context.packageManager.getPackageInfo(ProviderType.SPOTIFY.officialPackage!!, 0)
            true
        }.getOrDefault(false)
    }

    fun checkCapabilities(): SpotifyPlaybackCapabilities {
        val installed = isSpotifyInstalled()
        val authed = authManager.hasValidSession()
        val product = authManager.profile.value?.product?.lowercase()
        val premium = product == "premium"

        val summary = when {
            !installed -> "Spotify app is not installed on this device. Install Spotify or open in browser."
            !authed -> "Spotify app detected. Sign in with Spotify to check Premium playback eligibility, or open directly in Spotify."
            premium -> "Spotify Premium account linked. Tap Play through Spotify to launch playback."
            else -> "Spotify Free account linked. Full on-demand track playback requires Spotify Premium."
        }
        return SpotifyPlaybackCapabilities(
            isAppInstalled = installed,
            isAuthenticated = authed,
            isPremiumEligible = premium,
            isAppRemoteSdkBundled = false,
            statusSummary = summary
        )
    }

    fun playOrOpen(item: MediaItem, spotifyUri: String? = null): Boolean {
        _lastError.value = null
        val target = spotifyUri ?: item.sourceUrl
        val installed = isSpotifyInstalled()
        val opened = ExternalAppLauncher.openUrl(
            context = context,
            url = if (installed) target else item.sourceUrl,
            preferredPackage = if (installed) ProviderType.SPOTIFY.officialPackage else null
        )
        if (!opened) {
            _lastError.value = "Could not open Spotify. Install the Spotify app or open the web link."
        }
        return opened
    }
}
