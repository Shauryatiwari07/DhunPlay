package com.dhunplay.app.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import com.dhunplay.app.domain.model.AudioEffectsStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages real Android AudioFX (Equalizer, BassBoost, Virtualizer) attached to
 * ExoPlayer's active audioSessionId. Gracefully degrades on devices or emulators
 * that do not expose hardware/software audio effect engines.
 */
@Singleton
class AudioEffectsManager @Inject constructor() {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var activeSessionId: Int = 0

    private val _status = MutableStateFlow(AudioEffectsStatus())
    val status: StateFlow<AudioEffectsStatus> = _status.asStateFlow()

    @Synchronized
    fun attachToSession(
        audioSessionId: Int,
        presetIndex: Int,
        bassStrength: Int,
        virtualizerStrength: Int
    ) {
        if (audioSessionId <= 0) return
        if (audioSessionId == activeSessionId && equalizer != null) {
            applyPreset(presetIndex)
            applyBassBoost(bassStrength)
            applyVirtualizer(virtualizerStrength)
            return
        }

        release()
        activeSessionId = audioSessionId

        val eq = runCatching {
            Equalizer(0, audioSessionId).apply { enabled = true }
        }.getOrNull()
        equalizer = eq

        val presets = buildList {
            if (eq != null) {
                val count = runCatching { eq.numberOfPresets.toInt() }.getOrDefault(0)
                for (i in 0 until count) {
                    add(runCatching { eq.getPresetName(i.toShort()) }.getOrDefault("Preset ${i + 1}"))
                }
            }
        }

        val bb = runCatching {
            BassBoost(0, audioSessionId).apply {
                enabled = bassStrength > 0
                if (strengthSupported) setStrength(bassStrength.coerceIn(0, 1000).toShort())
            }
        }.getOrNull()
        bassBoost = bb

        val virt = runCatching {
            Virtualizer(0, audioSessionId).apply {
                enabled = virtualizerStrength > 0
                if (strengthSupported) setStrength(virtualizerStrength.coerceIn(0, 1000).toShort())
            }
        }.getOrNull()
        virtualizer = virt

        if (eq != null && presetIndex in presets.indices) {
            runCatching { eq.usePreset(presetIndex.toShort()) }
        }

        _status.value = AudioEffectsStatus(
            isAttachedToSession = true,
            isEqualizerSupported = eq != null && presets.isNotEmpty(),
            presetNames = presets,
            currentPresetIndex = if (presetIndex in presets.indices) presetIndex else -1,
            isBassBoostSupported = bb?.strengthSupported == true,
            bassBoostStrength = bassStrength.coerceIn(0, 1000),
            isVirtualizerSupported = virt?.strengthSupported == true,
            virtualizerStrength = virtualizerStrength.coerceIn(0, 1000)
        )
    }

    @Synchronized
    fun applyPreset(presetIndex: Int) {
        val eq = equalizer
        val presets = _status.value.presetNames
        if (eq != null && presetIndex in presets.indices) {
            runCatching {
                eq.enabled = true
                eq.usePreset(presetIndex.toShort())
            }
            _status.update { it.copy(currentPresetIndex = presetIndex) }
        } else if (presetIndex < 0 && eq != null) {
            // Reset bands to flat (0 mB)
            runCatching {
                for (band in 0 until eq.numberOfBands) {
                    eq.setBandLevel(band.toShort(), 0)
                }
            }
            _status.update { it.copy(currentPresetIndex = -1) }
        }
    }

    @Synchronized
    fun applyBassBoost(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        bassBoost?.let { bb ->
            runCatching {
                if (bb.strengthSupported) {
                    bb.setStrength(clamped.toShort())
                    bb.enabled = clamped > 0
                }
            }
        }
        _status.update { it.copy(bassBoostStrength = clamped) }
    }

    @Synchronized
    fun applyVirtualizer(strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        virtualizer?.let { v ->
            runCatching {
                if (v.strengthSupported) {
                    v.setStrength(clamped.toShort())
                    v.enabled = clamped > 0
                }
            }
        }
        _status.update { it.copy(virtualizerStrength = clamped) }
    }

    @Synchronized
    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        activeSessionId = 0
        _status.update { it.copy(isAttachedToSession = false) }
    }
}
