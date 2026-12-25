package com.example.sensors

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.data.EffectiveRingerMode
import com.example.data.HapticIntensity
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Ringer-mode-aware haptics & click audio engine:
 * - NORMAL (Ring): haptics ON + click/detent sound ON (if user enabled sound)
 * - VIBRATE: haptics ON, click/detent sound strictly OFF
 * - SILENT: both haptics and sound completely OFF
 */
class HapticEngine(context: Context) {

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vm?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val soundExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "compassx-click-audio").apply { isDaemon = true }
    }

    private val sampleRate = 24000
    private val tickPcm: ShortArray by lazy { synthesizeClick(durationMs = 7, freqStart = 1950.0, freqEnd = 1350.0, gain = 0.24) }
    private val snapPcm: ShortArray by lazy { synthesizeClick(durationMs = 13, freqStart = 1520.0, freqEnd = 920.0, gain = 0.34) }
    private val lockPcm: ShortArray by lazy { synthesizeClick(durationMs = 24, freqStart = 1046.5, freqEnd = 1046.5, gain = 0.28) }

    private var tickTrack: AudioTrack? = null
    private var snapTrack: AudioTrack? = null
    private var lockTrack: AudioTrack? = null
    @Volatile private var released = false

    fun playTick(
        intensity: HapticIntensity,
        effectiveMode: EffectiveRingerMode,
        soundEnabled: Boolean,
    ) {
        dispatchFeedback(
            durationMs = intensity.durationMs,
            amplitude = intensity.amplitude,
            effectiveMode = effectiveMode,
            soundEnabled = soundEnabled,
            soundKind = SoundKind.TICK,
        )
    }

    fun playCardinalSnap(
        intensity: HapticIntensity,
        effectiveMode: EffectiveRingerMode,
        soundEnabled: Boolean,
    ) {
        dispatchFeedback(
            durationMs = (intensity.durationMs + 8L).coerceAtMost(35L),
            amplitude = (intensity.amplitude + 25).coerceAtMost(255),
            effectiveMode = effectiveMode,
            soundEnabled = soundEnabled,
            soundKind = SoundKind.SNAP,
        )
    }

    fun playLevelLock(
        intensity: HapticIntensity,
        effectiveMode: EffectiveRingerMode,
        soundEnabled: Boolean,
    ) {
        dispatchFeedback(
            durationMs = (intensity.durationMs + 12L).coerceAtMost(40L),
            amplitude = (intensity.amplitude + 20).coerceAtMost(255),
            effectiveMode = effectiveMode,
            soundEnabled = soundEnabled,
            soundKind = SoundKind.LOCK,
        )
    }

    fun playBearingLock(
        intensity: HapticIntensity,
        effectiveMode: EffectiveRingerMode,
        soundEnabled: Boolean,
    ) {
        dispatchFeedback(
            durationMs = (intensity.durationMs + 10L).coerceAtMost(36L),
            amplitude = (intensity.amplitude + 30).coerceAtMost(255),
            effectiveMode = effectiveMode,
            soundEnabled = soundEnabled,
            soundKind = SoundKind.SNAP,
        )
    }

    private fun dispatchFeedback(
        durationMs: Long,
        amplitude: Int,
        effectiveMode: EffectiveRingerMode,
        soundEnabled: Boolean,
        soundKind: SoundKind,
    ) {
        // Silent mode: strictly suppress both vibration and audio
        if (effectiveMode == EffectiveRingerMode.SILENT) return

        // Normal & Vibrate modes: vibration active
        pulse(durationMs = durationMs, amplitude = amplitude)

        // Normal (Ring) mode only + user preference ON: play crisp detent audio
        if (effectiveMode == EffectiveRingerMode.NORMAL && soundEnabled && !released) {
            runCatching { soundExecutor.execute { playSoundInternal(soundKind) } }
        }
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        }
    }

    private fun playSoundInternal(kind: SoundKind) {
        if (released) return
        runCatching {
            val track = when (kind) {
                SoundKind.TICK -> tickTrack ?: buildStaticTrack(tickPcm).also { tickTrack = it }
                SoundKind.SNAP -> snapTrack ?: buildStaticTrack(snapPcm).also { snapTrack = it }
                SoundKind.LOCK -> lockTrack ?: buildStaticTrack(lockPcm).also { lockTrack = it }
            } ?: return
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
            track.reloadStaticData()
            track.play()
        }
    }

    private fun buildStaticTrack(pcm: ShortArray): AudioTrack? {
        val byteSize = pcm.size * 2
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        val track = AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setBufferSizeInBytes(byteSize)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        if (track.state != AudioTrack.STATE_INITIALIZED) {
            track.release()
            return null
        }
        track.write(pcm, 0, pcm.size)
        return track
    }

    private fun synthesizeClick(
        durationMs: Int,
        freqStart: Double,
        freqEnd: Double,
        gain: Double,
    ): ShortArray {
        val numSamples = (sampleRate * durationMs) / 1000
        val samples = ShortArray(numSamples)
        var phase = 0.0
        for (i in 0 until numSamples) {
            val t = i.toDouble() / numSamples
            val freq = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * PI * freq / sampleRate
            val attack = (i / 14.0).coerceAtMost(1.0)
            val decay = exp(-5.2 * t)
            val env = attack * decay
            val value = sin(phase) * env * gain
            samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return samples
    }

    fun release() {
        released = true
        soundExecutor.execute {
            runCatching { tickTrack?.release() }
            runCatching { snapTrack?.release() }
            runCatching { lockTrack?.release() }
            tickTrack = null
            snapTrack = null
            lockTrack = null
        }
        soundExecutor.shutdown()
    }

    private enum class SoundKind { TICK, SNAP, LOCK }
}
