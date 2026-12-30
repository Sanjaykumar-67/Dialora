package com.example.telecom

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Handles optional DTMF keypad tones and short haptic clicks safely offline.
 */
class DialerFeedback(context: Context) {

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    private var toneGenerator: ToneGenerator? = null

    private fun ensureToneGenerator(): ToneGenerator? {
        if (toneGenerator != null) return toneGenerator
        return try {
            ToneGenerator(AudioManager.STREAM_DTMF, 65).also { toneGenerator = it }
        } catch (_: Throwable) {
            null
        }
    }

    fun playKeyFeedback(key: String, playTone: Boolean, playHaptics: Boolean) {
        if (playHaptics) {
            triggerHaptic(heavy = false)
        }
        if (playTone) {
            val tone = toneForKey(key) ?: return
            try {
                ensureToneGenerator()?.startTone(tone, 85)
            } catch (_: Throwable) {
                // Ignore audio server errors silently so dialing never crashes.
            }
        }
    }

    fun playLongPressFeedback(playHaptics: Boolean) {
        if (playHaptics) {
            triggerHaptic(heavy = true)
        }
    }

    private fun triggerHaptic(heavy: Boolean) {
        val vib = vibrator ?: return
        try {
            if (!vib.hasVibrator()) return
            val effect = if (heavy) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            } else {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            }
            vib.vibrate(effect)
        } catch (_: Throwable) {
            // Device may disallow haptics in battery saver or emulator.
        }
    }

    private fun toneForKey(key: String): Int? = when (key) {
        "0" -> ToneGenerator.TONE_DTMF_0
        "1" -> ToneGenerator.TONE_DTMF_1
        "2" -> ToneGenerator.TONE_DTMF_2
        "3" -> ToneGenerator.TONE_DTMF_3
        "4" -> ToneGenerator.TONE_DTMF_4
        "5" -> ToneGenerator.TONE_DTMF_5
        "6" -> ToneGenerator.TONE_DTMF_6
        "7" -> ToneGenerator.TONE_DTMF_7
        "8" -> ToneGenerator.TONE_DTMF_8
        "9" -> ToneGenerator.TONE_DTMF_9
        "*" -> ToneGenerator.TONE_DTMF_S
        "#" -> ToneGenerator.TONE_DTMF_P
        else -> null
    }

    fun release() {
        try {
            toneGenerator?.release()
        } catch (_: Throwable) {
            // Safe cleanup
        } finally {
            toneGenerator = null
        }
    }
}
