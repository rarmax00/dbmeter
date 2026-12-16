package com.example.dbmeter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import com.example.dbmeter.audio.*
import com.example.dbmeter.settings.AndroidSettingsStorage

class MainActivity : ComponentActivity() {
    private lateinit var permissionLauncher: ActivityResultLauncher<Array<String>>
    private lateinit var permissionGate: AndroidPermissionGate

    private val settingsStorage by lazy { AndroidSettingsStorage(applicationContext) }
    private val audioLevelSource by lazy { AndroidAudioLevelSource(applicationContext) }
    private val profileStorage by lazy { AndroidProfileStorage(applicationContext) }
    private val referenceDatabase by lazy { AndroidReferenceHeadphoneDatabase(applicationContext) }
    private val exposureLog by lazy { AndroidExposureLog(applicationContext) }
    private val backgroundAccess by lazy { AndroidBackgroundAccess(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        permissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions()
        ) { syncMonitorService() }

        permissionGate = AndroidPermissionGate(this, permissionLauncher)
        syncMonitorService()

        setContent {

            App(
                audioLevelSource = audioLevelSource,
                profileStorage = profileStorage,
                referenceDatabase = referenceDatabase,
                exposureLog = exposureLog,
                settingsStorage = settingsStorage,
                appVersion = appVersionName(),
                onNotificationSettingsChanged = { _, _ -> syncMonitorService() },
                permissionGate = permissionGate,
                backgroundAccess = backgroundAccess
            )
        }
    }

    override fun onStart() {
        super.onStart()
        AppVisibility.markVisible()
        // Сервіс запускаємо, поки застосунок видимий — лише так Android дозволяє мікрофонний сервіс
        syncMonitorService()
    }

    override fun onStop() {
        super.onStop()
        // Сервіс не чіпаємо: він працює далі й рахує, поки застосунок закрито
        AppVisibility.markHidden()
    }

    private fun syncMonitorService() {
        if (settingsStorage.load().backgroundMeasurement) {
            // start() сам нічого не запускає, доки не надано всі потрібні дозволи
            MonitorService.start(applicationContext)
        } else {
            MonitorService.stop(applicationContext)
        }
    }

    @Suppress("DEPRECATION")
    private fun appVersionName(): String =
        try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
}