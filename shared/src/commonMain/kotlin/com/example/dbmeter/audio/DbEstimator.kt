package com.example.dbmeter.audio

/**
 * Модель спирається на європейський стандарт EN 50332:
 *  - тестовий сигнал має RMS −10 дБFS; на максимальній гучності комбінація "програвач + навушники"
 *    дає не більше 100 дБ(A);
 *  - при роздільних програвачі й навушниках програвач віддає не більше 150 мВ RMS, тож 100 дБ(A)
 *    відповідає чутливості навушників 116.5 дБ/В.
 *
 * Максимальний рівень на повній гучності:
 *  - бездротові та невідомі навушники — стеля стандарту (100);
 *  - профіль із чутливістю — стеля + поправка на чутливість;
 *  - профіль "макс. вихідний рівень" (USB-C із власним ЦАП) — значення виробника.
 * Далі додаються реальна атенюація гучності й відхилення сигналу від тестового.
 */
object DbEstimator {
    private const val REGULATED_MAX_SPL = 100f
    private const val TEST_SIGNAL_RMS_DBFS = -10f
    private const val REFERENCE_SENSITIVITY_DB_PER_VOLT = 116.5f
    private const val OUTPUT_SPL_FLOOR = 70f
    private const val OUTPUT_SPL_CEILING = 120f

    fun estimateDb(
        volumeAttenuationDb: Float,
        matchedProfile: HeadphoneProfile?,
        signalLevelDb: Float?
    ): Float {
        val maxLevel = when {
            matchedProfile == null ||
                    matchedProfile.connectionType == ProfileConnectionType.BLUETOOTH -> REGULATED_MAX_SPL

            matchedProfile.sensitivityReference == SensitivityReference.MAX_OUTPUT_SPL ->
                matchedProfile.sensitivityDb.coerceIn(OUTPUT_SPL_FLOOR, OUTPUT_SPL_CEILING)

            else -> REGULATED_MAX_SPL +
                    (SensitivityMath.toDbSplPerVolt(matchedProfile) - REFERENCE_SENSITIVITY_DB_PER_VOLT)
                        .coerceIn(-20f, 20f)
        }

        val baseline = maxLevel + volumeAttenuationDb.coerceIn(-60f, 0f)
        val signalAdjustment = if (signalLevelDb != null) {
            (signalLevelDb - TEST_SIGNAL_RMS_DBFS).coerceIn(-40f, 10f)
        } else 0f

        return (baseline + signalAdjustment).coerceAtLeast(0f)
    }
}