package com.example.dbmeter.audio

import android.content.Context

/**
 * Журнал "здоров'я" фонового вимірювання: пульс сервісу, перерви й причина невдалого старту.
 * Показує користувачеві, чи сервіс справді працював і коли система його зупиняла.
 */
class BackgroundHealth(context: Context) {
    private val prefs = context.getSharedPreferences("dbmeter_background_health", Context.MODE_PRIVATE)
    private var lastPersistedBeat = 0L

    /** Перерва у вимірюванні: від і до (мілісекунди за годинником). */
    data class Interruption(val fromMillis: Long, val toMillis: Long)

    /** Сервіс стартує: якщо минулий запуск не завершився "чисто" — це була перерва. */
    fun onServiceStarted(nowMillis: Long) {
        val lastBeat = prefs.getLong(KEY_LAST_BEAT, 0L)
        if (lastBeat != 0L && nowMillis - lastBeat >= MIN_INTERRUPTION_MS) {
            recordInterruption(lastBeat, nowMillis)
        }
        persistBeat(nowMillis)
        clearError()
    }

    /** Один крок циклу сервісу; gapMillis — реальний проміжок від попереднього кроку. */
    fun onTick(nowMillis: Long, gapMillis: Long) {
        if (gapMillis >= MIN_INTERRUPTION_MS) recordInterruption(nowMillis - gapMillis, nowMillis)
        if (nowMillis - lastPersistedBeat >= BEAT_PERSIST_MS) persistBeat(nowMillis)
    }

    /** Чисте завершення (користувач вимкнув вимірювання) — це не перерва. */
    fun onServiceStoppedCleanly() {
        prefs.edit().putLong(KEY_LAST_BEAT, 0L).apply()
        lastPersistedBeat = 0L
    }

    fun lastInterruption(): Interruption? {
        val from = prefs.getLong(KEY_INT_FROM, 0L)
        val to = prefs.getLong(KEY_INT_TO, 0L)
        return if (from != 0L && to > from) Interruption(from, to) else null
    }

    fun setError(text: String) {
        prefs.edit().putString(KEY_ERROR, text).apply()
    }

    fun clearError() {
        prefs.edit().remove(KEY_ERROR).apply()
    }

    fun lastError(): String? = prefs.getString(KEY_ERROR, null)

    private fun persistBeat(nowMillis: Long) {
        prefs.edit().putLong(KEY_LAST_BEAT, nowMillis).apply()
        lastPersistedBeat = nowMillis
    }

    private fun recordInterruption(from: Long, to: Long) {
        prefs.edit().putLong(KEY_INT_FROM, from).putLong(KEY_INT_TO, to).apply()
    }

    companion object {
        private const val KEY_LAST_BEAT = "last_beat"
        private const val KEY_INT_FROM = "interruption_from"
        private const val KEY_INT_TO = "interruption_to"
        private const val KEY_ERROR = "last_error"

        /** Перерви коротші за хвилину не реєструємо (їх і так покриває облік проміжків) */
        private const val MIN_INTERRUPTION_MS = 60_000L
        private const val BEAT_PERSIST_MS = 15_000L
    }
}