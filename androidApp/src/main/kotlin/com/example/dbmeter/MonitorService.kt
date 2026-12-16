package com.example.dbmeter

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.dbmeter.audio.*
import com.example.dbmeter.i18n.*
import com.example.dbmeter.settings.*
import kotlinx.coroutines.*
import java.util.Locale

private data class Estimate(
    val active: Boolean,
    val outputType: OutputType,
    val title: String?,
    val db: Float? = null,
    val state: SignalState = SignalState.MEASURING
)

private data class Rendered(val title: String, val text: String, val full: Boolean)

/**
 * Сервіс фонового вимірювання. Працює постійно, поки ввімкнено "Вимірювати у фоні".
 * Режим сповіщення змінює лише його вигляд: з рівнем чи мінімальне.
 * Поки звук грає, тримає wake lock — інакше при вимкненому екрані процесор засинає, і облік стоїть.
 */
class MonitorService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    @Volatile
    private var running = false
    private var lastRendered: Rendered? = null
    private var lastTickAt = 0L
    private var wakeLock: PowerManager.WakeLock? = null
    private var wakeLockAcquiredAt = 0L

    private lateinit var audioLevelSource: AndroidAudioLevelSource
    private lateinit var profileStorage: AndroidProfileStorage
    private lateinit var settingsStorage: AndroidSettingsStorage
    private lateinit var exposureLog: AndroidExposureLog
    private lateinit var health: BackgroundHealth

    override fun onCreate() {
        super.onCreate()
        audioLevelSource = AndroidAudioLevelSource(applicationContext)
        profileStorage = AndroidProfileStorage(applicationContext)
        settingsStorage = AndroidSettingsStorage(applicationContext)
        exposureLog = AndroidExposureLog(applicationContext)
        health = BackgroundHealth(applicationContext)
        createChannelsIfNeeded()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            // "Stop" у сповіщенні = вимкнути фонове вимірювання
            settingsStorage.save(settingsStorage.load().copy(backgroundMeasurement = false))
            shutDown()
            return START_NOT_STICKY
        }
        if (!startForegroundSafely()) {
            shutDown()
            return START_NOT_STICKY
        }
        if (monitorJob?.isActive != true) startMonitoringLoop()
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        if (settingsStorage.load().backgroundMeasurement && monitorJob?.isActive != true) {
            startMonitoringLoop()
        }
        super.onTaskRemoved(rootIntent)
    }


    private fun startForegroundSafely(): Boolean = try {
        val settings = settingsStorage.load()
        val rendered = lastRendered ?: render(null, settings)
        lastRendered = rendered
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, buildNotification(rendered, strings(settings)), type)
        true
    } catch (e: Exception) {
        // Причина видна в налаштуваннях (секція "Фон")
        health.setError("${e.javaClass.simpleName}: ${e.message}")
        false
    }

    private fun startMonitoringLoop() {
        running = true
        isRunning = true
        audioLevelSource.start()
        health.onServiceStarted(System.currentTimeMillis())
        lastTickAt = SystemClock.elapsedRealtime()
        monitorJob = scope.launch {
            while (isActive && running) {
                var pauseMs = 1000L
                try {
                    val nowElapsed = SystemClock.elapsedRealtime()
                    health.onTick(System.currentTimeMillis(), nowElapsed - lastTickAt)
                    lastTickAt = nowElapsed

                    if (!settingsStorage.load().backgroundMeasurement || !hasRequiredPermission(this@MonitorService)) {
                        shutDown()
                        break
                    }
                    val estimate = computeEstimate()
                    if (estimate.active) {
                        holdWakeLock(true) // тримаємо CPU активним лише поки грає звук
                        exposureLog.recordSecond(estimate.db)
                    } else {
                        holdWakeLock(false) // у тиші відпускаємо WakeLock, щоб не садити батарею
                        exposureLog.markIdle()
                        pauseMs = 3000L
                    }

                    if (running) updateNotification(estimate)
                } catch (e: Exception) {
                    // одна невдала ітерація не зупиняє цикл
                }
                delay(pauseMs)
            }
        }
    }

    /** Тримаємо процесор прокинутим лише поки звук грає; із таймаутом на випадок збою. */
    private fun holdWakeLock(hold: Boolean) {
        try {
            var lock = wakeLock
            if (lock == null) {
                val pm = getSystemService(PowerManager::class.java) ?: return
                lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dbmeter:measuring")
                lock.setReferenceCounted(false)
                wakeLock = lock
            }
            val now = SystemClock.elapsedRealtime()
            if (hold) {
                if (!lock.isHeld || now - wakeLockAcquiredAt > WAKE_LOCK_REFRESH_MS) {
                    lock.acquire(WAKE_LOCK_TIMEOUT_MS)
                    wakeLockAcquiredAt = now
                }
            } else if (lock.isHeld) {
                lock.release()
            }
        } catch (e: Exception) {
            // не вдалось узяти wake lock — вимірювання працює далі, просто без нього
        }
    }

    private var cachedProfiles: List<HeadphoneProfile> = emptyList()
    private var cachedMapping: Map<String, String> = emptyMap()
    private var cachedWiredId: String? = null
    private var profilesLoadedAt = 0L

    private fun computeEstimate(): Estimate {
        val now = SystemClock.elapsedRealtime()
        if (now - profilesLoadedAt > 5000L) {
            cachedProfiles = profileStorage.loadProfiles()
            cachedMapping = profileStorage.loadDeviceMapping()
            cachedWiredId = profileStorage.loadLastWiredProfileId()
            profilesLoadedAt = now
        }
        val outputType = audioLevelSource.currentOutputType()
        val deviceName = audioLevelSource.currentDeviceName()
        val matched = matchProfileForOutput(
            outputType,
            cachedProfiles,
            cachedMapping,
            deviceName,
            cachedWiredId
        )
        val title = matched?.name ?: deviceName

        if (!audioLevelSource.isAudioActive()) {
            return Estimate(active = false, outputType = outputType, title = title)
        }

        val attenuation = audioLevelSource.currentVolumeAttenuationDb()
        val reading = audioLevelSource.currentSignal()
        val db = DbEstimator.estimateDb(
            attenuation,
            matched,
            reading.rmsDbFs,
            audioLevelSource.currentSourceGainDb()
        )

        return Estimate(
            active = true,
            outputType = outputType,
            title = title,
            db = db,
            state = reading.state
        )
    }

    private fun strings(settings: AppSettings): Strings = when (settings.language) {
        AppLanguage.UKRAINIAN -> UkrainianStrings
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.SYSTEM ->
            if (Locale.getDefault().language == "uk") UkrainianStrings else EnglishStrings
    }

    /** Чи показувати в сповіщенні рівень, чи лише мінімальний статус. */
    private fun showLevel(settings: AppSettings): Boolean = when (settings.notificationMode) {
        NotificationMode.PERSISTENT -> true
        NotificationMode.OFF -> false
        NotificationMode.TIMED ->
            AppVisibility.visible ||
                    SystemClock.elapsedRealtime() - AppVisibility.lastActiveAt <
                    settings.timedDurationMinutes * 60_000L
    }

    private fun render(estimate: Estimate?, settings: AppSettings): Rendered {
        val s = strings(settings)
        if (!showLevel(settings)) return Rendered(s.appName, s.bgMeasuringText, full = false)

        val db = estimate?.db
        val title = estimate?.title
            ?: estimate?.outputType?.let { s.outputLabel(it) }
            ?: s.appName
        val text = when {
            estimate == null -> "…"
            !estimate.active -> "—"
            db == null -> "…"
            estimate.state == SignalState.UNAVAILABLE -> "≈${db.toInt()} ${s.unitDb}"
            else -> "${db.toInt()} ${s.unitDb}"
        }
        return Rendered(title, text, full = true)
    }

    private fun statusIcon(): Int = R.drawable.ic_stat_dbmeter

    private fun buildNotification(rendered: Rendered, s: Strings): Notification {
        val stopIntent = Intent(this, MonitorService::class.java).apply { action = ACTION_STOP }
        val stopPendingIntent = PendingIntent.getService(
            this, 0, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            this, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, if (rendered.full) CHANNEL_ID else CHANNEL_MIN_ID)
            .setContentTitle(rendered.title)
            .setContentText(rendered.text)
            .setSmallIcon(statusIcon())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(if (rendered.full) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_MIN)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openPendingIntent)
            .addAction(0, s.notificationStop, stopPendingIntent)
            .build()
    }

    private fun updateNotification(estimate: Estimate) {
        if (!running) return
        val settings = settingsStorage.load()
        val rendered = render(estimate, settings)
        if (rendered == lastRendered) return // нічого не змінилось — не смикаємо сповіщення
        lastRendered = rendered
        getSystemService(NotificationManager::class.java)
            ?.notify(NOTIFICATION_ID, buildNotification(rendered, strings(settings)))
    }

    private fun createChannelsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Headphone level", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "Shows the current estimated headphone level" }
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_MIN_ID, "Background measuring", NotificationManager.IMPORTANCE_MIN)
                    .apply {
                        description = "Quiet notification shown while measuring in the background"
                        setShowBadge(false)
                    }
            )
        }
    }

    private fun stopForegroundCompat() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (e: Exception) {
            // сервіс міг уже не бути foreground
        }
    }

    private fun shutDown() {
        running = false
        isRunning = false
        monitorJob?.cancel()
        monitorJob = null
        holdWakeLock(false)
        audioLevelSource.stop()
        stopForegroundCompat()
        // Чисте завершення лише коли користувач сам вимкнув вимірювання
        if (!settingsStorage.load().backgroundMeasurement) health.onServiceStoppedCleanly()
        stopSelf()
    }

    override fun onDestroy() {
        running = false
        isRunning = false
        monitorJob?.cancel()
        holdWakeLock(false)
        audioLevelSource.stop()
        stopForegroundCompat()
        if (!settingsStorage.load().backgroundMeasurement) health.onServiceStoppedCleanly()
        getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "dbmeter_monitor"
        const val CHANNEL_MIN_ID = "dbmeter_monitor_min"
        const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.example.dbmeter.ACTION_STOP"
        private const val WAKE_LOCK_TIMEOUT_MS = 6 * 60_000L
        private const val WAKE_LOCK_REFRESH_MS = 4 * 60_000L

        /** true, поки сервіс справді працює (для статусу в налаштуваннях) */
        @Volatile
        var isRunning: Boolean = false
            private set

        fun hasRequiredPermission(context: Context): Boolean = RequiredPermissions.allGranted(context)

        /** Викликати лише коли застосунок видимий (onStart) — з фону Android не дозволяє. */
        fun start(context: Context) {
            if (!hasRequiredPermission(context)) return
            try {
                ContextCompat.startForegroundService(context, Intent(context, MonitorService::class.java))
            } catch (e: Exception) {
                BackgroundHealth(context).setError("${e.javaClass.simpleName}: ${e.message}")
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MonitorService::class.java))
        }
    }
}