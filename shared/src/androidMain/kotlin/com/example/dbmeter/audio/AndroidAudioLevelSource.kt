package com.example.dbmeter.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager

class AndroidAudioLevelSource(context: Context) : AudioLevelSource {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    override fun currentVolumeFraction(): Float {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return if (max > 0) current.toFloat() / max else 0f
    }

    override fun currentOutputType(): OutputType {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        for (d in devices) {
            when (d.type) {
                AudioDeviceInfo.TYPE_WIRED_HEADSET,
                AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
                AudioDeviceInfo.TYPE_USB_HEADSET -> return OutputType.WIRED
                AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
                AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> return OutputType.BLUETOOTH
                AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> return OutputType.SPEAKER
                else -> {}
            }
        }
        return OutputType.UNKNOWN
    }
}