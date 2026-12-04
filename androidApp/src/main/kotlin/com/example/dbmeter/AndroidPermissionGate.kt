package com.example.dbmeter

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.dbmeter.permissions.AppPermission
import com.example.dbmeter.permissions.PermissionGate
import com.example.dbmeter.permissions.PermissionState

class AndroidPermissionGate(
    private val activity: ComponentActivity,
    private val launcher: ActivityResultLauncher<Array<String>>
) : PermissionGate {
    private val prefs = activity.getSharedPreferences("dbmeter_permissions", Context.MODE_PRIVATE)

    private fun asked(permission: String): Boolean = prefs.getBoolean("asked_$permission", false)

    private fun markAsked(permission: String) {
        prefs.edit().putBoolean("asked_$permission", true).apply()
    }

    /**
     * Запит ще можна показати, якщо ми його ще не робили, або якщо система радить пояснити
     * (користувач відмовив один раз). Після другої відмови система мовчить — лишаються налаштування.
     */
    private fun canAsk(permission: String): Boolean =
        !asked(permission) || activity.shouldShowRequestPermissionRationale(permission)

    private fun runtimeState(kind: AppPermission, permission: String): PermissionState {
        val granted = ContextCompat.checkSelfPermission(activity, permission) ==
                PackageManager.PERMISSION_GRANTED
        if (granted) return PermissionState(kind, granted = true, permanentlyDenied = false)
        return PermissionState(kind, granted = false, permanentlyDenied = !canAsk(permission))
    }

    private fun notificationsState(): PermissionState {
        if (NotificationManagerCompat.from(activity).areNotificationsEnabled()) {
            return PermissionState(AppPermission.NOTIFICATIONS, granted = true, permanentlyDenied = false)
        }
        // До Android 13 дозволу на сповіщення не запитують — лише налаштування системи
        val askable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                canAsk(Manifest.permission.POST_NOTIFICATIONS)
        return PermissionState(AppPermission.NOTIFICATIONS, granted = false, permanentlyDenied = !askable)
    }

    override fun states(): List<PermissionState> {
        val list = mutableListOf(runtimeState(AppPermission.MICROPHONE, Manifest.permission.RECORD_AUDIO))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            list += runtimeState(AppPermission.BLUETOOTH, Manifest.permission.BLUETOOTH_CONNECT)
        }
        list += notificationsState()
        return list
    }

    private fun manifestName(permission: AppPermission): String? = when (permission) {
        AppPermission.MICROPHONE -> Manifest.permission.RECORD_AUDIO
        AppPermission.BLUETOOTH ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Manifest.permission.BLUETOOTH_CONNECT else null
        AppPermission.NOTIFICATIONS ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) Manifest.permission.POST_NOTIFICATIONS else null
    }

    override fun requestMissing() {
        val missing = states().filter { !it.granted }
        if (missing.isEmpty()) return

        val names = missing
            .filter { !it.permanentlyDenied }
            .mapNotNull { manifestName(it.permission) }

        if (names.isEmpty()) {
            openAppSettings()
            return
        }
        names.forEach { markAsked(it) }
        launcher.launch(names.toTypedArray())
    }

    override fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", activity.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            activity.startActivity(intent)
        } catch (e: Exception) {
            // немає застосунку налаштувань — нічого не робимо
        }
    }
}