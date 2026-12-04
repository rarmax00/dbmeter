package com.example.dbmeter

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // На iOS системного «назад» немає — працює стрілка ← у верхній панелі
}