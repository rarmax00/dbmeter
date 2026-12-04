package com.example.dbmeter

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import com.example.dbmeter.audio.BackgroundHealth
import com.example.dbmeter.permissions.BackgroundAccess
import com.example.dbmeter.permissions.BackgroundInterruption
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AndroidBackgroundAccess(private val context: Context) : BackgroundAccess {
    private val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager

    override fun isUnrestricted(): Boolean? = try {
        powerManager.isIgnoringBatteryOptimizations(context.packageName)
    } catch (e: Exception) {
        null
    }

    override fun isMeasuringInBackground(): Boolean? = MonitorService.isRunning

    override fun lastInterruption(): BackgroundInterruption? {
        val interruption = BackgroundHealth(context).lastInterruption() ?: return null
        val format = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault())
        val minutes = ((interruption.toMillis - interruption.fromMillis) / 60_000L).toInt().coerceAtLeast(1)
        return BackgroundInterruption(
            from = format.format(Date(interruption.fromMillis)),
            to = format.format(Date(interruption.toMillis)),
            minutes = minutes
        )
    }

    override fun lastError(): String? = BackgroundHealth(context).lastError()

    override fun openBatterySettings() {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(direct)
        } catch (e: Exception) {
            try {
                context.startActivity(list)
            } catch (e2: Exception) {
                // у системі немає такого екрана — нічого не робимо
            }
        }
    }
}