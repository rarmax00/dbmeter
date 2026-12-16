package com.example.dbmeter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dbmeter.audio.*
import com.example.dbmeter.i18n.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val GaugeStartAngle = 135f
private const val GaugeSweep = 270f

private fun zoneLabel(s: Strings, db: Float): String = when {
    db < 65f -> s.zoneLow
    db < 80f -> s.zoneModerate
    db < 90f -> s.zoneHigh
    else -> s.zoneVeryHigh
}

private fun outputIcon(type: OutputType): String = when (type) {
    OutputType.WIRED_ANALOG -> "🎧"
    OutputType.WIRED_USB -> "🔌"
    OutputType.BLUETOOTH -> "📶"
    else -> "🔈"
}

@Composable
private fun LevelGauge(
    fractionState: State<Float>,
    peakState: State<Float>,
    levelNeutralState: State<Float>,
    peakNeutralState: State<Float>,
    showLevel: Boolean,
    showPeak: Boolean,
    trackColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val stroke = size.minDimension * 0.075f
                    val inset = stroke / 2f + size.minDimension * 0.04f
                    val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                    val topLeft = Offset(inset, inset)
                    val radius = arcSize.width / 2f
                    val trackStroke = Stroke(width = stroke, cap = StrokeCap.Round)
                    val halfPeak = stroke * 0.75f
                    val peakStrokeWidth = stroke * 0.32f

                    onDrawBehind {
                        val fraction = fractionState.value
                        val peakFraction = peakState.value
                        val animatedLevelDb = GaugeMath.MIN_DB + fraction * (GaugeMath.MAX_DB - GaugeMath.MIN_DB)
                        val animatedPeakDb = GaugeMath.MIN_DB + peakFraction * (GaugeMath.MAX_DB - GaugeMath.MIN_DB)
                        val zoneColor = lerp(levelColor(animatedLevelDb), Palette.Neutral, levelNeutralState.value)
                        val peakColor = lerp(levelColor(animatedPeakDb), Palette.Neutral, peakNeutralState.value)

                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(zoneColor.copy(alpha = 0.16f), Color.Transparent),
                                center = center,
                                radius = size.minDimension / 2f
                            ),
                            radius = size.minDimension / 2f,
                            center = center
                        )

                        drawArc(
                            color = trackColor,
                            startAngle = GaugeStartAngle,
                            sweepAngle = GaugeSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = trackStroke
                        )

                        if (showLevel) {
                            drawArc(
                                color = zoneColor,
                                startAngle = GaugeStartAngle,
                                sweepAngle = GaugeMath.visibleSweepDegrees(fraction, GaugeSweep, stroke, radius),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = trackStroke
                            )
                        }

                        if (showPeak) {
                            val angle = (GaugeStartAngle + GaugeSweep * peakFraction) * (PI / 180.0)
                            val dx = cos(angle).toFloat()
                            val dy = sin(angle).toFloat()
                            drawLine(
                                color = peakColor,
                                start = Offset(center.x + (radius - halfPeak) * dx, center.y + (radius - halfPeak) * dy),
                                end = Offset(center.x + (radius + halfPeak) * dx, center.y + (radius + halfPeak) * dy),
                                strokeWidth = peakStrokeWidth,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally, content = content)
    }
}

@Composable
private fun StatusPill(text: String, color: Color) {
    Row(
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (unit.isNotEmpty()) {
                Spacer(Modifier.width(3.dp))
                Text(
                    unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(36.dp)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun MeterScreen(
    isActive: Boolean,
    hasNumber: Boolean,
    signalState: SignalState,
    volumeFraction: Float,
    volumeAttenuationDb: Float,
    outputType: OutputType,
    deviceName: String?,
    signalLevelDb: Float?,
    signalStatus: String,
    matchedProfile: HeadphoneProfile?,
    currentDb: Float,
    averageDb: Float,
    peakDb: Float,
    elapsedSeconds: Int,
    todayExposure: DailyExposure,
    weeklyDoseSeconds: Double,
    pastDays: List<DatedExposure>,
    profiles: List<HeadphoneProfile>,
    selectedWiredProfileId: String?,
    onSelectWiredProfile: (String?) -> Unit,
    onSetDeviceMapping: (String?) -> Unit,
    onOpenManage: () -> Unit
) {
    val s = LocalStrings.current
    val scheme = MaterialTheme.colorScheme

    val showNumber = isActive && hasNumber

    val levelFraction = if (showNumber) GaugeMath.fraction(currentDb) else 0f
    val gaugeFractionState = animateFloatAsState(
        targetValue = levelFraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    )
    val peakTarget = GaugeMath.fraction(peakDb)
    val gaugePeakState = animateFloatAsState(
        targetValue = peakTarget,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow)
    )
    val levelNeutralState = animateFloatAsState(
        targetValue = if (showNumber) 0f else 1f,
        animationSpec = tween(400)
    )
    val peakNeutralState = animateFloatAsState(
        targetValue = if (showNumber && peakDb > 0f) 0f else 1f,
        animationSpec = tween(400)
    )
    val zone by animateColorAsState(
        targetValue = if (showNumber) levelColor(currentDb) else Palette.Neutral,
        animationSpec = tween(300)
    )


    var showDetails by remember { mutableStateOf(false) }

    val confidenceText = if (matchedProfile == null) {
        s.confidenceNoProfile
    } else when (matchedProfile.connectionType) {
        ProfileConnectionType.WIRED_3_5MM -> s.confidenceAnalog
        ProfileConnectionType.USB_C -> s.confidenceUsb
        ProfileConnectionType.BLUETOOTH -> s.confidenceBluetooth
    }

    val pillText = when {
        !isActive -> s.noAudioPlaying
        !hasNumber -> s.measuring
        else -> zoneLabel(s, currentDb)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.screenPadding)
            .padding(top = 8.dp, bottom = 28.dp)
    ) {
        Reveal(0) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Spacer(Modifier.height(4.dp))
                LevelGauge(
                    fractionState = gaugeFractionState,
                    peakState = gaugePeakState,
                    levelNeutralState = levelNeutralState,
                    peakNeutralState = peakNeutralState,
                    showLevel = showNumber,
                    showPeak = showNumber && peakDb > 0f,
                    trackColor = scheme.onSurface.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth(0.74f).widthIn(max = 300.dp).aspectRatio(1f)
                ) {
                    Text(
                        when {
                            !isActive -> "—"
                            !hasNumber -> "…"
                            else -> "${currentDb.toInt()}"
                        },
                        fontSize = 64.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    if (showNumber) {
                        Text(
                            s.dbSplEstimate,
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                StatusPill(pillText, zone)
                Spacer(Modifier.height(8.dp))
                Text(
                    confidenceText,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }

        AnimatedVisibility(visible = isActive && hasNumber && signalState == SignalState.UNAVAILABLE) {
            Column {
                Spacer(Modifier.height(14.dp))
                InfoBanner("⚠", s.noLiveSignalWarning, Palette.Orange)
            }
        }

        Spacer(Modifier.height(20.dp))
        Reveal(1) {
            AppCard {
                val hours = elapsedSeconds / 3600
                val minutes = (elapsedSeconds % 3600) / 60
                val seconds = elapsedSeconds % 60
                val formattedTime = if (hours > 0) {
                    "$hours:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
                } else {
                    "$minutes:${seconds.toString().padStart(2, '0')}"
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatTile(
                        s.average,
                        if (averageDb > 0f) "${averageDb.toInt()}" else "—",
                        s.unitDb,
                        Modifier.weight(1f)
                    )
                    StatDivider()
                    StatTile(
                        s.peak,
                        if (peakDb > 0f) "${peakDb.toInt()}" else "—",
                        s.unitDb,
                        Modifier.weight(1f)
                    )
                    StatDivider()
                    StatTile(
                        s.timeLabel,
                        formattedTime,
                        "",
                        Modifier.weight(1f)
                    )
                }

                Text(
                    s.todaySummary(
                        todayExposure.peakDb.toInt(),
                        todayExposure.averageDb.toInt(),
                        (todayExposure.listeningSeconds / 60).toInt()
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 14.dp)
                )
            }
        }

        Spacer(Modifier.height(Dimens.screenPadding))
        Reveal(2) {
            DoseCard(
                weeklyDoseSeconds = weeklyDoseSeconds,
                todayDoseSeconds = todayExposure.doseSeconds,
                pastDays = pastDays,
                currentDb = if (showNumber) currentDb.toInt().toFloat() else 0f,
                isListening = showNumber
            )
        }

        if (outputType == OutputType.WIRED_ANALOG ||
            outputType == OutputType.WIRED_USB ||
            outputType == OutputType.BLUETOOTH
        ) {
            Spacer(Modifier.height(Dimens.screenPadding))
            Reveal(3) {
                AppCard {
                    Column(modifier = Modifier.padding(Dimens.cardPadding)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(outputIcon(outputType), scheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    if (outputType == OutputType.WIRED_ANALOG) s.whichWired else s.whichHeadphones,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    if (outputType == OutputType.WIRED_ANALOG) s.analogNoName
                                    else if (deviceName != null) s.detectedAs(deviceName)
                                    else s.noDeviceName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (outputType == OutputType.WIRED_ANALOG) {
                                AppChip(
                                    selected = selectedWiredProfileId == null,
                                    onClick = { onSelectWiredProfile(null) },
                                    label = s.generic
                                )
                                profiles
                                    .filter { it.connectionType == ProfileConnectionType.WIRED_3_5MM }
                                    .forEach { profile ->
                                        AppChip(
                                            selected = selectedWiredProfileId == profile.id,
                                            onClick = { onSelectWiredProfile(profile.id) },
                                            label = profile.name
                                        )
                                    }
                            } else {
                                val relevantType = if (outputType == OutputType.BLUETOOTH)
                                    ProfileConnectionType.BLUETOOTH else ProfileConnectionType.USB_C
                                AppChip(
                                    selected = matchedProfile == null,
                                    onClick = { onSetDeviceMapping(null) },
                                    label = s.auto
                                )
                                profiles
                                    .filter { it.connectionType == relevantType }
                                    .forEach { profile ->
                                        AppChip(
                                            selected = matchedProfile?.id == profile.id,
                                            onClick = { onSetDeviceMapping(profile.id) },
                                            label = profile.name
                                        )
                                    }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Reveal(4) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { showDetails = !showDetails }) {
                    Text(
                        if (showDetails) s.hideDetails else s.showDetails,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                AnimatedVisibility(
                    visible = showDetails,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column {
                        AppCard {
                            Column(
                                modifier = Modifier.padding(Dimens.cardPadding),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DetailLine(s.detailOutput, s.outputLabel(outputType))
                                DetailLine(
                                    s.detailVolume,
                                    "${(volumeFraction * 100).toInt()}% (${(-volumeAttenuationDb).toInt()} ${s.unitDb} ${s.belowMax})"
                                )
                                DetailLine(s.detailDetected, deviceName ?: s.notRecognized)
                                DetailLine(
                                    s.detailSignal,
                                    signalLevelDb?.let { "${it.toInt()} dBFS" } ?: s.notAvailable
                                )
                                DetailLine(s.detailSignalStatus, signalStatus)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                FilledTonalButton(
                    onClick = onOpenManage,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("🎧  ${s.manageHeadphones}", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}