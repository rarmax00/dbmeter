package com.example.dbmeter.audio

/**
 * Спрощена, узагальнена оцінка рівня звуку в навушниках.
 *
 * Важливо: це НЕ реальний виміряний SPL (sound pressure level).
 * Жодна ОС не дає застосункам доступ до мікрофона всередині навушників,
 * тож повністю точне вимірювання для довільних навушників програмно неможливе.
 *
 * Оцінка базується на системній гучності + узагальненій "типовій" кривій,
 * без прив'язки до жодної конкретної моделі. Користувач може підправити
 * calibrationOffsetDb вручну під свої навушники/слух.
 */
object DbEstimator {
    private const val DEFAULT_MAX_SPL = 100f
    private const val RANGE = 50f

    fun estimateDb(volumeFraction: Float, calibrationOffsetDb: Float = 0f): Float {
        val maxSpl = DEFAULT_MAX_SPL + calibrationOffsetDb
        val minSpl = maxSpl - RANGE
        return (minSpl + volumeFraction.coerceIn(0f, 1f) * RANGE).coerceAtLeast(0f)
    }
}