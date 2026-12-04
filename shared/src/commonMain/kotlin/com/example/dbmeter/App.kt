package com.example.dbmeter

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.example.dbmeter.audio.*
import com.example.dbmeter.i18n.*
import com.example.dbmeter.permissions.*
import com.example.dbmeter.settings.*
import kotlin.math.log10

private enum class Screen { METER, MANAGE, SETTINGS }

internal val ChipMinWidth = 88.dp

@Composable
fun App(
    audioLevelSource: AudioLevelSource,
    profileStorage: ProfileStorage,
    referenceDatabase: ReferenceHeadphoneDatabase,
    exposureLog: ExposureLog,
    settingsStorage: SettingsStorage,
    appVersion: String,
    onNotificationSettingsChanged: (NotificationMode, Int) -> Unit,
    permissionGate: PermissionGate = NoPermissionsRequired,
    backgroundAccess: BackgroundAccess = NoBackgroundAccess
) {
    var settings by remember { mutableStateOf(settingsStorage.load()) }

    // Налаштування можуть змінитись ззовні (кнопка "Stop" у сповіщенні вимикає фонове вимірювання)
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            val stored = settingsStorage.load()
            if (stored != settings) settings = stored
        }
    }

    val systemDark = isSystemInDarkTheme()
    val useDark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val systemLanguage = Locale.current.language
    val strings: Strings = when (settings.language) {
        AppLanguage.UKRAINIAN -> UkrainianStrings
        AppLanguage.ENGLISH -> EnglishStrings
        AppLanguage.SYSTEM -> if (systemLanguage == "uk") UkrainianStrings else EnglishStrings
    }

    val baseDensity = LocalDensity.current
    val scaledDensity = Density(baseDensity.density * settings.scaleFactor, baseDensity.fontScale)

    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(colorScheme = if (useDark) AppDarkColors else AppLightColors) {
            // Без усіх потрібних дозволів вміст навіть не створюється: ні вимірювання, ні обліку
            PermissionGuard(permissionGate) {
                AppContent(
                    audioLevelSource = audioLevelSource,
                    profileStorage = profileStorage,
                    referenceDatabase = referenceDatabase,
                    exposureLog = exposureLog,
                    settings = settings,
                    onSettingsChange = { newSettings ->
                        settings = newSettings
                        settingsStorage.save(newSettings)
                        onNotificationSettingsChanged(newSettings.notificationMode, newSettings.timedDurationMinutes)
                    },
                    appVersion = appVersion,
                    backgroundAccess = backgroundAccess
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppContent(
    audioLevelSource: AudioLevelSource,
    profileStorage: ProfileStorage,
    referenceDatabase: ReferenceHeadphoneDatabase,
    exposureLog: ExposureLog,
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    appVersion: String,
    backgroundAccess: BackgroundAccess
) {
    val s = LocalStrings.current

    var screen by remember { mutableStateOf(Screen.METER) }
    var profiles by remember { mutableStateOf(profileStorage.loadProfiles()) }
    var selectedWiredProfileId by remember { mutableStateOf(profileStorage.loadLastWiredProfileId()) }
    var deviceMapping by remember { mutableStateOf(profileStorage.loadDeviceMapping()) }
    var todayExposure by remember { mutableStateOf(exposureLog.loadToday()) }
    var pastDays by remember { mutableStateOf(exposureLog.loadPastDays()) }

    // Сесія = усе, що журнал додав від моменту відкриття застосунку (охоплює й фоновий облік сервісу)
    var sessionBaseSeconds by remember { mutableStateOf(todayExposure.listeningSeconds) }
    var sessionBaseDose by remember { mutableStateOf(todayExposure.doseSeconds) }
    var sessionBaseLevelSeconds by remember { mutableStateOf(todayExposure.levelSeconds) }

    var isActive by remember { mutableStateOf(false) }
    var volumeFraction by remember { mutableStateOf(0f) }
    var volumeAttenuationDb by remember { mutableStateOf(0f) }
    var outputType by remember { mutableStateOf(OutputType.UNKNOWN) }
    var deviceName by remember { mutableStateOf<String?>(null) }
    var signalLevelDb by remember { mutableStateOf<Float?>(null) }
    var signalState by remember { mutableStateOf(SignalState.MEASURING) }
    var hasNumber by remember { mutableStateOf(false) }
    var matchedProfile by remember { mutableStateOf<HeadphoneProfile?>(null) }
    var currentDb by remember { mutableStateOf(0f) }
    var peakDb by remember { mutableStateOf(0f) }

    DisposableEffect(Unit) {
        audioLevelSource.start()
        onDispose { audioLevelSource.stop() }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val active = audioLevelSource.isAudioActive()
            isActive = active
            volumeFraction = audioLevelSource.currentVolumeFraction()
            volumeAttenuationDb = audioLevelSource.currentVolumeAttenuationDb()
            outputType = audioLevelSource.currentOutputType()
            deviceName = audioLevelSource.currentDeviceName()

            matchedProfile = matchProfileForOutput(outputType, profiles, deviceMapping, deviceName, selectedWiredProfileId)

            if (active) {
                val reading = audioLevelSource.currentSignal()
                signalState = reading.state
                signalLevelDb = reading.rmsDbFs
                if (reading.state == SignalState.MEASURING) {
                    hasNumber = false
                } else {
                    currentDb = DbEstimator.estimateDb(volumeAttenuationDb, matchedProfile, reading.rmsDbFs)
                    hasNumber = true
                    if (peakDb == 0f || currentDb > peakDb) peakDb = currentDb
                }
            } else {
                signalLevelDb = null
                hasNumber = false
            }

            delay(300)
        }
    }

    // Облік експозиції: журнал додає реальний проміжок часу і не допускає подвійного запису
    // разом із сервісом фонового вимірювання
    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            delay(1000)
            tick++
            if (isActive) {
                todayExposure = exposureLog.recordSecond(if (hasNumber) currentDb else null)
            } else {
                exposureLog.markIdle()
                if (tick % 10 == 0) todayExposure = exposureLog.loadToday()
            }
            // Нова доба: сьогоднішні лічильники почались з нуля
            if (todayExposure.listeningSeconds < sessionBaseSeconds) {
                sessionBaseSeconds = 0.0
                sessionBaseDose = 0.0
                sessionBaseLevelSeconds = 0.0
            }
            if (tick % 10 == 0) pastDays = exposureLog.loadPastDays()
        }
    }

    PlatformBackHandler(enabled = screen != Screen.METER) {
        screen = Screen.METER
    }

    val selectWiredProfile: (String?) -> Unit = {
        selectedWiredProfileId = it
        profileStorage.saveLastWiredProfileId(it)
    }
    val setDeviceMapping: (String?) -> Unit = { profileId ->
        val name = deviceName
        if (name != null) {
            val updated = if (profileId == null) deviceMapping - name else deviceMapping + (name to profileId)
            deviceMapping = updated
            profileStorage.saveDeviceMapping(updated)
        }
    }
    val resetStatistics: () -> Unit = {
        val empty = DailyExposure()
        todayExposure = empty
        exposureLog.saveToday(empty)
        sessionBaseSeconds = 0.0
        sessionBaseDose = 0.0
        sessionBaseLevelSeconds = 0.0
        peakDb = 0f
    }

    val weeklyDoseSeconds = todayExposure.doseSeconds + pastDays.sumOf { it.exposure.doseSeconds }
    val elapsedSeconds = (todayExposure.listeningSeconds - sessionBaseSeconds).coerceAtLeast(0.0).toInt()

    // Середній рівень сесії — енергетичний (Leq), як і в нормі слуху
    val sessionDoseSeconds = (todayExposure.doseSeconds - sessionBaseDose).coerceAtLeast(0.0)
    val sessionLevelSeconds = (todayExposure.levelSeconds - sessionBaseLevelSeconds).coerceAtLeast(0.0)
    val averageDb = if (sessionLevelSeconds >= 1.0 && sessionDoseSeconds > 0.0) {
        (SafeListening.REFERENCE_DB + 10.0 * log10(sessionDoseSeconds / sessionLevelSeconds)).toFloat()
    } else 0f

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    AnimatedContent(
                        targetState = screen,
                        transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                        label = "title"
                    ) { target ->
                        Text(
                            when (target) {
                                Screen.METER -> s.appName
                                Screen.MANAGE -> s.myHeadphonesTitle
                                Screen.SETTINGS -> s.settingsTitle
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                },
                navigationIcon = {
                    if (screen != Screen.METER) {
                        IconButton(onClick = { screen = Screen.METER }) {
                            Text("←", fontSize = 22.sp)
                        }
                    }
                },
                actions = {
                    if (screen == Screen.METER) {
                        IconButton(onClick = { screen = Screen.SETTINGS }) {
                            Text("⚙", fontSize = 22.sp)
                        }
                    }
                }
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = screen,
            modifier = Modifier.padding(padding).fillMaxSize(),
            transitionSpec = {
                if (targetState != Screen.METER) {
                    (slideInHorizontally(animationSpec = tween(300), initialOffsetX = { it / 6 }) +
                            fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(300), targetOffsetX = { -it / 6 }) +
                                    fadeOut(tween(200)))
                } else {
                    (slideInHorizontally(animationSpec = tween(300), initialOffsetX = { -it / 6 }) +
                            fadeIn(tween(300))) togetherWith
                            (slideOutHorizontally(animationSpec = tween(300), targetOffsetX = { it / 6 }) +
                                    fadeOut(tween(200)))
                }
            },
            label = "screens"
        ) { target ->
            when (target) {
                Screen.MANAGE -> ManageHeadphonesScreen(
                    profiles = profiles,
                    referenceDatabase = referenceDatabase,
                    currentOutputType = outputType,
                    matchedProfile = matchedProfile,
                    onAdd = { newProfile ->
                        profiles = profiles + newProfile
                        profileStorage.saveProfiles(profiles)
                    },
                    onUpdate = { updated ->
                        profiles = profiles.map { if (it.id == updated.id) updated else it }
                        profileStorage.saveProfiles(profiles)
                    },
                    onDelete = { id ->
                        profiles = profiles.filter { it.id != id }
                        profileStorage.saveProfiles(profiles)
                        if (selectedWiredProfileId == id) {
                            selectedWiredProfileId = null
                            profileStorage.saveLastWiredProfileId(null)
                        }
                        val updatedMapping = deviceMapping.filterValues { it != id }
                        deviceMapping = updatedMapping
                        profileStorage.saveDeviceMapping(updatedMapping)
                    },
                    onSelectWiredProfile = selectWiredProfile,
                    onSetDeviceMapping = setDeviceMapping
                )

                Screen.SETTINGS -> SettingsScreen(
                    settings = settings,
                    appVersion = appVersion,
                    backgroundAccess = backgroundAccess,
                    onSettingsChange = onSettingsChange,
                    onResetStatistics = resetStatistics
                )

                Screen.METER -> MeterScreen(
                    isActive = isActive,
                    hasNumber = hasNumber,
                    signalState = signalState,
                    volumeFraction = volumeFraction,
                    volumeAttenuationDb = volumeAttenuationDb,
                    outputType = outputType,
                    deviceName = deviceName,
                    signalLevelDb = signalLevelDb,
                    signalStatus = if (isActive) audioLevelSource.signalStatus() else "idle",
                    matchedProfile = matchedProfile,
                    currentDb = currentDb,
                    averageDb = averageDb,
                    peakDb = peakDb,
                    elapsedSeconds = elapsedSeconds,
                    todayExposure = todayExposure,
                    weeklyDoseSeconds = weeklyDoseSeconds,
                    pastDays = pastDays,
                    profiles = profiles,
                    selectedWiredProfileId = selectedWiredProfileId,
                    onSelectWiredProfile = selectWiredProfile,
                    onSetDeviceMapping = setDeviceMapping,
                    onOpenManage = { screen = Screen.MANAGE }
                )
            }
        }
    }
}