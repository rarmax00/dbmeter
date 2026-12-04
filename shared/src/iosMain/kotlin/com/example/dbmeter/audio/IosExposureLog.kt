package com.example.dbmeter.audio

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSUserDefaults

class IosExposureLog : ExposureLog {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val json = Json { ignoreUnknownKeys = true }

    private fun todayDateKey(): String {
        val formatter = NSDateFormatter()
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter.stringFromDate(NSDate())
    }

    override fun loadToday(): DailyExposure {
        val storedKey = defaults.stringForKey(KEY_DATE)
        if (storedKey != todayDateKey()) return DailyExposure()
        val raw = defaults.stringForKey(KEY_DATA) ?: return DailyExposure()
        return try { json.decodeFromString(raw) } catch (e: Exception) { DailyExposure() }
    }

    override fun saveToday(exposure: DailyExposure) {
        defaults.setObject(todayDateKey(), KEY_DATE)
        defaults.setObject(json.encodeToString(exposure), KEY_DATA)
    }

    companion object {
        private const val KEY_DATE = "exposure_date"
        private const val KEY_DATA = "exposure_data_json"
    }
}