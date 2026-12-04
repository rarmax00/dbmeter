package com.example.dbmeter

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/** Єдине місце, де визначено, що застосунку потрібно для роботи. */
object RequiredPermissions {
    fun allGranted(context: Context): Boolean {
        val microphone = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val bluetooth = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
                ContextCompat.checkSelfPermission(
                    context, Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED

        // Це ще й ловить випадок, коли сповіщення вимкнули в налаштуваннях системи
        val notifications = NotificationManagerCompat.from(context).areNotificationsEnabled()

        return microphone && bluetooth && notifications
    }
}