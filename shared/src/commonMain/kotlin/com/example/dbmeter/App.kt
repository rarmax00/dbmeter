package com.example.dbmeter

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.dbmeter.audio.AudioLevelSource
import com.example.dbmeter.audio.DbEstimator

@Composable
fun App(audioLevelSource: AudioLevelSource) {
    MaterialTheme {
        var volumeFraction by remember { mutableStateOf(0f) }
        var outputType by remember { mutableStateOf("—") }
        var currentDb by remember { mutableStateOf(0f) }
        var peakDb by remember { mutableStateOf(0f) }
        var sumDb by remember { mutableStateOf(0f) }
        var samples by remember { mutableStateOf(0) }
        var elapsedSeconds by remember { mutableStateOf(0) }
        var calibrationOffset by remember { mutableStateOf(0f) }

        LaunchedEffect(Unit) {
            while (true) {
                volumeFraction = audioLevelSource.currentVolumeFraction()
                outputType = audioLevelSource.currentOutputType().name
                currentDb = DbEstimator.estimateDb(volumeFraction, calibrationOffset)

                if (peakDb == 0f || currentDb > peakDb) peakDb = currentDb
                sumDb += currentDb
                samples += 1
                elapsedSeconds += 1

                delay(1000)
            }
        }

        val averageDb = if (samples > 0) sumDb / samples else 0f
        val zoneColor = when {
            currentDb < 65f -> Color(0xFF4CAF50)
            currentDb < 80f -> Color(0xFFFFC107)
            currentDb < 90f -> Color(0xFFFF9800)
            else -> Color(0xFFF44336)
        }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(24.dp)
            ) {
                Text("Estimated headphone level", fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .background(zoneColor, shape = RoundedCornerShape(80.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${currentDb.toInt()}", fontSize = 48.sp, fontWeight = FontWeight.Bold)
                }
                Text("dB (estimate)", fontSize = 14.sp)
                Spacer(Modifier.height(24.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Average", fontSize = 12.sp)
                        Text("${averageDb.toInt()} dB", fontSize = 18.sp)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Peak", fontSize = 12.sp)
                        Text("${peakDb.toInt()} dB", fontSize = 18.sp)
                    }
                }

                Spacer(Modifier.height(16.dp))
                val minutes = elapsedSeconds / 60
                val seconds = elapsedSeconds % 60
                Text("Listening time: $minutes:${seconds.toString().padStart(2, '0')}")

                Spacer(Modifier.height(8.dp))
                Text("Output: $outputType")
                Text("Volume: ${(volumeFraction * 100).toInt()}%")

                Spacer(Modifier.height(24.dp))
                Text(
                    "Calibration: ${if (calibrationOffset >= 0) "+" else ""}${calibrationOffset.toInt()} dB",
                    fontSize = 12.sp
                )
                Slider(
                    value = calibrationOffset,
                    onValueChange = { calibrationOffset = it },
                    valueRange = -15f..15f,
                    modifier = Modifier.width(220.dp)
                )
                Text(
                    "Rough personal adjustment — not tied to any specific headphone model",
                    fontSize = 10.sp
                )
            }
        }
    }
}