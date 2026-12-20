package com.dhunplay.app.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.dhunplay.app.MainActivity
import com.dhunplay.app.R
import com.dhunplay.app.data.local.PreferencesManager
import com.dhunplay.app.domain.model.UserPreferences
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Repaired AndroidX Media3 foreground playback service.
 * - Explicit DefaultMediaNotificationProvider using CHANNEL_ID & monochrome app icon
 * - Dynamic preference wiring: skipSilence, pauseAtEndOfMediaItems (autoPlayNext),
 *   handleAudioBecomingNoisy (headphone disconnect), clearQueueOnExit
 * - Real Android AudioFX (Equalizer, BassBoost, Virtualizer) attached to ExoPlayer session
 * - Automatic audio focus handling and wake lock for uninterrupted background audio
 */
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject
    lateinit var preferencesManager: PreferencesManager

    @Inject
    lateinit var audioEffectsManager: AudioEffectsManager

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSession: MediaSession? = null
    private var exoPlayer: ExoPlayer? = null
    private var latestPrefs: UserPreferences = UserPreferences()

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()

        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(CHANNEL_ID)
            .setChannelName(R.string.playback_channel_name)
            .build()
            .apply {
                setSmallIcon(R.drawable.ic_notification_note)
            }
        setMediaNotificationProvider(notificationProvider)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
            .apply {
                addListener(object : Player.Listener {
                    override fun onAudioSessionIdChanged(audioSessionId: Int) {
                        audioEffectsManager.attachToSession(
                            audioSessionId = audioSessionId,
                            presetIndex = latestPrefs.eqPresetIndex,
                            bassStrength = latestPrefs.bassBoostStrength,
                            virtualizerStrength = latestPrefs.virtualizerStrength
                        )
                    }
                })
            }

        exoPlayer = player

        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_PLAYER, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .build()

        // Dynamically apply user preferences to ExoPlayer and AudioFX
        serviceScope.launch {
            preferencesManager.preferencesFlow.collectLatest { prefs ->
                latestPrefs = prefs
                player.skipSilenceEnabled = prefs.skipSilenceEnabled
                player.pauseAtEndOfMediaItems = !prefs.autoPlayNext
                player.setHandleAudioBecomingNoisy(prefs.pauseOnHeadphoneDisconnect)
                if (player.audioSessionId > 0) {
                    audioEffectsManager.attachToSession(
                        audioSessionId = player.audioSessionId,
                        presetIndex = prefs.eqPresetIndex,
                        bassStrength = prefs.bassBoostStrength,
                        virtualizerStrength = prefs.virtualizerStrength
                    )
                }
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = exoPlayer
        if (latestPrefs.clearQueueOnExit && player != null) {
            player.stop()
            player.clearMediaItems()
            stopSelf()
            return
        }
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        audioEffectsManager.release()
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        exoPlayer = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.playback_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.playback_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        const val CHANNEL_ID = "dhunplay_playback_channel"
    }
}
