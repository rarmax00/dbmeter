package com.example.dbmeter.audio

import android.media.audiofx.Visualizer
import android.os.SystemClock
import kotlin.math.log10
import kotlin.math.sqrt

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
    private var fftBuffer: ByteArray? = null
    private var aWeights: DoubleArray? = null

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
            val rawDb = measurement.mRms / 100f // мілібели -> дБ (Z-зважений RMS)

            // Цифрова тиша, поки звук нібито грає, довше за кілька секунд — підозріло
            // (захищений контент або немає захоплення). Не видаємо це за реальний сигнал.
            if (rawDb <= SILENCE_DB) {
                if (silentSince == 0L) silentSince = now
                if (now - silentSince >= SILENCE_SUSPECT_MS) {
                    status = "digital silence while audio is active (protected content?)"
                    return SignalReading(SignalState.UNAVAILABLE)
                }
            } else {
                silentSince = 0L
            }

            val aWeightedDb = rawDb + computeAWeightingCorrectionDb(v)
            silentSince = 0L
            lastGoodDb = aWeightedDb
            lastGoodAt = now
            noSignalSince = 0L
            consecutiveFailures = 0
            status = "ok"
            return SignalReading(SignalState.LIVE, aWeightedDb)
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
            val range = Visualizer.getCaptureSizeRange()
            val captureSize = 1024.coerceIn(range[0], range[1])
            v.captureSize = captureSize
            v.setMeasurementMode(Visualizer.MEASUREMENT_MODE_PEAK_RMS)
            val enableResult = v.setEnabled(true)
            if (enableResult != Visualizer.SUCCESS) {
                safeRelease(v)
                status = "attach failed: enable returned $enableResult"
                return
            }
            val sampleRateHz = (v.samplingRate / 1000.0).takeIf { it > 0.0 } ?: 48000.0
            fftBuffer = ByteArray(captureSize)
            aWeights = buildAWeightingTable(captureSize / 2, sampleRateHz)
            visualizer = v
            attachedAt = now
            status = "attached"
        } catch (e: Exception) {
            visualizer = null
            fftBuffer = null
            aWeights = null
            status = "attach error: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    private fun detach() {
        visualizer?.let { safeRelease(it) }
        visualizer = null
        fftBuffer = null
        aWeights = null
    }

    /**
     * Спектральна поправка IEC 61672 A-weighting (дБ(A) − дБ(Z)):
     * послаблює глибокий суббас відповідно до кривої чутливості людського вуха.
     */
    private fun computeAWeightingCorrectionDb(v: Visualizer): Float {
        val buf = fftBuffer ?: return 0f
        val weights = aWeights ?: return 0f
        val code = try {
            v.getFft(buf)
        } catch (e: Exception) {
            return 0f
        }
        if (code != Visualizer.SUCCESS) return 0f

        var totalPower = 0.0
        var weightedPower = 0.0
        val bins = weights.size
        for (k in 1 until bins) {
            val re = buf[2 * k].toDouble()
            val im = buf[2 * k + 1].toDouble()
            val magSq = re * re + im * im
            totalPower += magSq
            weightedPower += magSq * weights[k]
        }
        if (totalPower < 64.0 || weightedPower <= 0.0) return 0f
        val deltaDb = 10.0 * log10(weightedPower / totalPower)
        return deltaDb.toFloat().coerceIn(-18f, 3f)
    }

    private fun buildAWeightingTable(numBins: Int, sampleRateHz: Double): DoubleArray {
        val fftSize = numBins * 2.0
        val c1 = 20.6 * 20.6
        val c2 = 107.7 * 107.7
        val c3 = 737.9 * 737.9
        val c4 = 12194.0 * 12194.0
        return DoubleArray(numBins) { k ->
            if (k == 0) 0.0
            else {
                val f = k * sampleRateHz / fftSize
                val f2 = f * f
                val f4 = f2 * f2
                val num = c4 * f4
                val den = (f2 + c1) * sqrt((f2 + c2) * (f2 + c3)) * (f2 + c4)
                val ra = (num / den) / 0.7943414
                ra * ra
            }
        }
    }

    private fun safeRelease(v: Visualizer) {
        try {
            v.release()
        } catch (e: Exception) {
            // ігноруємо
        }
    }
}