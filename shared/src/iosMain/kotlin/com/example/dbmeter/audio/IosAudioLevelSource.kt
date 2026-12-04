package com.example.dbmeter.audio

import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionPortBluetoothA2DP
import platform.AVFAudio.AVAudioSessionPortBluetoothHFP
import platform.AVFAudio.AVAudioSessionPortBluetoothLE
import platform.AVFAudio.AVAudioSessionPortHeadphones
import platform.AVFAudio.AVAudioSessionPortUSBAudio

class IosAudioLevelSource : AudioLevelSource {
    private val session = AVAudioSession.sharedInstance()

    override fun start() {
        session.setCategory(AVAudioSessionCategoryPlayback, error = null)
        session.setActive(true, error = null)
    }

    override fun stop() {
        session.setActive(false, error = null)
    }

    override fun currentVolumeFraction(): Float = session.outputVolume

    override fun currentVolumeAttenuationDb(): Float {
        // iOS не дає реальної кривої підсилення в дБ, як Android getStreamVolumeDb —
        // чесна лінійна оцінка на основі частки гучності
        return (session.outputVolume - 1f) * 50f
    }

    override fun currentOutputType(): OutputType {
        val output = session.currentRoute.outputs.firstOrNull() ?: return OutputType.SPEAKER
        return when (output.portType) {
            AVAudioSessionPortHeadphones -> OutputType.WIRED_ANALOG
            AVAudioSessionPortUSBAudio -> OutputType.WIRED_USB
            AVAudioSessionPortBluetoothA2DP,
            AVAudioSessionPortBluetoothHFP,
            AVAudioSessionPortBluetoothLE -> OutputType.BLUETOOTH
            else -> OutputType.UNKNOWN
        }
    }

    override fun currentDeviceName(): String? =
        session.currentRoute.outputs.firstOrNull()?.portName

    override fun currentSignalLevelDb(): Float? = null // немає доступу до системного мікшу на iOS

    override fun signalStatus(): String = "not supported on iOS (no public API for system audio)"

    override fun isAudioActive(): Boolean = session.otherAudioPlaying
}