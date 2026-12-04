package com.example.dbmeter.audio

import android.content.Context

object NotificationIcons {
    /** Іконка статус-бару за ім'ям ресурсу; якщо не знайдена — запасна системна. */
    fun statusIcon(context: Context, fallback: Int): Int {
        val id = context.resources.getIdentifier("ic_stat_dbmeter", "drawable", context.packageName)
        return if (id != 0) id else fallback
    }
}