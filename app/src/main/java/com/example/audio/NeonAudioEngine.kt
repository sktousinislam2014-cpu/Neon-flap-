package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class NeonAudioEngine {

  private val sampleRate = 22050
  private val executor = Executors.newSingleThreadExecutor()

  @Volatile
  var enabled: Boolean = true

  @Volatile
  private var released: Boolean = false

  private val flapSamples: ShortArray = synthesizeSweep(
    startHz = 280.0,
    endHz = 690.0,
    durationSec = 0.095,
    volume = 0.30,
    waveform = Waveform.TRIANGLE,
  )

  private val shardSamples: ShortArray = synthesizeArpeggio(
    freqs = listOf(880.0, 1174.66, 1567.98),
    noteSec = 0.045,
    volume = 0.32,
  )

  private val shieldPickupSamples: ShortArray = synthesizeArpeggio(
    freqs = listOf(440.0, 554.37, 659.25, 880.0),
    noteSec = 0.055,
    volume = 0.30,
  )

  private val shieldBreakSamples: ShortArray = synthesizeNoiseBurst(
    durationSec = 0.22,
    startHz = 520.0,
    endHz = 120.0,
    volume = 0.42,
  )

  private val slowMoSamples: ShortArray = synthesizeSweep(
    startHz = 560.0,
    endHz = 160.0,
    durationSec = 0.28,
    volume = 0.30,
    waveform = Waveform.SINE,
  )

  private val nearMissSamples: ShortArray = synthesizeSweep(
    startHz = 960.0,
    endHz = 1480.0,
    durationSec = 0.08,
    volume = 0.22,
    waveform = Waveform.SINE,
  )

  private val crashSamples: ShortArray = synthesizeNoiseBurst(
    durationSec = 0.34,
    startHz = 220.0,
    endHz = 48.0,
    volume = 0.48,
  )

  private val unlockSamples: ShortArray = synthesizeArpeggio(
    freqs = listOf(523.25, 659.25, 783.99, 1046.5),
    noteSec = 0.065,
    volume = 0.34,
  )

  fun playFlap() = playSamples(flapSamples)

  fun playScore(streak: Int) {
    if (!enabled || released) return
    val semitoneBoost = (streak.coerceAtMost(12) * 0.5).coerceAtMost(6.0)
    val multiplier = Math.pow(2.0, semitoneBoost / 12.0)
    val samples = synthesizeArpeggio(
      freqs = listOf(587.33 * multiplier, 880.0 * multiplier),
      noteSec = 0.05,
      volume = 0.28,
    )
    playSamples(samples)
  }

  fun playNearMiss() = playSamples(nearMissSamples)

  fun playShard() = playSamples(shardSamples)

  fun playShieldPickup() = playSamples(shieldPickupSamples)

  fun playShieldBreak() = playSamples(shieldBreakSamples)

  fun playSlowMo() = playSamples(slowMoSamples)

  fun playCrash() = playSamples(crashSamples)

  fun playUnlock() = playSamples(unlockSamples)

  private fun playSamples(samples: ShortArray) {
    if (!enabled || released) return
    executor.execute {
      if (released || !enabled) return@execute
      runCatching {
        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(samples.size * 2)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

        track.write(samples, 0, samples.size)
        track.play()
        val sleepMs = (samples.size * 1000L / sampleRate) + 40L
        Thread.sleep(sleepMs)
        track.stop()
        track.release()
      }
    }
  }

  fun release() {
    released = true
    executor.shutdownNow()
  }

  private enum class Waveform {
    SINE,
    TRIANGLE,
  }

  private fun synthesizeSweep(
    startHz: Double,
    endHz: Double,
    durationSec: Double,
    volume: Double,
    waveform: Waveform,
  ): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = startHz + (endHz - startHz) * t
      phase += 2.0 * PI * freq / sampleRate
      val raw = when (waveform) {
        Waveform.SINE -> sin(phase)
        Waveform.TRIANGLE -> (2.0 / PI) * kotlin.math.asin(sin(phase))
      }
      val env = (1.0 - t) * exp(-2.2 * t)
      out[i] = (raw * env * volume * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthesizeArpeggio(
    freqs: List<Double>,
    noteSec: Double,
    volume: Double,
  ): ShortArray {
    val noteCount = (sampleRate * noteSec).toInt().coerceAtLeast(1)
    val total = noteCount * freqs.size
    val out = ShortArray(total)
    freqs.forEachIndexed { idx, freq ->
      var phase = 0.0
      for (j in 0 until noteCount) {
        val t = j.toDouble() / noteCount
        phase += 2.0 * PI * freq / sampleRate
        val attack = (t / 0.08).coerceAtMost(1.0)
        val decay = exp(-3.5 * t)
        val sample = (sin(phase) * 0.75 + sin(phase * 2.0) * 0.25) * attack * decay * volume
        out[idx * noteCount + j] =
          (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
    return out
  }

  private fun synthesizeNoiseBurst(
    durationSec: Double,
    startHz: Double,
    endHz: Double,
    volume: Double,
  ): ShortArray {
    val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
    val out = ShortArray(count)
    var phase = 0.0
    var seed = 1337
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = startHz + (endHz - startHz) * t
      phase += 2.0 * PI * freq / sampleRate
      seed = (seed * 1103515245 + 12345) and 0x7fffffff
      val noise = (seed.toDouble() / 0x3fffffff.toDouble()) - 1.0
      val tone = sin(phase)
      val env = exp(-4.2 * t)
      val sample = (tone * 0.65 + noise * 0.35) * env * volume
      out[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }
}
