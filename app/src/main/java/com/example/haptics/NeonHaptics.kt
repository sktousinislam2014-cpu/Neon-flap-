package com.example.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class NeonHaptics(context: Context) {

  private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
    manager?.defaultVibrator
  } else {
    @Suppress("DEPRECATION")
    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
  }

  @Volatile
  var enabled: Boolean = true

  fun flap() = pulse(durationMs = 14L, amplitude = 70)

  fun score() = pulse(durationMs = 20L, amplitude = 110)

  fun pickup() = pulse(durationMs = 28L, amplitude = 150)

  fun shieldBreak() = pulse(durationMs = 55L, amplitude = 210)

  fun crash() = pulse(durationMs = 95L, amplitude = 255)

  private fun pulse(durationMs: Long, amplitude: Int) {
    if (!enabled) return
    val v = vibrator ?: return
    if (!v.hasVibrator()) return
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        v.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
      } else {
        @Suppress("DEPRECATION")
        v.vibrate(durationMs)
      }
    }
  }
}
