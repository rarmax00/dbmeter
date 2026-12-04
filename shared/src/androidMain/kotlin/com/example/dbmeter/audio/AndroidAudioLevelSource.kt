package com.example.dbmeter.audio

import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import androidx.core.content.ContextCompat

class AndroidAudioLevelSource(private val context: Context) : AudioLevelSource {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var started = false

    // Захист від подвійного start(): лічильник вимірювача не має "витікати"
    override fun start() {
        if (!started) {
            started = true
            SignalLevelMonitor.acquire()
        }
    }

    override fun stop() {
        if (started) {
            started = false
            SignalLevelMonitor.release()
        }
    }

    override fun currentSignal(): SignalReading = SignalLevelMonitor.read()
    override fun currentSignalLevelDb(): Float? = currentSignal().rmsDbFs
    override fun signalStatus(): String = SignalLevelMonitor.status
    override fun isAudioActive(): Boolean = audioManager.isMusicActive

    override fun currentVolumeFraction(): Float {
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        return if (max > 0) current.toFloat() / max else 0f
    }

    override fun currentVolumeAttenuationDb(): Float {
        val index = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val deviceType = activeHeadphoneDevice()?.type ?: AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
            val db = audioManager.getStreamVolumeDb(AudioManager.STREAM_MUSIC, index, deviceType)
            if (db.isFinite()) return db
        }
        return (currentVolumeFraction() - 1f) * 50f
    }

    override fun currentOutputType(): OutputType {
        val device = activeHeadphoneDevice() ?: return OutputType.SPEAKER
        return when (device.type) {
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> OutputType.WIRED_ANALOG
            AudioDeviceInfo.TYPE_USB_HEADSET -> OutputType.WIRED_USB
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> OutputType.BLUETOOTH
            else -> OutputType.UNKNOWN
        }
    }

    override fun currentDeviceName(): String? {
        val device = activeHeadphoneDevice() ?: return null
        val hasBtPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED

        if (device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP && !hasBtPermission) return null

        return try {
            device.productName?.toString()?.takeIf { it.isNotBlank() }
        } catch (e: SecurityException) {
            null
        }
    }

    private fun activeHeadphoneDevice(): AudioDeviceInfo? {
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        }
    }
}