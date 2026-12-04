package com.example.dbmeter.permissions

class BackgroundInterruption(val from: String, val to: String, val minutes: Int)

/** Те, що залежить від системи: обмеження батареї, стан фонового обліку та його збої. */
interface BackgroundAccess {
    /** true = обмежень батареї немає; null = на цій платформі не застосовується */
    fun isUnrestricted(): Boolean?

    /** true = сервіс фонового обліку працює зараз; null = не застосовується */
    fun isMeasuringInBackground(): Boolean?

    /** Остання зафіксована перерва у вимірюванні (сервіс зупиняла система або спав процесор) */
    fun lastInterruption(): BackgroundInterruption? = null

    /** Причина, з якої сервіс не зміг стартувати */
    fun lastError(): String? = null

    fun openBatterySettings()
}

object NoBackgroundAccess : BackgroundAccess {
    override fun isUnrestricted(): Boolean? = null
    override fun isMeasuringInBackground(): Boolean? = null
    override fun openBatterySettings() {}
}