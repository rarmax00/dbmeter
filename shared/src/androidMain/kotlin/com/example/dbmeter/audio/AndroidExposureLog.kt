package com.example.dbmeter.audio

import android.content.Context
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AndroidExposureLog(context: Context) : ExposureLog {
    private val prefs = context.getSharedPreferences("dbmeter_exposure", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }
    private val alerts = DoseAlerts(context)

    private fun dateKey(date: Date): String = dayFormat.format(date)

    private fun daysAgo(days: Int): Date {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -days)
        return calendar.time
    }


    private fun decodeExposure(raw: String): DailyExposure? =
        try {
            json.decodeFromString<DailyExposure>(raw).migrated()
        } catch (e: Exception) {
            null
        }

    private fun loadHistory(): List<DatedExposure> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<DatedExposure>>(raw).map { it.copy(exposure = it.exposure.migrated()) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun archive(date: String, exposure: DailyExposure) {
        if (exposure.listeningSeconds <= 0.0) return
        val cutoff = dateKey(daysAgo(6))
        val updated = (loadHistory().filter { it.date != date } + DatedExposure(date, exposure))
            .filter { it.date >= cutoff }
            .sortedBy { it.date }
        prefs.edit().putString(KEY_HISTORY, json.encodeToString(updated)).apply()
        pastDoseCacheAt = 0L
    }

    /** Сума доз попередніх днів тижневого вікна; кешується, щоб не читати історію щосекунди. */
    private fun pastDoseSecondsLocked(now: Long): Double {
        if (pastDoseCacheAt == 0L || now - pastDoseCacheAt > PAST_DOSE_CACHE_MS) {
            val today = dateKey(Date())
            val cutoff = dateKey(daysAgo(6))
            pastDoseCache = loadHistory()
                .filter { it.date >= cutoff && it.date < today }
                .sumOf { it.exposure.doseSeconds }
            pastDoseCacheAt = now
        }
        return pastDoseCache
    }

    private fun loadTodayLocked(): DailyExposure {
        // Дані, записані за старою (неточною) калібровкою моделі, відкидаємо
        if (prefs.getInt(KEY_CALIBRATION, 0) != CALIBRATION_VERSION) {
            prefs.edit()
                .remove(KEY_DATE).remove(KEY_DATA).remove(KEY_HISTORY)
                .putInt(KEY_CALIBRATION, CALIBRATION_VERSION)
                .apply()
            pastDoseCacheAt = 0L
        }
        val today = dateKey(Date())
        val storedKey = prefs.getString(KEY_DATE, null)
        val stored = prefs.getString(KEY_DATA, null)?.let { decodeExposure(it) }

        val resolved = if (storedKey != null && storedKey != today) {
            // Почалась нова доба: вчорашні дані переходять в історію тижня
            if (stored != null) archive(storedKey, stored)
            prefs.edit().remove(KEY_DATE).remove(KEY_DATA).apply()
            DailyExposure()
        } else if (storedKey == today && stored != null) {
            stored
        } else {
            DailyExposure()
        }
        sharedTodayFlow?.value = resolved
        return resolved
    }

    private fun saveTodayLocked(exposure: DailyExposure) {
        prefs.edit()
            .putString(KEY_DATE, dateKey(Date()))
            .putString(KEY_DATA, json.encodeToString(exposure))
            .apply()
        sharedTodayFlow?.value = exposure
    }

    private val stateFlow: MutableStateFlow<DailyExposure> = synchronized(lock) {
        sharedTodayFlow ?: MutableStateFlow(loadTodayLocked()).also { sharedTodayFlow = it }
    }

    override val todayFlow: StateFlow<DailyExposure> = stateFlow.asStateFlow()

    override fun loadToday(): DailyExposure = synchronized(lock) { loadTodayLocked() }

    override fun saveToday(exposure: DailyExposure) {
        synchronized(lock) {
            if (exposure.listeningSeconds == 0.0) lastRecordAt = 0L
            saveTodayLocked(exposure)
        }
    }

    /**
     * Викликається і застосунком, і сервісом сповіщень.
     * Додає РЕАЛЬНИЙ проміжок часу від попереднього заміру. Заміри ближче ніж 0.9 с
     * відкидаються, щоб застосунок і сервіс не рахували один і той самий момент двічі.
     * Після оновлення перевіряє пороги тижневої норми (попередження H.870).
     */
    override fun recordSecond(levelDb: Float?): DailyExposure {
        var weeklyPercent: Double? = null
        val result = synchronized(lock) {
            val now = SystemClock.elapsedRealtime()
            val current = loadTodayLocked()
            val prev = lastRecordAt
            val gapMs = if (prev == 0L) 1000L else now - prev
            if (prev != 0L && gapMs < MIN_RECORD_INTERVAL_MS) return@synchronized current
            lastRecordAt = now
            // Якщо звук не переривався (markIdle не викликався), рахуємо реальний час навіть при затримці таймера ОС
            val seconds = if (prev == 0L || gapMs > MAX_COUNTED_GAP_MS) 1.0 else gapMs / 1000.0

            val updated = current.withSample(levelDb, seconds)
            saveTodayLocked(updated)
            weeklyPercent = SafeListening.percentOfWeekly(updated.doseSeconds + pastDoseSecondsLocked(now))
            updated
        }
        // Сповіщення відправляємо поза блокуванням журналу
        weeklyPercent?.let { alerts.onWeeklyPercent(it) }
        return result
    }

    override fun markIdle() {
        synchronized(lock) { lastRecordAt = 0L }
    }

    override fun loadPastDays(): List<DatedExposure> = synchronized(lock) {
        loadTodayLocked() // гарантує, що вчорашній день уже в історії
        val today = dateKey(Date())
        val cutoff = dateKey(daysAgo(6))
        loadHistory().filter { it.date >= cutoff && it.date < today }.sortedBy { it.date }
    }

    companion object {
        private const val KEY_DATE = "exposure_date"
        private const val KEY_DATA = "exposure_data_json"
        private const val KEY_HISTORY = "exposure_history_json"
        private const val KEY_CALIBRATION = "calibration_version"
        private const val CALIBRATION_VERSION = 2
        private const val MIN_RECORD_INTERVAL_MS = 900L
        private const val MAX_COUNTED_GAP_MS = 15 * 60_000L
        private const val PAST_DOSE_CACHE_MS = 60_000L
        private val lock = Any()
        private val dayFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        private var lastRecordAt = 0L
        private var pastDoseCache = 0.0
        private var pastDoseCacheAt = 0L
        private var sharedTodayFlow: MutableStateFlow<DailyExposure>? = null
    }
}
