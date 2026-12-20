package com.dhunplay.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dhunplay.app.domain.model.ThemeMode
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
        val DYNAMIC_ACCENTS = booleanPreferencesKey("dynamic_accents")
        val REDUCED_ANIMATIONS = booleanPreferencesKey("reduced_animations")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val DEFAULT_SPEED = floatPreferencesKey("default_playback_speed")
        val MEDIA_NOTIFICATIONS = booleanPreferencesKey("media_notifications_enabled")
        val CLEAR_QUEUE_ON_EXIT = booleanPreferencesKey("clear_queue_on_exit")
        val CLIPBOARD_HINT = booleanPreferencesKey("clipboard_hint_enabled")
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
                dynamicAccents = prefs[Keys.DYNAMIC_ACCENTS] ?: true,
                reducedAnimations = prefs[Keys.REDUCED_ANIMATIONS] ?: false,
                autoPlayNext = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
                defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
                mediaNotificationsEnabled = prefs[Keys.MEDIA_NOTIFICATIONS] ?: true,
                clearQueueOnExit = prefs[Keys.CLEAR_QUEUE_ON_EXIT] ?: false,
                clipboardHintEnabled = prefs[Keys.CLIPBOARD_HINT] ?: true
            )
        }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicAccents(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.DYNAMIC_ACCENTS] = enabled }
    }

    suspend fun setReducedAnimations(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.REDUCED_ANIMATIONS] = enabled }
    }

    suspend fun setAutoPlayNext(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }
    }

    suspend fun setDefaultPlaybackSpeed(speed: Float) {
        context.userPreferencesDataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setMediaNotificationsEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.MEDIA_NOTIFICATIONS] = enabled }
    }

    suspend fun setClearQueueOnExit(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.CLEAR_QUEUE_ON_EXIT] = enabled }
    }

    suspend fun setClipboardHintEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.CLIPBOARD_HINT] = enabled }
    }
}
