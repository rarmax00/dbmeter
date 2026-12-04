package com.example.dbmeter

import kotlin.math.PI

/** Математика шкали-кільця. Винесена окремо, щоб її можна було перевірити тестами. */
internal object GaugeMath {
    const val MIN_DB = 0f
    const val MAX_DB = 120f

    /** Частка дуги (0..1) для рівня в дБ. */
    fun fraction(db: Float): Float = ((db - MIN_DB) / (MAX_DB - MIN_DB)).coerceIn(0f, 1f)

    /**
     * Мінімальний кут дуги, щоб навіть дуже низький рівень був видимий.
     * Довжина дуги — 10% товщини кільця; з круглими кінцями це виглядає як крапка.
     */
    fun minVisibleSweepDegrees(strokeWidth: Float, radius: Float): Float {
        if (radius <= 0f) return 0f
        return (strokeWidth * 0.1f / radius) * (180f / PI.toFloat())
    }

    /** Кут дуги, який треба намалювати: пропорційний рівню, але не менший за видимий мінімум. */
    fun visibleSweepDegrees(fraction: Float, totalSweep: Float, strokeWidth: Float, radius: Float): Float =
        maxOf(totalSweep * fraction, minVisibleSweepDegrees(strokeWidth, radius))
}