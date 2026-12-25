package com.example.sensors

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.core.content.ContextCompat
import com.example.data.EffectiveRingerMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitors the device's hardware ringer mode via AudioManager.getRingerMode() and
 * AudioManager.RINGER_MODE_CHANGED_ACTION broadcasts so feedback adapts live.
 */
class RingerModeObserver(private val context: Context) {

    private val audioManager: AudioManager? =
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val _ringerModeFlow = MutableStateFlow(readCurrentMode())
    val ringerModeFlow: StateFlow<EffectiveRingerMode> = _ringerModeFlow.asStateFlow()

    private var isRegistered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.RINGER_MODE_CHANGED_ACTION) {
                val extra = intent.getIntExtra(
                    AudioManager.EXTRA_RINGER_MODE,
                    audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL,
                )
                _ringerModeFlow.value = mapAndroidRingerMode(extra)
            }
        }
    }

    fun readCurrentMode(): EffectiveRingerMode {
        val raw = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL
        return mapAndroidRingerMode(raw)
    }

    fun start() {
        _ringerModeFlow.value = readCurrentMode()
        if (isRegistered) return
        val filter = IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION)
        runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            isRegistered = true
        }
    }

    fun stop() {
        if (!isRegistered) return
        runCatching { context.unregisterReceiver(receiver) }
        isRegistered = false
    }

    private fun mapAndroidRingerMode(mode: Int): EffectiveRingerMode = when (mode) {
        AudioManager.RINGER_MODE_SILENT -> EffectiveRingerMode.SILENT
        AudioManager.RINGER_MODE_VIBRATE -> EffectiveRingerMode.VIBRATE
        else -> EffectiveRingerMode.NORMAL
    }
}
