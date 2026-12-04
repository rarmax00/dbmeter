package com.example.dbmeter.audio

import kotlin.math.log10

object SensitivityMath {
    /**
     * Чутливість у дБ SPL на 1 вольт. Телефон і ЦАП — джерела напруги, тому саме дБ/В
     * визначає гучність. Для MAX_OUTPUT_SPL чутливості немає — оцінювач цю функцію не викликає.
     */
    fun toDbSplPerVolt(profile: HeadphoneProfile): Float = when (profile.sensitivityReference) {
        SensitivityReference.PER_VOLT -> profile.sensitivityDb
        SensitivityReference.PER_MILLIWATT ->
            profile.sensitivityDb + 10f * log10(1000f / profile.impedanceOhms)
        SensitivityReference.MAX_OUTPUT_SPL -> profile.sensitivityDb
    }

    /** Чутливість у дБ SPL на 1 мВт. */
    fun toDbSplAt1mW(profile: HeadphoneProfile): Float = when (profile.sensitivityReference) {
        SensitivityReference.PER_MILLIWATT -> profile.sensitivityDb
        SensitivityReference.PER_VOLT ->
            profile.sensitivityDb - 10f * log10(1000f / profile.impedanceOhms)
        SensitivityReference.MAX_OUTPUT_SPL -> profile.sensitivityDb
    }
}