package com.dhunplay.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dhunplay.app.domain.model.AccentPalette
import com.dhunplay.app.domain.model.HomeSectionVisibility
import com.dhunplay.app.domain.model.ThemeMode
import com.dhunplay.app.domain.model.UiDensity
import com.dhunplay.app.domain.model.UserPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dhunplay_user_preferences"
)

@Singleton
class PreferencesManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val DYNAMIC_ARTWORK_COLORS = booleanPreferencesKey("dynamic_artwork_colors")
        val UI_DENSITY = stringPreferencesKey("ui_density")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val RESUME_PLAYBACK = booleanPreferencesKey("resume_playback")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence_enabled")
        val PAUSE_HEADPHONE_DISCONNECT = booleanPreferencesKey("pause_headphone_disconnect")
        val DEFAULT_SPEED = floatPreferencesKey("default_playback_speed")
        val CLEAR_QUEUE_ON_EXIT = booleanPreferencesKey("clear_queue_on_exit")
        val EQ_PRESET_INDEX = intPreferencesKey("eq_preset_index")
        val BASS_BOOST_STRENGTH = intPreferencesKey("bass_boost_strength")
        val VIRTUALIZER_STRENGTH = intPreferencesKey("virtualizer_strength")
        val LAST_MEDIA_ID = stringPreferencesKey("last_played_media_id")
        val LAST_POSITION_MS = longPreferencesKey("last_played_position_ms")

        val HOME_CONTINUE = booleanPreferencesKey("home_show_continue")
        val HOME_RECENTLY_PLAYED = booleanPreferencesKey("home_show_recently_played")
        val HOME_DISCOVERY = booleanPreferencesKey("home_show_discovery")
        val HOME_DEVICE = booleanPreferencesKey("home_show_device")
        val HOME_LINKS = booleanPreferencesKey("home_show_links")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs ->
            val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.AMOLED.name
            val themeMode = ThemeMode.entries.firstOrNull { it.name == themeName } ?: ThemeMode.AMOLED
            UserPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                themeMode = themeMode,
                accentPalette = AccentPalette.fromName(prefs[Keys.ACCENT_PALETTE]),
                dynamicArtworkColors = prefs[Keys.DYNAMIC_ARTWORK_COLORS] ?: true,
                uiDensity = UiDensity.fromName(prefs[Keys.UI_DENSITY]),
                autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
                resumePlayback = prefs[Keys.RESUME_PLAYBACK] ?: true,
                skipSilenceEnabled = prefs[Keys.SKIP_SILENCE] ?: false,
                pauseOnHeadphoneDisconnect = prefs[Keys.PAUSE_HEADPHONE_DISCONNECT] ?: true,
                defaultPlaybackSpeed = (prefs[Keys.DEFAULT_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
                clearQueueOnExit = prefs[Keys.CLEAR_QUEUE_ON_EXIT] ?: false,
                eqPresetIndex = prefs[Keys.EQ_PRESET_INDEX] ?: -1,
                bassBoostStrength = (prefs[Keys.BASS_BOOST_STRENGTH] ?: 0).coerceIn(0, 1000),
                virtualizerStrength = (prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0).coerceIn(0, 1000),
                lastPlayedMediaId = prefs[Keys.LAST_MEDIA_ID],
                lastPlayedPositionMs = (prefs[Keys.LAST_POSITION_MS] ?: 0L).coerceAtLeast(0L),
                homeSections = HomeSectionVisibility(
                    showContinueListening = prefs[Keys.HOME_CONTINUE] ?: true,
                    showRecentlyPlayed = prefs[Keys.HOME_RECENTLY_PLAYED] ?: true,
                    showDiscovery = prefs[Keys.HOME_DISCOVERY] ?: true,
                    showDeviceMusic = prefs[Keys.HOME_DEVICE] ?: true,
                    showRecentLinks = prefs[Keys.HOME_LINKS] ?: true
                )
            )
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.userPreferencesDataStore.edit { it[Keys.ACCENT_PALETTE] = palette.name }
    }

    suspend fun setDynamicArtworkColors(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.DYNAMIC_ARTWORK_COLORS] = enabled }
    }

    suspend fun setUiDensity(density: UiDensity) {
        context.userPreferencesDataStore.edit { it[Keys.UI_DENSITY] = density.name }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setResumePlayback(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.RESUME_PLAYBACK] = enabled }
    }

    suspend fun setSkipSilenceEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    }

    suspend fun setPauseOnHeadphoneDisconnect(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.PAUSE_HEADPHONE_DISCONNECT] = enabled }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        context.userPreferencesDataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setClearQueueOnExit(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.CLEAR_QUEUE_ON_EXIT] = enabled }
    }

    suspend fun setEqPresetIndex(index: Int) {
        context.userPreferencesDataStore.edit { it[Keys.EQ_PRESET_INDEX] = index }
    }

    suspend fun setBassBoostStrength(strength: Int) {
        context.userPreferencesDataStore.edit { it[Keys.BASS_BOOST_STRENGTH] = strength.coerceIn(0, 1000) }
    }

    suspend fun setVirtualizerStrength(strength: Int) {
        context.userPreferencesDataStore.edit { it[Keys.VIRTUALIZER_STRENGTH] = strength.coerceIn(0, 1000) }
    }

    suspend fun saveLastPlayback(mediaId: String?, positionMs: Long) {
        context.userPreferencesDataStore.edit { prefs ->
            if (mediaId.isNullOrBlank()) {
                prefs.remove(Keys.LAST_MEDIA_ID)
                prefs[Keys.LAST_POSITION_MS] = 0L
            } else {
                prefs[Keys.LAST_MEDIA_ID] = mediaId
                prefs[Keys.LAST_POSITION_MS] = positionMs.coerceAtLeast(0L)
            }
        }
    }

    suspend fun updateHomeSections(transform: (HomeSectionVisibility) -> HomeSectionVisibility) {
        context.userPreferencesDataStore.edit { prefs ->
            val current = HomeSectionVisibility(
                showContinueListening = prefs[Keys.HOME_CONTINUE] ?: true,
                showRecentlyPlayed = prefs[Keys.HOME_RECENTLY_PLAYED] ?: true,
                showDiscovery = prefs[Keys.HOME_DISCOVERY] ?: true,
                showDeviceMusic = prefs[Keys.HOME_DEVICE] ?: true,
                showRecentLinks = prefs[Keys.HOME_LINKS] ?: true
            )
            val updated = transform(current)
            prefs[Keys.HOME_CONTINUE] = updated.showContinueListening
            prefs[Keys.HOME_RECENTLY_PLAYED] = updated.showRecentlyPlayed
            prefs[Keys.HOME_DISCOVERY] = updated.showDiscovery
            prefs[Keys.HOME_DEVICE] = updated.showDeviceMusic
            prefs[Keys.HOME_LINKS] = updated.showRecentLinks
        }
    }

    suspend fun clearAllPreferences() {
        context.userPreferencesDataStore.edit { it.clear() }
    }
}
