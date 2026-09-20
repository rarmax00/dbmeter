package com.example.dbmeter.audio

interface AudioLevelSource {
    // 0.0 (тиша) .. 1.0 (максимальна гучність пристрою)
    fun currentVolumeFraction(): Float
    fun currentOutputType(): OutputType
}

enum class OutputType { WIRED, BLUETOOTH, SPEAKER, UNKNOWN }