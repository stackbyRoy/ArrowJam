package com.arrowjam.audio

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class HapticsHelper(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun tap(enabled: Boolean) {
        performVibration(enabled, VibrationEffect.EFFECT_CLICK) {
            @Suppress("DEPRECATION")
            it.vibrate(20)
        }
    }

    fun blocked(enabled: Boolean) {
        performVibration(enabled, VibrationEffect.EFFECT_TICK) {
            @Suppress("DEPRECATION")
            it.vibrate(35)
        }
    }

    fun success(enabled: Boolean) {
        performVibration(enabled, VibrationEffect.EFFECT_HEAVY_CLICK) {
            @Suppress("DEPRECATION")
            it.vibrate(longArrayOf(0, 40, 60, 80), -1)
        }
    }

    private inline fun performVibration(
        enabled: Boolean,
        predefinedEffectId: Int,
        legacyVibrate: (Vibrator) -> Unit
    ) {
        if (!enabled || vibrator == null || !vibrator.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vibrator.vibrate(VibrationEffect.createPredefined(predefinedEffectId))
        } else {
            legacyVibrate(vibrator)
        }
    }
}
