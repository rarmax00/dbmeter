package com.example.dbmeter.audio

import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlin.math.log10

@Serializable
data class DailyExposure(
    val peakDb: Float = 0f,
    val sumDb: Float = 0f,
    val sampleCount: Int = 0,
    /** Реально прослуханий час, секунди (за справжніми проміжками між замірами) */
    val listeningSeconds: Double = 0.0,
    /** "Еквівалентні секунди на 80 дБ" — основа для відсотка тижневої норми (див. SafeListening) */
    val doseSeconds: Double = 0.0,
    /** Час (с), за який рівень був відомий — знаменник для енергетичного середнього */
    val levelSeconds: Double = 0.0
) {
    /**
     * Енергетично усереднений рівень (Leq), узгоджений з нормою слуху.
     * Не просте середнє дБ: воно занижує, коли рівень коливається.
     */
    val averageDb: Float
        get() = when {
            levelSeconds > 0.0 && doseSeconds > 0.0 ->
                (SafeListening.REFERENCE_DB + 10.0 * log10(doseSeconds / levelSeconds)).toFloat()
            sampleCount > 0 -> sumDb / sampleCount
            else -> 0f
        }
}

@Serializable
data class DatedExposure(val date: String, val exposure: DailyExposure)

/** Старі дані без levelSeconds: наближаємо його кількістю замірів (приблизно 1 с кожен). */
fun DailyExposure.migrated(): DailyExposure =
    if (levelSeconds == 0.0 && sampleCount > 0) copy(levelSeconds = sampleCount.toDouble()) else this

/** Додає один замір, що охоплює `seconds` реального часу. levelDb == null — лише час. */
fun DailyExposure.withSample(levelDb: Float?, seconds: Double = 1.0): DailyExposure {
    val withTime = copy(listeningSeconds = listeningSeconds + seconds)
    return if (levelDb == null) {
        withTime
    } else {
        withTime.copy(
            peakDb = maxOf(peakDb, levelDb),
            sumDb = sumDb + levelDb,
            sampleCount = sampleCount + 1,
            doseSeconds = doseSeconds + seconds * SafeListening.doseWeightPerSecond(levelDb),
            levelSeconds = levelSeconds + seconds
        )
    }
}

interface ExposureLog {
    val todayFlow: StateFlow<DailyExposure>?
        get() = null

    fun loadToday(): DailyExposure
    fun saveToday(exposure: DailyExposure)

    /** Записує замір і повертає актуальну статистику за сьогодні. */
    fun recordSecond(levelDb: Float?): DailyExposure {
        val updated = loadToday().withSample(levelDb)
        saveToday(updated)
        return updated
    }

    /** Звук не грає: наступний замір не повинен "дотягувати" час за паузу. */
    fun markIdle() {}

    /** Попередні дні тижневого вікна (без сьогоднішнього), від старих до нових. */
    fun loadPastDays(): List<DatedExposure> = emptyList()
}