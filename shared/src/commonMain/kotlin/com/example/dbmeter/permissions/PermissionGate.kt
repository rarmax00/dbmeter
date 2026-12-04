package com.example.dbmeter.permissions

enum class AppPermission { MICROPHONE, BLUETOOTH, NOTIFICATIONS }

data class PermissionState(
    val permission: AppPermission,
    val granted: Boolean,
    /** Система більше не показує запит — лишається тільки відкрити налаштування застосунку */
    val permanentlyDenied: Boolean
)

interface PermissionGate {
    /** Дозволи, потрібні на цій платформі та версії ОС (порожній список = нічого не потрібно) */
    fun states(): List<PermissionState>

    /** Запитує те, що ще можна запитати; якщо запит уже неможливий — відкриває налаштування */
    fun requestMissing()

    fun openAppSettings()
}

/** Для платформ, де дозволи ще не підключені (iOS) */
object NoPermissionsRequired : PermissionGate {
    override fun states(): List<PermissionState> = emptyList()
    override fun requestMissing() {}
    override fun openAppSettings() {}
}