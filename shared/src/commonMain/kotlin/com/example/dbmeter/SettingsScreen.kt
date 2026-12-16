package com.example.dbmeter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.example.dbmeter.i18n.*
import com.example.dbmeter.permissions.BackgroundAccess
import com.example.dbmeter.permissions.BackgroundInterruption
import com.example.dbmeter.settings.*
import kotlin.math.roundToInt

private enum class ExpandedSection { NONE, THEME, LANGUAGE, SCALE, NOTIFICATION }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsScreen(
    settings: AppSettings,
    appVersion: String,
    backgroundAccess: BackgroundAccess,
    onSettingsChange: (AppSettings) -> Unit,
    onResetStatistics: () -> Unit
) {
    val s = LocalStrings.current
    val scheme = MaterialTheme.colorScheme
    var showResetDialog by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(ExpandedSection.NONE) }

    var unrestricted by remember { mutableStateOf<Boolean?>(null) }
    var measuringInBackground by remember { mutableStateOf<Boolean?>(null) }
    var interruption by remember { mutableStateOf<BackgroundInterruption?>(null) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshTrigger++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(backgroundAccess, refreshTrigger) {
        while (true) {
            val status = withContext(Dispatchers.Default) {
                listOf(
                    backgroundAccess.isUnrestricted(),
                    backgroundAccess.isMeasuringInBackground(),
                    backgroundAccess.lastInterruption(),
                    backgroundAccess.lastError()
                )
            }
            unrestricted = status[0] as Boolean?
            measuringInBackground = status[1] as Boolean?
            interruption = status[2] as BackgroundInterruption?
            lastError = status[3] as String?
            delay(3000)
        }
    }

    var dragStep by remember(settings.scaleStep) { mutableStateOf(settings.scaleStep.toFloat()) }
    val previewStep = dragStep.roundToInt().coerceIn(0, ScaleSteps.lastIndex)
    val previewPercent = (ScaleSteps[previewStep] * 100).roundToInt()

    fun toggle(section: ExpandedSection) {
        expanded = if (expanded == section) ExpandedSection.NONE else section
    }

    val backgroundStatus = when {
        !settings.backgroundMeasurement -> s.backgroundOff
        measuringInBackground == true -> s.backgroundRunning
        measuringInBackground == false -> s.backgroundNotRunning
        else -> s.backgroundMeasureHint
    }
    val backgroundStatusColor =
        if (settings.backgroundMeasurement && measuringInBackground == false) Palette.Orange
        else scheme.onSurfaceVariant

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.screenPadding, vertical = 8.dp)
        ) {
            Reveal(0) {
                Column {
                    SectionLabel(s.appearance)

                    SettingsAccordion(
                        icon = themeIcon(settings.themeMode),
                        tint = scheme.primary,
                        title = s.themeLabel,
                        valuePreview = themeLabel(s, settings.themeMode),
                        expanded = expanded == ExpandedSection.THEME,
                        onToggle = { toggle(ExpandedSection.THEME) }
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            SettingsOptionRow(
                                icon = themeIcon(mode),
                                label = themeLabel(s, mode),
                                selected = settings.themeMode == mode,
                                onClick = {
                                    onSettingsChange(settings.copy(themeMode = mode))
                                    expanded = ExpandedSection.NONE
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    SettingsAccordion(
                        icon = languageIcon(settings.language),
                        tint = scheme.tertiary,
                        title = s.languageLabel,
                        valuePreview = languageLabel(s, settings.language),
                        expanded = expanded == ExpandedSection.LANGUAGE,
                        onToggle = { toggle(ExpandedSection.LANGUAGE) }
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            SettingsOptionRow(
                                icon = languageIcon(lang),
                                label = languageLabel(s, lang),
                                selected = settings.language == lang,
                                onClick = {
                                    onSettingsChange(settings.copy(language = lang))
                                    expanded = ExpandedSection.NONE
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    SettingsAccordion(
                        icon = "🔍",
                        tint = scheme.secondary,
                        title = s.scaleLabel,
                        valuePreview = "$previewPercent%",
                        expanded = expanded == ExpandedSection.SCALE,
                        onToggle = { toggle(ExpandedSection.SCALE) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                            Slider(
                                value = dragStep,
                                onValueChange = { dragStep = it },
                                onValueChangeFinished = {
                                    onSettingsChange(
                                        settings.copy(
                                            scaleStep = dragStep.roundToInt().coerceIn(0, ScaleSteps.lastIndex)
                                        )
                                    )
                                },
                                valueRange = 0f..(ScaleSteps.size - 1).toFloat(),
                                steps = ScaleSteps.size - 2
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "${(ScaleSteps.first() * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                                Text(
                                    "${(ScaleSteps.last() * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                s.scaleHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Reveal(1) {
                Column {
                    SectionLabel(s.backgroundSection)
                    AppCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconBadge("📡", scheme.primary, size = 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    s.backgroundMeasureTitle,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    backgroundStatus,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = backgroundStatusColor
                                )
                                if (settings.backgroundMeasurement && measuringInBackground == false) {
                                    lastError?.let {
                                        Text(
                                            "${s.backgroundErrorLabel} $it",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Palette.Red
                                        )
                                    }
                                }
                                interruption?.let {
                                    Text(
                                        "${s.backgroundInterrupted} ${it.from} → ${it.to} (${s.minutesLabel(it.minutes)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = settings.backgroundMeasurement,
                                onCheckedChange = {
                                    onSettingsChange(settings.copy(backgroundMeasurement = it))
                                }
                            )
                        }
                    }

                    val unrestrictedNow = unrestricted
                    if (unrestrictedNow != null) {
                        Spacer(Modifier.height(10.dp))
                        AppCard {
                            Column(modifier = Modifier.padding(Dimens.cardPadding)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconBadge(
                                        if (unrestrictedNow) "🔋" else "⚠️",
                                        if (unrestrictedNow) Palette.Green else Palette.Orange,
                                        size = 38.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            s.batteryTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            if (unrestrictedNow) s.batteryUnrestricted else s.batteryRestricted,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (unrestrictedNow) scheme.onSurfaceVariant else Palette.Orange
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    s.batteryHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                                if (!unrestrictedNow) {
                                    Spacer(Modifier.height(10.dp))
                                    FilledTonalButton(
                                        onClick = { backgroundAccess.openBatterySettings() },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(s.batteryButton)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Reveal(2) {
                Column {
                    SectionLabel(s.notificationsSection)
                    SettingsAccordion(
                        icon = notificationIcon(settings.notificationMode),
                        tint = Palette.Orange,
                        title = s.notificationLabel,
                        valuePreview = notificationValuePreview(s, settings),
                        expanded = expanded == ExpandedSection.NOTIFICATION,
                        onToggle = { toggle(ExpandedSection.NOTIFICATION) }
                    ) {
                        SettingsOptionRow(
                            icon = "🔕",
                            label = s.notificationOff,
                            selected = settings.notificationMode == NotificationMode.OFF,
                            onClick = {
                                onSettingsChange(settings.copy(notificationMode = NotificationMode.OFF))
                                expanded = ExpandedSection.NONE
                            }
                        )
                        SettingsOptionRow(
                            icon = "🔔",
                            label = s.notificationPersistent,
                            selected = settings.notificationMode == NotificationMode.PERSISTENT,
                            onClick = {
                                onSettingsChange(settings.copy(notificationMode = NotificationMode.PERSISTENT))
                                expanded = ExpandedSection.NONE
                            }
                        )
                        TimedDurationOptionsMinutes.forEach { minutes ->
                            SettingsOptionRow(
                                icon = "⏱️",
                                label = "${s.notificationTimed}: ${s.minutesLabel(minutes)}",
                                selected = settings.notificationMode == NotificationMode.TIMED &&
                                        settings.timedDurationMinutes == minutes,
                                onClick = {
                                    onSettingsChange(
                                        settings.copy(
                                            notificationMode = NotificationMode.TIMED,
                                            timedDurationMinutes = minutes
                                        )
                                    )
                                    expanded = ExpandedSection.NONE
                                }
                            )
                        }
                    }
                    Text(
                        s.notificationHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 8.dp, end = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(22.dp))
            Reveal(3) {
                Column {
                    SectionLabel(s.dataSection)
                    AppCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showResetDialog = true }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconBadge("🔄", scheme.error, size = 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                s.resetStats,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = scheme.error
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            Reveal(4) {
                Column {
                    SectionLabel(s.aboutSection)
                    AppCard {
                        Row(modifier = Modifier.padding(Dimens.cardPadding)) {
                            IconBadge("ℹ️", scheme.primary, size = 38.dp)
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    s.accuracyTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    s.accuracyBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(28.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    s.appName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Text(
                    s.versionLabel(appVersion),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Developed by rarmax00",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant
                )
                Text(
                    "© 2026",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }

            Spacer(Modifier.height(16.dp))

        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(s.resetStatsTitle) },
            text = { Text(s.resetStatsMessage) },
            confirmButton = {
                TextButton(onClick = {
                    onResetStatistics()
                    showResetDialog = false
                }) { Text(s.reset, color = scheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text(s.cancel) }
            }
        )
    }
}

@Composable
private fun SettingsAccordion(
    icon: String,
    tint: Color,
    title: String,
    valuePreview: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    options: @Composable ColumnScope.() -> Unit
) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, animationSpec = tween(250))

    AppCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconBadge(icon, tint, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                valuePreview,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "▾",
                modifier = Modifier.rotate(rotation),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                options()
            }
        }
    }
}

@Composable
private fun SettingsOptionRow(
    icon: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .background(if (selected) primary.copy(alpha = 0.08f) else Color.Transparent)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(icon, style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
        if (selected) {
            Text("✓", color = primary, fontWeight = FontWeight.Bold)
        }
    }
}

private fun themeIcon(mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> "🌗"
    ThemeMode.LIGHT -> "☀️"
    ThemeMode.DARK -> "🌙"
}

private fun themeLabel(s: Strings, mode: ThemeMode): String = when (mode) {
    ThemeMode.SYSTEM -> s.themeSystem
    ThemeMode.LIGHT -> s.themeLight
    ThemeMode.DARK -> s.themeDark
}

private fun languageIcon(lang: AppLanguage): String = when (lang) {
    AppLanguage.SYSTEM -> "🌐"
    AppLanguage.UKRAINIAN -> "🇺🇦"
    AppLanguage.ENGLISH -> "🇬🇧"
}

private fun languageLabel(s: Strings, lang: AppLanguage): String = when (lang) {
    AppLanguage.SYSTEM -> s.languageSystem
    AppLanguage.UKRAINIAN -> s.languageUkrainian
    AppLanguage.ENGLISH -> s.languageEnglish
}

private fun notificationIcon(mode: NotificationMode): String = when (mode) {
    NotificationMode.OFF -> "🔕"
    NotificationMode.PERSISTENT -> "🔔"
    NotificationMode.TIMED -> "⏱️"
}

private fun notificationValuePreview(s: Strings, settings: AppSettings): String = when (settings.notificationMode) {
    NotificationMode.OFF -> s.notificationOff
    NotificationMode.PERSISTENT -> s.notificationPersistent
    NotificationMode.TIMED -> s.minutesLabel(settings.timedDurationMinutes)
}