package com.example.dbmeter.audio

enum class SignalState {
    /** Є реальний виміряний сигнал */
    LIVE,
    /** Вимірювач прогрівається або перепідключається — числа ще немає */
    MEASURING,
    /** Живого сигналу немає (немає дозволу, захищений контент тощо) — лише оцінка за гучністю */
    UNAVAILABLE
}

data class SignalReading(val state: SignalState, val rmsDbFs: Float? = null)

interface AudioLevelSource {
    fun currentVolumeFraction(): Float
    fun currentVolumeAttenuationDb(): Float
    fun currentSourceGainDb(): Float = 0f
    fun currentOutputType(): OutputType
    fun currentDeviceName(): String?
    fun currentSignalLevelDb(): Float?
    fun signalStatus(): String
    fun isAudioActive(): Boolean

    /** Платформи без стану прогріву (iOS) використовують це значення за замовчуванням. */
    fun currentSignal(): SignalReading {
        val db = currentSignalLevelDb()
        return if (db != null) SignalReading(SignalState.LIVE, db)
        else SignalReading(SignalState.UNAVAILABLE)
    }

    fun start() {}
    fun stop() {}
}

enum class OutputType { WIRED_ANALOG, WIRED_USB, BLUETOOTH, SPEAKER, UNKNOWN }