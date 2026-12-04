package com.example.dbmeter

import android.os.SystemClock

/**
 * Чи відкритий застосунок зараз і коли востаннє був активний.
 * Лічильник замість прапорця: при перестворенні екрана старий може повідомити "приховано"
 * вже після того, як новий повідомив "видимо" — прапорець тоді помилково показав би "закрито".
 */
object AppVisibility {
    private var startedActivities = 0

    @Volatile
    var visible: Boolean = false
        private set

    @Volatile
    var lastActiveAt: Long = SystemClock.elapsedRealtime()
        private set

    fun markVisible() {
        synchronized(this) {
            startedActivities++
            visible = true
            lastActiveAt = SystemClock.elapsedRealtime()
        }
    }

    fun markHidden() {
        synchronized(this) {
            if (startedActivities > 0) startedActivities--
            if (startedActivities == 0) {
                visible = false
                lastActiveAt = SystemClock.elapsedRealtime()
            }
        }
    }
}