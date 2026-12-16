package com.example.dbmeter.audio

/**
 * Акустична модель оцінки рівня звуку (дБ(A) SPL):
 *  - Базова точка відліку спирається на стандарт EN 50332:
 *    тестовий сигнал має RMS −10 дБFS; при 150 мВ RMS (0.474 Vrms на 0 дБFS) і чутливості
 *    116.5 дБ/В рівень становить 100 дБ(A).
 *  - Для бездротових навушників (Bluetooth) використовується індивідуальна акустична стеля
 *    моделі (MAX_OUTPUT_SPL), оскільки підсилення виконує вбудований підсилювач навушників.
 *  - Для дротових навушників (3.5 мм / USB-C) враховується чутливість, опір (через перерахунок
 *    у дБ/В) та автоматично визначена поправка вихідної напруги джерела (sourceGainDb).
 *  - Для гарнітур із власним ЦАП і фіксованим MAX_OUTPUT_SPL поправка джерела не додається.
 */
object DbEstimator {
    private const val REGULATED_MAX_SPL = 100f
    private const val TEST_SIGNAL_RMS_DBFS = -10f
    private const val REFERENCE_SENSITIVITY_DB_PER_VOLT = 116.5f
    private const val OUTPUT_SPL_FLOOR = 70f
    private const val OUTPUT_SPL_CEILING = 122f

    fun estimateDb(
        volumeAttenuationDb: Float,
        matchedProfile: HeadphoneProfile?,
        signalLevelDb: Float?,
        sourceGainDb: Float = 0f
    ): Float {
        val maxLevel = when {
            matchedProfile == null -> REGULATED_MAX_SPL

            matchedProfile.sensitivityReference == SensitivityReference.MAX_OUTPUT_SPL ->
                matchedProfile.sensitivityDb.coerceIn(OUTPUT_SPL_FLOOR, OUTPUT_SPL_CEILING)

            matchedProfile.connectionType == ProfileConnectionType.BLUETOOTH ->
                REGULATED_MAX_SPL

            else -> {
                val sensitivityCorrection =
                    (SensitivityMath.toDbSplPerVolt(matchedProfile) - REFERENCE_SENSITIVITY_DB_PER_VOLT)
                        .coerceIn(-25f, 25f)
                val effectiveSourceGain = sourceGainDb.coerceIn(-6f, 15f)
                (REGULATED_MAX_SPL + sensitivityCorrection + effectiveSourceGain)
                    .coerceIn(OUTPUT_SPL_FLOOR, OUTPUT_SPL_CEILING)
            }
        }

        val baseline = maxLevel + volumeAttenuationDb.coerceIn(-60f, 0f)
        val signalAdjustment = if (signalLevelDb != null) {
            (signalLevelDb - TEST_SIGNAL_RMS_DBFS).coerceIn(-40f, 10f)
        } else 0f

        return (baseline + signalAdjustment).coerceAtLeast(0f)
    }
}
