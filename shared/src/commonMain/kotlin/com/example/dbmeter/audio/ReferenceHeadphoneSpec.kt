package com.example.dbmeter.audio

import kotlinx.serialization.Serializable

@Serializable
data class ReferenceHeadphoneSpec(
    val name: String,
    val connectionType: ProfileConnectionType,
    val sensitivityDb: Float,
    val sensitivityReference: SensitivityReference,
    val impedanceOhms: Float,
    /** Звідки взято значення (бажано з посиланням) */
    val source: String,
    /** Інші назви тієї самої моделі — для пошуку; необов'язково */
    val aliases: List<String> = emptyList()
)

enum class ReferenceUpdateStatus { UPDATED, NO_CHANGES, FAILED }

data class ReferenceUpdateResult(
    val status: ReferenceUpdateStatus,
    val added: Int = 0,
    val total: Int = 0
)

interface ReferenceHeadphoneDatabase {
    fun search(query: String): List<ReferenceHeadphoneSpec>

    /** Платформи без оновлення (iOS поки що) лишають значення за замовчуванням */
    fun entryCount(): Int = 0
    fun supportsUpdate(): Boolean = false
    suspend fun updateFromServer(): ReferenceUpdateResult =
        ReferenceUpdateResult(ReferenceUpdateStatus.FAILED)
}