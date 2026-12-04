package com.example.dbmeter

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

private class ColorStop(val at: Float, val color: Color)

private fun gradientColor(value: Float, stops: List<ColorStop>): Color {
    if (value <= stops.first().at) return stops.first().color
    if (value >= stops.last().at) return stops.last().color
    for (i in 0 until stops.lastIndex) {
        val from = stops[i]
        val to = stops[i + 1]
        if (value <= to.at) {
            val t = (value - from.at) / (to.at - from.at)
            return lerp(from.color, to.color, t) // змішування в перцептивному просторі (Oklab)
        }
    }
    return stops.last().color
}

private val LevelStops = listOf(
    ColorStop(40f, Color(0xFF2FBF71)),  // зелений
    ColorStop(58f, Color(0xFF7ED957)),  // світло-зелений
    ColorStop(70f, Color(0xFFF2D21E)),  // жовтий
    ColorStop(80f, Color(0xFFF2B01E)),  // бурштиновий
    ColorStop(88f, Color(0xFFF2813A)),  // помаранчевий
    ColorStop(96f, Color(0xFFEB4D4B)),  // червоний
    ColorStop(110f, Color(0xFFC2185B))  // малиновий
)

private val DoseStops = listOf(
    ColorStop(0f, Color(0xFF2FBF71)),
    ColorStop(40f, Color(0xFF7ED957)),
    ColorStop(65f, Color(0xFFF2D21E)),
    ColorStop(80f, Color(0xFFF2B01E)),
    ColorStop(90f, Color(0xFFF2813A)),
    ColorStop(100f, Color(0xFFEB4D4B))
)

/** Безперервний колір за рівнем у дБ. */
internal fun levelColor(db: Float): Color = gradientColor(db, LevelStops)

/** Безперервний колір за відсотком тижневої норми. */
internal fun doseGradientColor(percent: Double): Color = gradientColor(percent.toFloat(), DoseStops)