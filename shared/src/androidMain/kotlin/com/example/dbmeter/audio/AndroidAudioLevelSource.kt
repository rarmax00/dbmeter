package com.example.dbmeter.audio

import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.SystemClock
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

    override fun currentSourceGainDb(): Float {
        val device = activeHeadphoneDevice() ?: return 0f
        return when (currentOutputType()) {
            OutputType.WIRED_USB -> estimateUsbDacGainDb(device.productName?.toString())
            OutputType.WIRED_ANALOG -> estimateAnalogJackGainDb()
            else -> 0f
        }
    }

    override fun currentOutputType(): OutputType {
        val device = activeHeadphoneDevice() ?: return OutputType.SPEAKER
        return when (device.type) {
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> OutputType.WIRED_ANALOG
            AudioDeviceInfo.TYPE_USB_HEADSET,
            AudioDeviceInfo.TYPE_USB_DEVICE -> OutputType.WIRED_USB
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

    private var cachedDevice: AudioDeviceInfo? = null
    private var cachedDeviceAt = 0L

    private fun activeHeadphoneDevice(): AudioDeviceInfo? {
        val now = SystemClock.elapsedRealtime()
        if (now - cachedDeviceAt < 250L) return cachedDevice
        val devices = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val found = devices.firstOrNull {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_USB_DEVICE ||
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
        }
        cachedDevice = found
        cachedDeviceAt = now
        return found
    }

    /**
     * База EN 50332 відповідає 0.474 Vrms на 0 дБFS.
     * Звичайний USB-C ЦАП (1.0 Vrms) дає +6.5 дБ, потужний портативний ЦАП (2.0 Vrms) — +12.5 дБ.
     */
    private fun estimateUsbDacGainDb(productName: String?): Float {
        val name = productName?.lowercase().orEmpty()
        val isHighPowerDac = HIGH_POWER_USB_KEYWORDS.any { name.contains(it) }
        return if (isHighPowerDac) 12.5f else 6.5f
    }

    /**
     * Стандартний 3.5 мм кодек смартфона (~0.50 Vrms) дає +0.5 дБ відносно 0.474 Vrms;
     * смартфони з виділеним Hi-Fi / Quad-DAC підсилювачем (~1.25–1.5 Vrms) — +8.5 дБ.
     */
    private fun estimateAnalogJackGainDb(): Float {
        val brand = Build.MANUFACTURER.lowercase()
        val model = Build.MODEL.lowercase()
        val isHiFiPhone = (brand == "lg" && (model.contains("v30") || model.contains("v40") ||
                model.contains("v50") || model.contains("v60") || model.contains("g7") ||
                model.contains("g8") || model.startsWith("lm-"))) ||
                (brand == "asus" && model.contains("rog")) ||
                (brand == "meizu" && model.contains("pro"))
        return if (isHiFiPhone) 8.5f else 0.5f
    }

    companion object {
        private val HIGH_POWER_USB_KEYWORDS = listOf(
            "fiio", "ka1", "ka3", "ka5", "ka11", "ka13", "ka15", "ka17", "btr",
            "moondrop", "dawn", "moonriver", "ibasso", "dc03", "dc04", "dc05", "dc06", "dc07",
            "shanling", "ua1", "ua2", "ua3", "ua4", "ua5", "hiby", "fc3", "fc4", "fc6",
            "tempotec", "sonata", "hidizs", "qudelix", "questyle", "m12", "m15",
            "cayin", "ru6", "ru7", "ddhifi", "tc44", "topping", "xduoo"
        )
    }

}