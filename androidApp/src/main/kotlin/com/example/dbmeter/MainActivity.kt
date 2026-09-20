package com.example.dbmeter

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.dbmeter.audio.AndroidAudioLevelSource

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            App(audioLevelSource = AndroidAudioLevelSource(applicationContext))
        }
    }
}