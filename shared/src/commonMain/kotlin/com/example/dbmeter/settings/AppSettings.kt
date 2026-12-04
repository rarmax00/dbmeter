package com.example.dbmeter.settings

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AppLanguage { SYSTEM, UKRAINIAN, ENGLISH }

/**
 * Вигляд сповіщення сервісу вимірювання (сам сервіс працює завжди, поки ввімкнено фонове вимірювання):
 * OFF = мінімальне (тихе, без рівня), PERSISTENT = із рівнем, TIMED = із рівнем N хвилин після виходу.
 */
enum class NotificationMode { OFF, PERSISTENT, TIMED }

/** 9 позицій слайдера масштабу: 70% … 150% з кроком 10%. Індекс 3 = 100%. */
val ScaleSteps: List<Float> = listOf(0.7f, 0.8f, 0.9f, 1.0f, 1.1f, 1.2f, 1.3f, 1.4f, 1.5f)
const val DefaultScaleStep = 3

val TimedDurationOptionsMinutes: List<Int> = listOf(15, 30, 60)
const val DefaultTimedDurationMinutes = 30

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val scaleStep: Int = DefaultScaleStep,
    val notificationMode: NotificationMode = NotificationMode.OFF,
    val timedDurationMinutes: Int = DefaultTimedDurationMinutes,
    /** Постійний фоновий облік: сервіс працює, поки застосунок закрито */
    val backgroundMeasurement: Boolean = true
) {
    val scaleFactor: Float get() = ScaleSteps[scaleStep.coerceIn(0, ScaleSteps.lastIndex)]
}

interface SettingsStorage {
    fun load(): AppSettings
    fun save(settings: AppSettings)
}

internal inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
    try {
        if (name == null) default else enumValueOf<T>(name)
    } catch (e: IllegalArgumentException) {
        default
    }