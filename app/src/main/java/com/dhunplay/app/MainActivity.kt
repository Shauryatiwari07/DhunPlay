package com.dhunplay.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.dhunplay.app.core.common.extractFirstUrl
import com.dhunplay.app.core.designsystem.DhunPlayTheme
import com.dhunplay.app.navigation.AppShellViewModel
import com.dhunplay.app.navigation.DhunPlayApp
import com.dhunplay.app.providers.spotify.SpotifyAuthManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var spotifyAuthManager: SpotifyAuthManager

    private var incomingSharedUrl by mutableStateOf<String?>(null)
    private var openPlayerRequest by mutableStateOf(false)
    private var hasAudioPermission by mutableStateOf(false)

    private val audioPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasAudioPermission = checkAudioPermission()
        if (!hasAudioPermission) {
            Toast.makeText(
                this,
                "Audio permission denied. You can still pick individual files or paste streaming links.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        hasAudioPermission = checkAudioPermission()
        handleIncomingIntent(intent)

        setContent {
            val shellVm: AppShellViewModel = hiltViewModel()
            val prefs by shellVm.preferences.collectAsStateWithLifecycle()

            DhunPlayTheme(
                themeMode = prefs.themeMode,
                accentPalette = prefs.accentPalette,
                uiDensity = prefs.uiDensity
            ) {
                DhunPlayApp(
                    sharedUrl = incomingSharedUrl,
                    onConsumeSharedUrl = { incomingSharedUrl = null },
                    openPlayerRequest = openPlayerRequest,
                    onConsumeOpenPlayerRequest = { openPlayerRequest = false },
                    hasAudioPermission = hasAudioPermission,
                    onRequestAudioPermission = ::requestRequiredPermissions,
                    shellViewModel = shellVm
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        hasAudioPermission = checkAudioPermission()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        intent ?: return

        if (intent.getBooleanExtra(EXTRA_OPEN_PLAYER, false)) {
            openPlayerRequest = true
            intent.removeExtra(EXTRA_OPEN_PLAYER)
        }

        when (intent.action) {
            Intent.ACTION_SEND -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val url = text?.let(::extractFirstUrl)
                if (!url.isNullOrBlank()) {
                    incomingSharedUrl = url
                }
            }
            Intent.ACTION_VIEW -> {
                val data = intent.data ?: return
                if (data.scheme == "dhunplay" && data.host == "spotify-callback") {
                    lifecycleScope.launch {
                        spotifyAuthManager.handleAuthCallback(data)
                            .onSuccess { profile ->
                                val name = profile?.displayName ?: "Spotify"
                                Toast.makeText(this@MainActivity, "Connected to $name!", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { err ->
                                Toast.makeText(this@MainActivity, err.message ?: "Spotify login failed", Toast.LENGTH_LONG).show()
                            }
                    }
                } else {
                    incomingSharedUrl = data.toString()
                }
            }
        }
    }

    private fun checkAudioPermission(): Boolean {
        val perm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(this, perm) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestRequiredPermissions() {
        val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.READ_MEDIA_AUDIO)
                add(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
        }
        audioPermissionLauncher.launch(perms.toTypedArray())
    }

    companion object {
        const val EXTRA_OPEN_PLAYER = "extra_open_player"
    }
}
