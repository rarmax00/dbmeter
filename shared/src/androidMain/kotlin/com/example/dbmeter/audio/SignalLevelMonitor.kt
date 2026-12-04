package com.example.dbmeter.audio

import android.media.audiofx.Visualizer
import android.os.SystemClock

/**
 * ОДИН вимірювач на весь процес — і для застосунку, і для сервісу сповіщень.
 *
 * Два окремі Visualizer на одній аудіосесії можуть забирати керування один в одного,
 * і той, що його втратив, отримує помилку -5 (ERROR_INVALID_OPERATION).
 */
object SignalLevelMonitor {
    private const val WARMUP_MS = 800L
    private const val HOLD_LAST_GOOD_MS = 2000L
    private const val GIVE_UP_MS = 5000L
    private const val REATTACH_THROTTLE_MS = 1000L
    private const val FAILURES_BEFORE_REATTACH = 2
    private const val SILENCE_DB = -90f
    private const val SILENCE_SUSPECT_MS = 5000L
    private const val IDLE_GAP_MS = 2000L

    private val lock = Any()
    private var users = 0
    private var visualizer: Visualizer? = null
    private var attachedAt = 0L
    private var lastAttachAttemptAt = 0L
    private var lastGoodDb: Float? = null
    private var lastGoodAt = 0L
    private var noSignalSince = 0L
    private var consecutiveFailures = 0
    private var lastReadAt = 0L
    private var silentSince = 0L

    @Volatile
    var status: String = "not started"
        private set

    fun acquire() {
        synchronized(lock) {
            users++
            if (users == 1) {
                noSignalSince = SystemClock.elapsedRealtime()
                consecutiveFailures = 0
                lastGoodDb = null
                silentSince = 0L
                attach()
            }
        }
    }

    fun release() {
        synchronized(lock) {
            if (users > 0) users--
            if (users == 0) {
                detach()
                status = "stopped"
            }
        }
    }

    fun read(): SignalReading = synchronized(lock) { readLocked() }

    private fun readLocked(): SignalReading {
        if (users == 0) return SignalReading(SignalState.UNAVAILABLE)
        val now = SystemClock.elapsedRealtime()

        // Довга перерва між викликами = була пауза; "тишу" рахуємо заново
        if (now - lastReadAt > IDLE_GAP_MS) silentSince = 0L
        lastReadAt = now

        if (visualizer == null && now - lastAttachAttemptAt >= REATTACH_THROTTLE_MS) attach()
        val v = visualizer ?: return fallbackReading(now)

        if (now - attachedAt < WARMUP_MS) {
            status = "warming up"
            return fallbackReading(now)
        }

        val measurement = Visualizer.MeasurementPeakRms()
        val code = try {
            v.getMeasurementPeakRms(measurement)
        } catch (e: Exception) {
            -1
        }

        if (code == Visualizer.SUCCESS) {
            val db = measurement.mRms / 100f // мілібели -> дБ

            // Цифрова тиша, поки звук нібито грає, довше за кілька секунд — підозріло
            // (захищений контент або немає захоплення). Не видаємо це за реальний сигнал.
            if (db <= SILENCE_DB) {
                if (silentSince == 0L) silentSince = now
                if (now - silentSince >= SILENCE_SUSPECT_MS) {
                    status = "digital silence while audio is active (protected content?)"
                    return SignalReading(SignalState.UNAVAILABLE)
                }
            } else {
                silentSince = 0L
            }

            lastGoodDb = db
            lastGoodAt = now
            noSignalSince = 0L
            consecutiveFailures = 0
            status = "ok"
            return SignalReading(SignalState.LIVE, db)
        }

        consecutiveFailures++
        status = "measurement failed (code $code, attempt $consecutiveFailures)"
        if (noSignalSince == 0L) noSignalSince = now
        if (consecutiveFailures >= FAILURES_BEFORE_REATTACH) {
            detach() // наступний виклик створить свіжий екземпляр
            consecutiveFailures = 0
        }
        return fallbackReading(now)
    }

    /** Коротко тримаємо останнє добре значення; далі — "вимірюється", а згодом "недоступно". */
    private fun fallbackReading(now: Long): SignalReading {
        val held = lastGoodDb
        if (held != null && now - lastGoodAt <= HOLD_LAST_GOOD_MS) {
            return SignalReading(SignalState.LIVE, held)
        }
        if (noSignalSince == 0L) noSignalSince = now
        return if (now - noSignalSince >= GIVE_UP_MS) SignalReading(SignalState.UNAVAILABLE)
        else SignalReading(SignalState.MEASURING)
    }

    private fun attach() {
        val now = SystemClock.elapsedRealtime()
        lastAttachAttemptAt = now
        try {
            val v = Visualizer(0)
            v.setMeasurementMode(Visualizer.MEASUREMENT_MODE_PEAK_RMS)
            val enableResult = v.setEnabled(true)
            if (enableResult != Visualizer.SUCCESS) {
                safeRelease(v)
                status = "attach failed: enable returned $enableResult"
                return
            }
            visualizer = v
            attachedAt = now
            status = "attached"
        } catch (e: Exception) {
            visualizer = null
            status = "attach error: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    private fun detach() {
        visualizer?.let { safeRelease(it) }
        visualizer = null
    }

    private fun safeRelease(v: Visualizer) {
        try {
            v.release()
        } catch (e: Exception) {
            // ігноруємо
        }
    }
}