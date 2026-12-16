package com.example.dbmeter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.example.dbmeter.audio.*
import com.example.dbmeter.i18n.*
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.roundToInt

private const val LevelWindowSeconds = 10
private const val LevelUpdateEverySeconds = 3
private const val LevelIdleGraceSeconds = 5
private const val LevelHysteresisDb = 1f

private data class DayBar(val label: String, val percent: Double, val isToday: Boolean)

private fun formatDuration(s: Strings, totalMinutes: Double): String {
    val m = totalMinutes.toInt()
    if (m >= 100 * 60) return "${s.hoursLabel(100)}+"
    // Від години — кроком 5 хвилин, щоб текст не "мерехтів"
    val rounded = if (m >= 60) (m + 2) / 5 * 5 else m
    val h = rounded / 60
    val mm = rounded % 60
    return when {
        h == 0 -> s.minutesLabel(mm)
        mm == 0 -> s.hoursLabel(h)
        else -> "${s.hoursLabel(h)} ${s.minutesLabel(mm)}"
    }
}

/**
 * Стабільний "недавній середній рівень" для прогнозу часу до вичерпання норми:
 * енергетичне середнє за останні 10 с, оновлюється раз на 3 с, з гістерезисом 1 дБ.
 * Енергетичне — бо норма слуху теж рахується за енергією. Коротке вікно — щоб прогноз
 * швидко реагував на зміну гучності, а не "пам'ятав" гучний початок сесії.
 * Короткі збої сигналу (до 5 с) значення не стирають; після довшої паузи починаємо заново.
 */
@Composable
private fun rememberStableLevel(currentDb: Float, isListening: Boolean): Float? {
    val latestDb by rememberUpdatedState(currentDb)
    val latestListening by rememberUpdatedState(isListening)
    var stable by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(Unit) {
        val weights = ArrayDeque<Double>()
        var sinceUpdate = 0
        var idle = 0
        while (true) {
            delay(1000)
            if (!latestListening || latestDb <= 0f) {
                idle++
                if (idle >= LevelIdleGraceSeconds) {
                    weights.clear()
                    sinceUpdate = 0
                    stable = null
                }
                continue
            }
            idle = 0
            weights.addLast(SafeListening.doseWeightPerSecond(latestDb))
            while (weights.size > LevelWindowSeconds) weights.removeFirst()
            sinceUpdate++
            if (weights.size >= LevelUpdateEverySeconds &&
                (stable == null || sinceUpdate >= LevelUpdateEverySeconds)
            ) {
                sinceUpdate = 0
                val level = (SafeListening.REFERENCE_DB + 10.0 * log10(weights.average())).toFloat()
                val previous = stable
                if (previous == null || abs(level - previous) >= LevelHysteresisDb) stable = level
            }
        }
    }
    return stable
}

private fun percentLabel(percent: Double): String? = when {
    percent <= 0.0 -> null
    percent < 1.0 -> "<1%"
    else -> "${percent.roundToInt()}%"
}

@Composable
private fun DayBarView(bar: DayBar, scale: Double, color: Color, modifier: Modifier = Modifier) {
    val fraction by animateFloatAsState(
        targetValue = (bar.percent / scale).coerceIn(0.0, 1.0).toFloat(),
        animationSpec = tween(650)
    )
    val label = percentLabel(bar.percent)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (bar.isToday) color else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                modifier = Modifier
                    .background(
                        color.copy(alpha = if (bar.isToday) 0.18f else 0.10f),
                        RoundedCornerShape(50)
                    )
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            )
            Spacer(Modifier.height(4.dp))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth(0.62f)
                .height(maxOf(3.dp, 72.dp * fraction))
                .background(
                    if (bar.isToday) color else color.copy(alpha = 0.45f),
                    RoundedCornerShape(6.dp)
                )
        )
        Spacer(Modifier.height(4.dp))
        Text(
            bar.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (bar.isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (bar.isToday) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
@Composable
internal fun DoseCard(
    weeklyDoseSeconds: Double,
    todayDoseSeconds: Double,
    pastDays: List<DatedExposure>,
    currentDb: Float,
    isListening: Boolean,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, animationSpec = tween(250))

    val stableLevel = rememberStableLevel(currentDb, isListening)

    val weeklyPercent = SafeListening.percentOfWeekly(weeklyDoseSeconds)
    val todayPercent = SafeListening.percentOfWeekly(todayDoseSeconds)
    val color by animateColorAsState(targetValue = doseGradientColor(weeklyPercent), animationSpec = tween(500))
    val barFraction by animateFloatAsState(
        targetValue = (weeklyPercent / 100.0).coerceIn(0.0, 1.0).toFloat(),
        animationSpec = tween(700)
    )

    val statusLine = when {
        weeklyPercent >= 100.0 -> s.doseExceeded
        weeklyPercent >= 80.0 -> s.doseNearLimit
        weeklyDoseSeconds <= 0.0 -> s.doseNoData
        else -> s.doseTodayLine(todayPercent.roundToInt())
    }

    AppCard(modifier = modifier) {
        Column(modifier = Modifier.padding(Dimens.cardPadding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconBadge("🛡️", color)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        s.doseTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        statusLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (weeklyPercent >= 80.0) color else scheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    "${weeklyPercent.roundToInt()}%",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                Spacer(Modifier.width(6.dp))
                Text("▾", modifier = Modifier.rotate(rotation), color = scheme.onSurfaceVariant)
            }

            Spacer(Modifier.height(14.dp))
            val trackColor = scheme.onSurface.copy(alpha = 0.08f)
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .drawBehind {
                        val radius = CornerRadius(size.height / 2f, size.height / 2f)
                        drawRoundRect(color = trackColor, cornerRadius = radius)
                        if (barFraction > 0f) {
                            drawRoundRect(
                                color = color,
                                size = Size(size.width * barFraction, size.height),
                                cornerRadius = radius
                            )
                        }
                    }
            )

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    Spacer(Modifier.height(14.dp))

                    val level = stableLevel
                    if (level != null) {
                        val remaining =
                            (SafeListening.WEEKLY_ALLOWANCE_SECONDS - weeklyDoseSeconds).coerceAtLeast(0.0)
                        if (remaining > 0.0) {
                            val shownDb = level.roundToInt()
                            val minutes =
                                remaining / SafeListening.doseWeightPerSecond(shownDb.toFloat()) / 60.0
                            InfoBanner(
                                "⏳",
                                s.doseLeft(shownDb, formatDuration(s, minutes)),
                                scheme.primary
                            )
                            Spacer(Modifier.height(14.dp))
                        }
                    }

                    val bars = buildList {
                        pastDays.forEach {
                            add(
                                DayBar(
                                    it.date.takeLast(2),
                                    SafeListening.percentOfWeekly(it.exposure.doseSeconds),
                                    false
                                )
                            )
                        }
                        add(DayBar(s.doseTodayShort, todayPercent, true))
                    }
                    val scale = maxOf(10.0, bars.maxOf { it.percent })

                    Row(
                        modifier = Modifier.fillMaxWidth().height(124.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        bars.forEach { bar ->
                            DayBarView(
                                bar = bar,
                                scale = scale,
                                color = scheme.primary,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Text(
                        s.doseChartCaption,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        s.doseExplain,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}