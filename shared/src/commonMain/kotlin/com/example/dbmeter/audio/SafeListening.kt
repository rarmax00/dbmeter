package com.example.dbmeter.audio

import kotlin.math.pow

/**
 * Модель "тижневої норми слуху" за стандартом ВООЗ/МСЕ (ITU-T H.870):
 * 100% = еквівалент 80 дБ(A) протягом 40 годин на тиждень, обмінний коефіцієнт 3 дБ
 * (кожні +3 дБ скорочують допустимий час удвічі).
 *
 * Наш рівень — оцінка без A-зважування, тож для типової музики розрахунок радше
 * завищує експозицію. Похибка самої оцінки рівня — кілька дБ і більше.
 */
object SafeListening {
    const val REFERENCE_DB = 80.0
    const val WEEKLY_ALLOWANCE_SECONDS = 40.0 * 3600.0

    /** Скільки "еквівалентних секунд на 80 дБ" дає одна секунда прослуховування на рівні levelDb. */
    fun doseWeightPerSecond(levelDb: Float): Double =
        10.0.pow((levelDb - REFERENCE_DB) / 10.0)

    fun percentOfWeekly(doseSeconds: Double): Double =
        doseSeconds / WEEKLY_ALLOWANCE_SECONDS * 100.0
}