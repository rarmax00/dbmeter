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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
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

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            val stored = withContext(Dispatchers.Default) { settingsStorage.load() }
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
    val flowToday = exposureLog.todayFlow?.collectAsState()
    var fallbackToday by remember { mutableStateOf(exposureLog.loadToday()) }
    val todayExposure = flowToday?.value ?: fallbackToday
    var pastDays by remember { mutableStateOf(exposureLog.loadPastDays()) }

    // Якщо фонове вимірювання увімкнене — показуємо накопичений за день/фон час без обнулення при відкритті
    val keepBackgroundTotal = remember { settings.backgroundMeasurement || backgroundAccess.isMeasuringInBackground() == true }
    var sessionBaseSeconds by remember { mutableStateOf(if (keepBackgroundTotal) 0.0 else todayExposure.listeningSeconds) }
    var sessionBaseDose by remember { mutableStateOf(if (keepBackgroundTotal) 0.0 else todayExposure.doseSeconds) }
    var sessionBaseLevelSeconds by remember { mutableStateOf(if (keepBackgroundTotal) 0.0 else todayExposure.levelSeconds) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var isInForeground by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isInForeground = true
                    fallbackToday = exposureLog.loadToday()
                    pastDays = exposureLog.loadPastDays()
                }
                Lifecycle.Event.ON_STOP -> {
                    isInForeground = false
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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

    LaunchedEffect(isInForeground) {
        if (!isInForeground) return@LaunchedEffect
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
                    currentDb = DbEstimator.estimateDb(
                        volumeAttenuationDb,
                        matchedProfile,
                        reading.rmsDbFs,
                        audioLevelSource.currentSourceGainDb()
                    )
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

    // Облік експозиції: у фоні рахує лише MonitorService, а UI пише тільки коли екран видимий (поза Main-потоком)
    LaunchedEffect(isInForeground) {
        if (!isInForeground) return@LaunchedEffect
        var tick = 0
        while (true) {
            delay(1000)
            tick++
            val dbSample = if (hasNumber) currentDb else null
            val serviceRunning = backgroundAccess.isMeasuringInBackground() == true
            if (serviceRunning) {
                // Секунди вже рахує MonitorService — UI лише підтягує свіжі дані
                fallbackToday = withContext(Dispatchers.Default) { exposureLog.loadToday() }
            } else if (isActive) {
                fallbackToday = withContext(Dispatchers.Default) {
                    exposureLog.recordSecond(dbSample)
                }
            } else {
                withContext(Dispatchers.Default) { exposureLog.markIdle() }
                if (tick % 5 == 0) {
                    fallbackToday = withContext(Dispatchers.Default) { exposureLog.loadToday() }
                }
            }
            // Нова доба: сьогоднішні лічильники почались з нуля
            if (todayExposure.listeningSeconds < sessionBaseSeconds) {
                sessionBaseSeconds = 0.0
                sessionBaseDose = 0.0
                sessionBaseLevelSeconds = 0.0
            }
            if (tick % 10 == 0) {
                pastDays = withContext(Dispatchers.Default) { exposureLog.loadPastDays() }
            }
        }
    }


    PlatformBackHandler(enabled = screen != Screen.METER) {
        screen = Screen.METER
    }

    val scope = rememberCoroutineScope()
    val selectWiredProfile: (String?) -> Unit = {
        selectedWiredProfileId = it
        scope.launch(Dispatchers.Default) { profileStorage.saveLastWiredProfileId(it) }
    }
    val setDeviceMapping: (String?) -> Unit = { profileId ->
        val name = deviceName
        if (name != null) {
            val updated = if (profileId == null) deviceMapping - name else deviceMapping + (name to profileId)
            deviceMapping = updated
            scope.launch(Dispatchers.Default) { profileStorage.saveDeviceMapping(updated) }
        }
    }

    val resetStatistics: () -> Unit = {
        val empty = DailyExposure()
        fallbackToday = empty
        exposureLog.saveToday(empty)
        sessionBaseSeconds = 0.0
        sessionBaseDose = 0.0
        sessionBaseLevelSeconds = 0.0
        peakDb = 0f
    }

    val weeklyDoseSeconds = todayExposure.doseSeconds + pastDays.sumOf { it.exposure.doseSeconds }
    val elapsedSeconds = (todayExposure.listeningSeconds - sessionBaseSeconds).coerceAtLeast(0.0).toInt()
    val displayedPeakDb = if (keepBackgroundTotal) maxOf(peakDb, todayExposure.peakDb) else peakDb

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
                        val updated = profiles + newProfile
                        profiles = updated
                        scope.launch(Dispatchers.Default) { profileStorage.saveProfiles(updated) }
                    },
                    onUpdate = { updatedItem ->
                        val updated = profiles.map { if (it.id == updatedItem.id) updatedItem else it }
                        profiles = updated
                        scope.launch(Dispatchers.Default) { profileStorage.saveProfiles(updated) }
                    },
                    onDelete = { id ->
                        val updatedProfiles = profiles.filter { it.id != id }
                        profiles = updatedProfiles
                        val resetWired = selectedWiredProfileId == id
                        if (resetWired) selectedWiredProfileId = null
                        val updatedMapping = deviceMapping.filterValues { it != id }
                        deviceMapping = updatedMapping
                        scope.launch(Dispatchers.Default) {
                            profileStorage.saveProfiles(updatedProfiles)
                            if (resetWired) profileStorage.saveLastWiredProfileId(null)
                            profileStorage.saveDeviceMapping(updatedMapping)
                        }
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
                    peakDb = displayedPeakDb,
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