package com.example.dbmeter.audio

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.dbmeter.i18n.EnglishStrings
import com.example.dbmeter.i18n.Strings
import com.example.dbmeter.i18n.UkrainianStrings
import com.example.dbmeter.settings.AndroidSettingsStorage
import com.example.dbmeter.settings.AppLanguage
import java.util.Locale

/**
 * Попередження за ITU-T H.870: на порогах тижневої норми (за замовчуванням 80% і 100%).
 * Кожен рівень сповіщає один раз; рівні скидаються з гістерезисом, коли відсоток помітно падає.
 */
class DoseAlerts(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("dbmeter_alerts", Context.MODE_PRIVATE)

    fun onWeeklyPercent(percent: Double) {
        synchronized(lock) {
            val stored = prefs.getInt(KEY_LEVEL, LEVEL_NONE)
            var level = stored

            // Гістерезис: нижче ~94% порогу попередження скидаємо все,
            // нижче 95% порогу ліміту — лише рівень "ліміт"
            if (percent < WARN_PERCENT * 0.9375) {
                level = LEVEL_NONE
            } else if (percent < LIMIT_PERCENT * 0.95 && level >= LEVEL_LIMIT) {
                level = LEVEL_WARN
            }

            val reached = when {
                percent >= LIMIT_PERCENT -> LEVEL_LIMIT
                percent >= WARN_PERCENT -> LEVEL_WARN
                else -> LEVEL_NONE
            }

            var toPost = LEVEL_NONE
            if (reached > level) {
                toPost = reached
                level = reached
            }

            if (level != stored) prefs.edit().putInt(KEY_LEVEL, level).apply()
            if (toPost != LEVEL_NONE) post(toPost)
        }
    }

    private fun strings(): Strings = when (AndroidSettingsStorage(appContext).load().language) {
        AppLanguage.UKRAINIAN -> UkrainianStrings
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.SYSTEM ->
            if (Locale.getDefault().language == "uk") UkrainianStrings else EnglishStrings
    }

    private fun post(level: Int) {
        try {
            val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "Listening alerts", NotificationManager.IMPORTANCE_HIGH)
                )
            }
            val s = strings()
            val launchIntent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
            val pending = launchIntent?.let {
                PendingIntent.getActivity(
                    appContext, 1, it,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }
            val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(NotificationIcons.statusIcon(appContext, android.R.drawable.ic_dialog_alert))
                .setContentTitle(if (level >= LEVEL_LIMIT) s.doseAlert100Title else s.doseAlert80Title)
                .setContentText(s.doseAlertBody)
                .setStyle(NotificationCompat.BigTextStyle().bigText(s.doseAlertBody))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
            if (pending != null) builder.setContentIntent(pending)
            manager.notify(ALERT_ID, builder.build())
        } catch (e: Exception) {
            // немає дозволу чи система відмовила — не валимо застосунок
        }
    }

    companion object {
        /** Пороги у відсотках тижневої норми. Для швидкої перевірки можна тимчасово поставити 0.05 і 0.1. */
        const val WARN_PERCENT = 80.0
        const val LIMIT_PERCENT = 100.0

        private const val LEVEL_NONE = 0
        private const val LEVEL_WARN = 1
        private const val LEVEL_LIMIT = 2
        private const val KEY_LEVEL = "alert_level"
        private const val CHANNEL_ID = "dbmeter_alerts"
        private const val ALERT_ID = 2001
        private val lock = Any()
    }
}