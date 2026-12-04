package com.example.dbmeter.settings

import platform.Foundation.NSUserDefaults

class IosSettingsStorage : SettingsStorage {
    private val defaults = NSUserDefaults.standardUserDefaults

    override fun load(): AppSettings {
        val scale = if (defaults.objectForKey(KEY_SCALE) == null) DefaultScaleStep
        else defaults.integerForKey(KEY_SCALE).toInt()
        val duration = if (defaults.objectForKey(KEY_NOTIF_DURATION) == null) DefaultTimedDurationMinutes
        else defaults.integerForKey(KEY_NOTIF_DURATION).toInt()
        return AppSettings(
            themeMode = enumOrDefault(defaults.stringForKey(KEY_THEME), ThemeMode.SYSTEM),
            language = enumOrDefault(defaults.stringForKey(KEY_LANGUAGE), AppLanguage.SYSTEM),
            scaleStep = scale.coerceIn(0, ScaleSteps.lastIndex),
            notificationMode = enumOrDefault(defaults.stringForKey(KEY_NOTIF_MODE), NotificationMode.OFF),
            timedDurationMinutes = duration
        )
    }

    override fun save(settings: AppSettings) {
        defaults.setObject(settings.themeMode.name, KEY_THEME)
        defaults.setObject(settings.language.name, KEY_LANGUAGE)
        defaults.setInteger(settings.scaleStep.toLong(), KEY_SCALE)
        defaults.setObject(settings.notificationMode.name, KEY_NOTIF_MODE)
        defaults.setInteger(settings.timedDurationMinutes.toLong(), KEY_NOTIF_DURATION)
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_SCALE = "scale_step"
        private const val KEY_NOTIF_MODE = "notification_mode"
        private const val KEY_NOTIF_DURATION = "notification_duration_minutes"
    }
}