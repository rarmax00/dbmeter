package com.example.dbmeter.audio

import kotlinx.serialization.Serializable

enum class ProfileConnectionType { WIRED_3_5MM, USB_C, BLUETOOTH }

/**
 * Як вказано специфікацію. MAX_OUTPUT_SPL — максимальний вихідний рівень (дБ SPL) за даними
 * виробника: для навушників із власним ЦАП, які не публікують чутливість.
 */
enum class SensitivityReference { PER_MILLIWATT, PER_VOLT, MAX_OUTPUT_SPL }

@Serializable
data class HeadphoneProfile(
    val id: String,
    val name: String,
    val connectionType: ProfileConnectionType,
    val sensitivityDb: Float,
    val sensitivityReference: SensitivityReference,
    val impedanceOhms: Float
)