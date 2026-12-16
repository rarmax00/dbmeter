package com.example.dbmeter.settings

import android.content.Context

class AndroidSettingsStorage(context: Context) : SettingsStorage {
    private val prefs = context.getSharedPreferences("dbmeter_settings", Context.MODE_PRIVATE)

    override fun load(): AppSettings = AppSettings(
        themeMode = enumOrDefault(prefs.getString(KEY_THEME, null), ThemeMode.SYSTEM),
        language = enumOrDefault(prefs.getString(KEY_LANGUAGE, null), AppLanguage.SYSTEM),
        scaleStep = prefs.getInt(KEY_SCALE, DefaultScaleStep).coerceIn(0, ScaleSteps.lastIndex),
        notificationMode = enumOrDefault(prefs.getString(KEY_NOTIF_MODE, null), NotificationMode.OFF),
        timedDurationMinutes = prefs.getInt(KEY_NOTIF_DURATION, DefaultTimedDurationMinutes).coerceAtLeast(1),
        backgroundMeasurement = prefs.getBoolean(KEY_BACKGROUND, true)
    )

    override fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putString(KEY_LANGUAGE, settings.language.name)
            .putInt(KEY_SCALE, settings.scaleStep)
            .putString(KEY_NOTIF_MODE, settings.notificationMode.name)
            .putInt(KEY_NOTIF_DURATION, settings.timedDurationMinutes)
            .putBoolean(KEY_BACKGROUND, settings.backgroundMeasurement)
            .apply()
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SCALE = "scale_step"
        private const val KEY_NOTIF_MODE = "notification_mode"
        private const val KEY_NOTIF_DURATION = "notification_duration_minutes"
        private const val KEY_BACKGROUND = "background_measurement"
    }
}