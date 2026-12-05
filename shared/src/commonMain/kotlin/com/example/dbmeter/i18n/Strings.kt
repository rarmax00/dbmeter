package com.example.dbmeter.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.dbmeter.audio.OutputType
import com.example.dbmeter.audio.ProfileConnectionType
import com.example.dbmeter.audio.SensitivityReference

interface Strings {
    // Навігація
    val appName: String
    val myHeadphonesTitle: String
    val settingsTitle: String

    // Головний екран
    val estimatedLevel: String
    val dbSplEstimate: String
    val noAudioPlaying: String
    val confidenceNoProfile: String
    val confidenceAnalog: String
    val confidenceUsb: String
    val confidenceBluetooth: String
    val average: String
    val peak: String
    val unitDb: String
    fun listeningTime(time: String): String
    fun todaySummary(peakDb: Int, avgDb: Int, minutes: Int): String
    val whichWired: String
    val analogNoName: String
    val generic: String
    val whichHeadphones: String
    fun detectedAs(name: String): String
    val noDeviceName: String
    val auto: String
    val showDetails: String
    val hideDetails: String
    val detailOutput: String
    val detailVolume: String
    val detailDetected: String
    val detailSignal: String
    val detailSignalStatus: String
    val belowMax: String
    val notRecognized: String
    val notAvailable: String
    val manageHeadphones: String

    // Підписи типів
    val outputWiredAnalog: String
    val outputWiredUsb: String
    val outputBluetooth: String
    val outputSpeaker: String
    val outputUnknown: String
    val connWired: String
    val connUsb: String
    val connBluetooth: String

    // Керування навушниками
    val searchDatabase: String
    val notFoundInReference: String
    fun addManually(query: String): String
    val savedHeadphones: String
    val connectFirst: String
    val editHeadphone: String
    val addHeadphone: String
    val nameLabel: String
    val sensitivityLabel: String
    val impedanceLabel: String
    val unitOhm: String
    val refMilliwatt: String
    val refVolt: String
    fun sourceLabel(source: String): String
    val errEnterName: String
    val errSensitivityNumber: String
    val errSensitivityRange: String
    val errImpedanceNumber: String
    val errImpedanceHigh: String
    val save: String
    val cancel: String
    val delete: String
    val deleteTitle: String
    fun deleteMessage(name: String): String
    val mismatchTitle: String
    fun mismatchMessage(current: String, name: String, type: String): String
    val applyAnyway: String

    // Пояснення дозволів
    val permissionTitle: String
    val permissionBody: String
    val continueLabel: String
    val notNow: String

    // Налаштування
    val appearance: String
    val themeLabel: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val languageLabel: String
    val languageSystem: String
    val languageUkrainian: String
    val languageEnglish: String
    val scaleLabel: String
    val scaleHint: String
    val dataSection: String
    val resetStats: String
    val resetStatsTitle: String
    val resetStatsMessage: String
    val reset: String
    val accuracyTitle: String
    val accuracyBody: String
    fun versionLabel(version: String): String
    val notificationLabel: String
    val notificationOff: String
    val notificationPersistent: String
    val notificationTimed: String
    fun minutesLabel(minutes: Int): String
    val measuring: String
    val noLiveSignalWarning: String
    val volumeOnlyShort: String
    fun updatedAt(time: String): String
    val notificationStop: String
    val doseTitle: String
    val doseNoData: String
    fun doseTodayLine(percent: Int): String
    val doseExceeded: String
    fun doseLeft(db: Int, duration: String): String
    val doseChartCaption: String
    val doseExplain: String
    val doseTodayShort: String
    val doseNearLimit: String
    val doseAlert80Title: String
    val doseAlert100Title: String
    val doseAlertBody: String
    val permTitle: String
    val permSubtitle: String
    val permMicTitle: String
    val permMicWhy: String
    val permBluetoothTitle: String
    val permBluetoothWhy: String
    val permNotificationsTitle: String
    val permNotificationsWhy: String
    val permGranted: String
    val permMissing: String
    val permBlocked: String
    val permGrantButton: String
    val permSettingsButton: String
    val permBlockedHint: String

    val backgroundSection: String
    val backgroundMeasureTitle: String
    val backgroundMeasureHint: String
    val backgroundOff: String
    val backgroundRunning: String
    val backgroundNotRunning: String
    val batteryTitle: String
    val batteryUnrestricted: String
    val batteryRestricted: String
    val batteryHint: String
    val batteryButton: String
    val notificationHint: String
    val bgMeasuringText: String
    val backgroundInterrupted: String
    val backgroundErrorLabel: String
    val outputLevelLabel: String
    val outputLevelHint: String
    val outputLevelChip: String
    fun referenceCount(count: Int): String
    val referenceUpdate: String
    val referenceUpdating: String
    fun referenceUpdated(added: Int): String
    val referenceNoChanges: String
    val referenceFailed: String
    val suggestModel: String
    val suggestModelHint: String
    fun hoursLabel(hours: Int): String
    val zoneLow: String
    val zoneModerate: String
    val zoneHigh: String
    val zoneVeryHigh: String
    val profileActive: String
    val notificationsSection: String
    val aboutSection: String
    val timeLabel: String
    val profilesEmpty: String
    val bluetoothSpecsNotUsed: String
}

fun Strings.outputLabel(type: OutputType): String = when (type) {
    OutputType.WIRED_ANALOG -> outputWiredAnalog
    OutputType.WIRED_USB -> outputWiredUsb
    OutputType.BLUETOOTH -> outputBluetooth
    OutputType.SPEAKER -> outputSpeaker
    OutputType.UNKNOWN -> outputUnknown
}

fun Strings.connectionLabel(type: ProfileConnectionType): String = when (type) {
    ProfileConnectionType.WIRED_3_5MM -> connWired
    ProfileConnectionType.USB_C -> connUsb
    ProfileConnectionType.BLUETOOTH -> connBluetooth
}

fun Strings.sensitivityRefLabel(ref: SensitivityReference): String = when (ref) {
    SensitivityReference.PER_MILLIWATT -> "$unitDb/$refMilliwatt"
    SensitivityReference.PER_VOLT -> "$unitDb/$refVolt"
    SensitivityReference.MAX_OUTPUT_SPL -> outputLevelChip
}

val LocalStrings = staticCompositionLocalOf<Strings> { EnglishStrings }

object EnglishStrings : Strings {
    override val appName = "dB Meter"
    override val myHeadphonesTitle = "My Headphones"
    override val settingsTitle = "Settings"

    override val estimatedLevel = "Estimated headphone level"
    override val dbSplEstimate = "dB SPL (estimate)"
    override val noAudioPlaying = "No audio playing"
    override val confidenceNoProfile = "No specific profile — generic estimate, lower confidence"
    override val confidenceAnalog = "Analog output — direct relationship, higher confidence"
    override val confidenceUsb = "Has its own built-in DAC — phone volume doesn't map directly, lower confidence"
    override val confidenceBluetooth =
        "Wireless — estimated from the standard's ceiling (EN 50332); the real level may be lower"
    override val average = "Average (Leq)"
    override val peak = "Peak"
    override val unitDb = "dB"
    override fun listeningTime(time: String) = "Listening time: $time"
    override fun todaySummary(peakDb: Int, avgDb: Int, minutes: Int) =
        "Today: peak $peakDb dB · avg $avgDb dB · ${minutes}m listened"
    override val whichWired = "Which wired headphones are these?"
    override val analogNoName = "Analog 3.5mm carries no device name — pick manually"
    override val generic = "Generic"
    override val whichHeadphones = "Which headphones are these?"
    override fun detectedAs(name: String) = "Detected as \"$name\" — remembers your choice"
    override val noDeviceName = "No device name detected — pick manually"
    override val auto = "Auto"
    override val showDetails = "Show details ▾"
    override val hideDetails = "Hide details ▴"
    override val detailOutput = "Output"
    override val detailVolume = "Device volume"
    override val detailDetected = "Detected"
    override val detailSignal = "Signal"
    override val detailSignalStatus = "Signal status"
    override val belowMax = "below max"
    override val notRecognized = "generic / not recognized"
    override val notAvailable = "n/a"
    override val manageHeadphones = "Manage headphones"

    override val outputWiredAnalog = "Wired (3.5 mm)"
    override val outputWiredUsb = "Wired (USB-C)"
    override val outputBluetooth = "Bluetooth"
    override val outputSpeaker = "Speaker"
    override val outputUnknown = "Unknown"
    override val connWired = "3.5 mm"
    override val connUsb = "USB-C"
    override val connBluetooth = "Bluetooth"

    override val searchDatabase = "Search database"
    override val notFoundInReference = "Not found in the reference list"
    override fun addManually(query: String) = "Add \"$query\" manually"
    override val savedHeadphones = "Saved headphones"
    override val connectFirst = "Connect headphones first to activate a profile"
    override val editHeadphone = "Edit headphone"
    override val addHeadphone = "Add headphone"
    override val nameLabel = "Name"
    override val sensitivityLabel = "Sensitivity (dB)"
    override val impedanceLabel = "Impedance (Ω)"
    override val unitOhm = "Ω"
    override val refMilliwatt = "mW"
    override val refVolt = "V"
    override fun sourceLabel(source: String) = "Source: $source"
    override val errEnterName = "Enter a name"
    override val errSensitivityNumber = "Sensitivity must be a number"
    override val errSensitivityRange = "Sensitivity looks unrealistic (typical range 70–140 dB)"
    override val errImpedanceNumber = "Impedance must be a positive number"
    override val errImpedanceHigh = "Impedance looks unrealistically high"
    override val save = "Save"
    override val cancel = "Cancel"
    override val delete = "Delete"
    override val deleteTitle = "Delete headphone?"
    override fun deleteMessage(name: String) = "Remove \"$name\" from your saved headphones?"
    override val mismatchTitle = "Different headphone type?"
    override fun mismatchMessage(current: String, name: String, type: String) =
        "Currently connected: $current, but \"$name\" is a $type profile. Apply it anyway?"
    override val applyAnyway = "Apply anyway"

    override val permissionTitle = "Microphone & Bluetooth access"
    override val permissionBody =
        "This app measures the volume of audio already playing on your device — " +
                "it does not record your voice or send anything anywhere. Android labels " +
                "this permission \"Microphone\" even though we only read the playback " +
                "signal, never the mic.\n\nBluetooth access lets the app see which " +
                "headphones are connected, so saved profiles apply automatically."
    override val continueLabel = "Continue"
    override val notNow = "Not now"

    override val appearance = "Appearance"
    override val themeLabel = "Theme"
    override val themeSystem = "System"
    override val themeLight = "Light"
    override val themeDark = "Dark"
    override val languageLabel = "Language"
    override val languageSystem = "System"
    override val languageUkrainian = "Українська"
    override val languageEnglish = "English"
    override val scaleLabel = "Interface scale"
    override val scaleHint = "Applied when you release the slider"
    override val dataSection = "Data"
    override val resetStats = "Reset statistics"
    override val resetStatsTitle = "Reset statistics?"
    override val resetStatsMessage =
        "Reset today's statistics and the current session (peak, average, time)? This cannot be undone."
    override val reset = "Reset"
    override val accuracyTitle = "How accurate is this?"
    override val accuracyBody =
        "The number shown is an estimate, not a measurement. It combines your phone's volume, " +
                "the live signal of what is playing, and your headphones' published sensitivity. " +
                "No phone can measure the sound inside your ear, so for real hearing protection " +
                "keep the volume moderate and take breaks."
    override fun versionLabel(version: String) = "Version $version"
    override val notificationLabel = "Notification"
    override val notificationOff = "Minimal"
    override val notificationPersistent = "Persistent"
    override val notificationTimed = "Timed"
    override fun minutesLabel(minutes: Int) = "$minutes min"
    override val measuring = "Measuring…"
    override val noLiveSignalWarning =
        "No live signal — estimate is based on volume only and may be lower than the real level"
    override val volumeOnlyShort = "volume only"
    override fun updatedAt(time: String) = "updated $time"
    override val notificationStop = "Stop"
    override val doseTitle = "Safe listening this week"
    override val doseNoData = "No listening recorded yet"
    override fun doseTodayLine(percent: Int) = "Today: $percent% of the weekly allowance"
    override val doseExceeded = "Weekly allowance used up — consider a break or a lower volume"
    override fun doseLeft(db: Int, duration: String) =
        "At your recent average of $db dB the weekly allowance lasts another $duration"
    override val doseChartCaption = "Share of the weekly allowance used each day"
    override val doseExplain =
        "100% = 40 hours a week at 80 dB, or only about 24 minutes at 100 dB (every +3 dB halves " +
                "the time). Based on the WHO/ITU safe-listening standard. Counted while the app is open " +
                "or the notification is on. This is an estimate, not a medical measurement."
    override val doseTodayShort = "Today"
    override val doseNearLimit = "Approaching the weekly allowance — consider a lower volume"
    override val doseAlert80Title = "80% of your weekly listening allowance used"
    override val doseAlert100Title = "Weekly listening allowance used up"
    override val doseAlertBody = "Lower the volume or take a break to protect your hearing."
    override val permTitle = "Permissions required"
    override val permSubtitle =
        "dB Meter can't measure anything without these permissions, so the app stays locked " +
                "until all of them are granted."
    override val permMicTitle = "Microphone"
    override val permMicWhy =
        "Android requires this permission to read the level of the sound that is playing. " +
                "The app never records your voice and sends nothing anywhere."
    override val permBluetoothTitle = "Nearby devices"
    override val permBluetoothWhy =
        "Lets the app see the name of the connected Bluetooth headphones, so the right profile " +
                "is applied automatically."
    override val permNotificationsTitle = "Notifications"
    override val permNotificationsWhy =
        "Used for the level notification and for the safe-listening warnings at 80% and 100% " +
                "of the weekly allowance."
    override val permGranted = "Granted"
    override val permMissing = "Not granted"
    override val permBlocked = "Blocked"
    override val permGrantButton = "Grant permissions"
    override val permSettingsButton = "Open settings"

    override val backgroundSection = "Background"
    override val backgroundMeasureTitle = "Measure in the background"
    override val backgroundMeasureHint =
        "Counts your listening even when the app is closed. Android shows a notification while it runs."
    override val backgroundOff = "Off — listening is counted only while the app is open"
    override val backgroundRunning = "Running — listening is counted even when the app is closed"
    override val backgroundNotRunning = "Not running — open the app to resume"
    override val batteryTitle = "Battery restrictions"
    override val batteryUnrestricted = "No restrictions"
    override val batteryRestricted = "Restricted — the system may stop measuring"
    override val batteryHint =
        "For uninterrupted measuring, allow the app to run without battery restrictions. On Honor, " +
                "Huawei, Xiaomi and Samsung phones also enable background activity / auto-launch for " +
                "this app in the system battery or app-launch settings."
    override val batteryButton = "Allow background activity"
    override val notificationHint =
        "Android requires a notification while measuring in the background. \"Minimal\" keeps it " +
                "quiet: no status-bar icon and no level."
    override val bgMeasuringText = "Measuring in the background"
    override val backgroundInterrupted = "Last interruption:"
    override val backgroundErrorLabel = "Reason:"
    override val outputLevelLabel = "Max output level (dB SPL)"
    override val outputLevelHint =
        "Maximum level at full volume as published by the manufacturer; assumed to be measured " +
                "with a standard music signal."
    override val outputLevelChip = "SPL max"
    override fun referenceCount(count: Int) = "Database: $count models"
    override val referenceUpdate = "Update database"
    override val referenceUpdating = "Updating…"
    override fun referenceUpdated(added: Int) = "Updated: $added new models"
    override val referenceNoChanges = "Database is up to date"
    override val referenceFailed = "Update failed. Check your connection"
    override val suggestModel = "Suggest adding this model"
    override val suggestModelHint =
        "Opens a form on GitHub (a free GitHub account is required). Please include a link to the manufacturer's specs."
    override val permBlockedHint =
        "Android no longer shows the request for blocked permissions. Open settings, choose " +
                "Permissions (or Notifications) and enable them — the app unlocks automatically " +
                "when you come back."
    override fun hoursLabel(hours: Int) = "$hours h"
    override val zoneLow = "Low level"
    override val zoneModerate = "Moderate level"
    override val zoneHigh = "High level"
    override val zoneVeryHigh = "Very high level"
    override val profileActive = "Active"
    override val notificationsSection = "Notifications"
    override val aboutSection = "About"
    override val timeLabel = "Time"
    override val profilesEmpty = "No headphones saved yet. Search the database or tap +"
    override val bluetoothSpecsNotUsed =
        "Wireless earbuds have their own amplifier, so sensitivity and impedance don't determine " +
                "their loudness. This profile only identifies the device; the level estimate uses the generic model."
}

object UkrainianStrings : Strings {
    override val appName = "dB Meter"
    override val myHeadphonesTitle = "Мої навушники"
    override val settingsTitle = "Налаштування"

    override val estimatedLevel = "Орієнтовний рівень у навушниках"
    override val dbSplEstimate = "дБ SPL (оцінка)"
    override val noAudioPlaying = "Звук не відтворюється"
    override val confidenceNoProfile = "Профіль не вибрано — загальна оцінка, нижча точність"
    override val confidenceAnalog = "Аналоговий вихід — пряма залежність, вища точність"
    override val confidenceUsb = "Має власний ЦАП — гучність телефону не відповідає напряму, нижча точність"
    override val confidenceBluetooth =
        "Бездротові — оцінка за стелею стандарту (EN 50332); реальний рівень може бути нижчим"
    override val average = "Середнє (Leq)"
    override val peak = "Пік"
    override val unitDb = "дБ"
    override fun listeningTime(time: String) = "Час прослуховування: $time"
    override fun todaySummary(peakDb: Int, avgDb: Int, minutes: Int) =
        "Сьогодні: пік $peakDb дБ · середнє $avgDb дБ · $minutes хв прослухано"
    override val whichWired = "Які це дротові навушники?"
    override val analogNoName = "Аналоговий 3.5 мм не передає назву пристрою — оберіть вручну"
    override val generic = "Загальні"
    override val whichHeadphones = "Які це навушники?"
    override fun detectedAs(name: String) = "Визначено як \"$name\" — вибір запам'ятовується"
    override val noDeviceName = "Назву пристрою не визначено — оберіть вручну"
    override val auto = "Авто"
    override val showDetails = "Показати деталі ▾"
    override val hideDetails = "Сховати деталі ▴"
    override val detailOutput = "Вихід"
    override val detailVolume = "Гучність пристрою"
    override val detailDetected = "Визначено"
    override val detailSignal = "Сигнал"
    override val detailSignalStatus = "Стан сигналу"
    override val belowMax = "нижче максимуму"
    override val notRecognized = "не розпізнано"
    override val notAvailable = "н/д"
    override val manageHeadphones = "Керування навушниками"

    override val outputWiredAnalog = "Дротові (3.5 мм)"
    override val outputWiredUsb = "Дротові (USB-C)"
    override val outputBluetooth = "Bluetooth"
    override val outputSpeaker = "Динамік"
    override val outputUnknown = "Невідомо"
    override val connWired = "3.5 мм"
    override val connUsb = "USB-C"
    override val connBluetooth = "Bluetooth"

    override val searchDatabase = "Пошук у базі"
    override val notFoundInReference = "У довіднику не знайдено"
    override fun addManually(query: String) = "Додати \"$query\" вручну"
    override val savedHeadphones = "Збережені навушники"
    override val connectFirst = "Спершу підключіть навушники, щоб активувати профіль"
    override val editHeadphone = "Редагувати навушники"
    override val addHeadphone = "Додати навушники"
    override val nameLabel = "Назва"
    override val sensitivityLabel = "Чутливість (дБ)"
    override val impedanceLabel = "Опір (Ом)"
    override val unitOhm = "Ом"
    override val refMilliwatt = "мВт"
    override val refVolt = "В"
    override fun sourceLabel(source: String) = "Джерело: $source"
    override val errEnterName = "Введіть назву"
    override val errSensitivityNumber = "Чутливість має бути числом"
    override val errSensitivityRange = "Чутливість виглядає нереалістичною (типово 70–140 дБ)"
    override val errImpedanceNumber = "Опір має бути додатним числом"
    override val errImpedanceHigh = "Опір виглядає нереалістично високим"
    override val save = "Зберегти"
    override val cancel = "Скасувати"
    override val delete = "Видалити"
    override val deleteTitle = "Видалити навушники?"
    override fun deleteMessage(name: String) = "Видалити \"$name\" зі збережених навушників?"
    override val mismatchTitle = "Інший тип навушників?"
    override fun mismatchMessage(current: String, name: String, type: String) =
        "Зараз підключено: $current, але \"$name\" — профіль типу $type. Все одно застосувати?"
    override val applyAnyway = "Застосувати все одно"

    override val permissionTitle = "Доступ до мікрофона та Bluetooth"
    override val permissionBody =
        "Застосунок вимірює гучність звуку, який уже відтворюється на пристрої — " +
                "він не записує ваш голос і нічого нікуди не надсилає. Android називає цей " +
                "дозвіл «Мікрофон», хоча ми читаємо лише сигнал відтворення, а не мікрофон." +
                "\n\nДоступ до Bluetooth потрібен, щоб застосунок бачив, які навушники " +
                "підключені, і збережені профілі застосовувались автоматично."
    override val continueLabel = "Продовжити"
    override val notNow = "Не зараз"

    override val appearance = "Вигляд"
    override val themeLabel = "Тема"
    override val themeSystem = "Системна"
    override val themeLight = "Світла"
    override val themeDark = "Темна"
    override val languageLabel = "Мова"
    override val languageSystem = "Системна"
    override val languageUkrainian = "Українська"
    override val languageEnglish = "English"
    override val scaleLabel = "Масштаб інтерфейсу"
    override val scaleHint = "Застосовується, коли відпустите повзунок"
    override val dataSection = "Дані"
    override val resetStats = "Скинути статистику"
    override val resetStatsTitle = "Скинути статистику?"
    override val resetStatsMessage =
        "Скинути статистику за сьогодні та поточну сесію (пік, середнє, час)? Цю дію не можна скасувати."
    override val reset = "Скинути"
    override val accuracyTitle = "Наскільки це точно?"
    override val accuracyBody =
        "Показане число — це оцінка, а не вимір. Воно поєднує гучність телефону, живий сигнал " +
                "того, що грає, та опубліковану чутливість ваших навушників. Жоден телефон не може " +
                "виміряти звук усередині вуха, тому для справжнього захисту слуху тримайте помірну " +
                "гучність і робіть перерви."
    override fun versionLabel(version: String) = "Версія $version"
    override val notificationLabel = "Сповіщення"
    override val notificationOff = "Мінімальне"
    override val notificationPersistent = "Постійне"
    override val notificationTimed = "На певний час"
    override fun minutesLabel(minutes: Int) = "$minutes хв"
    override val measuring = "Вимірювання…"
    override val noLiveSignalWarning =
        "Немає живого сигналу — оцінка лише за гучністю, реальний рівень може бути вищим"
    override val volumeOnlyShort = "лише за гучністю"
    override fun updatedAt(time: String) = "оновлено $time"
    override val notificationStop = "Зупинити"
    override val doseTitle = "Безпечне прослуховування за тиждень"
    override val doseNoData = "Прослуховування ще не зафіксовано"
    override fun doseTodayLine(percent: Int) = "Сьогодні: $percent% тижневої норми"
    override val doseExceeded = "Тижневу норму вичерпано — зробіть перерву або зменште гучність"
    override fun doseLeft(db: Int, duration: String) =
        "При вашому недавньому середньому рівні $db дБ тижневої норми вистачить ще на $duration"
    override val doseChartCaption = "Яку частку тижневої норми використано кожного дня"
    override val doseExplain =
        "100% = 40 годин на тиждень на рівні 80 дБ, або лише близько 24 хвилин на рівні 100 дБ " +
                "(кожні +3 дБ скорочують час удвічі). Спирається на стандарт безпечного прослуховування " +
                "ВООЗ/МСЕ. Рахується, поки застосунок відкритий або увімкнено сповіщення. " +
                "Це оцінка, а не медичний вимір."
    override val doseTodayShort = "Сьогодні"
    override val doseNearLimit = "Наближаєтесь до тижневої норми — зменшіть гучність"
    override val doseAlert80Title = "Використано 80% тижневої норми слуху"
    override val doseAlert100Title = "Тижневу норму слуху вичерпано"
    override val doseAlertBody = "Зменште гучність або зробіть перерву, щоб захистити слух."
    override val permTitle = "Потрібні дозволи"
    override val permSubtitle =
        "Без цих дозволів dB Meter нічого не може виміряти, тому застосунок лишається " +
                "заблокованим, доки не буде надано всі."
    override val permMicTitle = "Мікрофон"
    override val permMicWhy =
        "Android вимагає цей дозвіл, щоб читати рівень звуку, що відтворюється. " +
                "Застосунок не записує ваш голос і нічого нікуди не надсилає."
    override val permBluetoothTitle = "Пристрої поблизу"
    override val permBluetoothWhy =
        "Дає змогу бачити назву підключених Bluetooth-навушників, щоб автоматично " +
                "застосовувати потрібний профіль."
    override val permNotificationsTitle = "Сповіщення"
    override val permNotificationsWhy =
        "Потрібні для сповіщення з рівнем і для попереджень про 80% та 100% тижневої норми слуху."
    override val permGranted = "Надано"
    override val permMissing = "Не надано"
    override val permBlocked = "Заблоковано"
    override val permGrantButton = "Надати дозволи"
    override val permSettingsButton = "Відкрити налаштування"

    override val backgroundSection = "Фон"
    override val backgroundMeasureTitle = "Вимірювати у фоні"
    override val backgroundMeasureHint =
        "Рахує прослуховування, навіть коли застосунок закрито. Поки працює, Android показує сповіщення."
    override val backgroundOff = "Вимкнено — прослуховування рахується лише поки застосунок відкрито"
    override val backgroundRunning = "Працює — прослуховування рахується, навіть коли застосунок закрито"
    override val backgroundNotRunning = "Не працює — відкрийте застосунок, щоб відновити"
    override val batteryTitle = "Обмеження батареї"
    override val batteryUnrestricted = "Без обмежень"
    override val batteryRestricted = "Є обмеження — система може зупинити вимірювання"
    override val batteryHint =
        "Для безперервного вимірювання дозвольте застосунку працювати без обмежень батареї. На " +
                "телефонах Honor, Huawei, Xiaomi і Samsung також увімкніть фонову активність / " +
                "автозапуск для цього застосунку в системних налаштуваннях батареї чи запуску застосунків."
    override val batteryButton = "Дозволити роботу у фоні"
    override val notificationHint =
        "Android вимагає сповіщення, поки триває вимірювання у фоні. «Мінімальне» лишає його " +
                "тихим: без значка в рядку стану й без рівня."
    override val bgMeasuringText = "Вимірювання у фоні"
    override val backgroundInterrupted = "Остання перерва:"
    override val backgroundErrorLabel = "Причина:"
    override val outputLevelLabel = "Макс. вихідний рівень (дБ SPL)"
    override val outputLevelHint =
        "Максимальний рівень на повній гучності за даними виробника; вважаємо, що виміряно " +
                "зі стандартним музичним сигналом."
    override val outputLevelChip = "Макс. SPL"
    override fun referenceCount(count: Int) = "Довідник: $count моделей"
    override val referenceUpdate = "Оновити довідник"
    override val referenceUpdating = "Оновлення…"
    override fun referenceUpdated(added: Int) = "Оновлено: нових моделей — $added"
    override val referenceNoChanges = "Довідник актуальний"
    override val referenceFailed = "Не вдалось оновити. Перевірте інтернет"
    override val suggestModel = "Запропонувати додати цю модель"
    override val suggestModelHint =
        "Відкриває форму на GitHub (потрібен безкоштовний акаунт GitHub). Додайте посилання на специфікації виробника."
    override val permBlockedHint =
        "Android більше не показує запит для заблокованих дозволів. Відкрийте налаштування, " +
                "виберіть «Дозволи» (або «Сповіщення») і увімкніть їх — застосунок розблокується " +
                "сам, коли ви повернетесь."
    override fun hoursLabel(hours: Int) = "$hours год"
    override val zoneLow = "Низький рівень"
    override val zoneModerate = "Помірний рівень"
    override val zoneHigh = "Високий рівень"
    override val zoneVeryHigh = "Дуже високий рівень"
    override val profileActive = "Активні"
    override val notificationsSection = "Сповіщення"
    override val aboutSection = "Про застосунок"
    override val timeLabel = "Час"
    override val profilesEmpty = "Ще немає збережених навушників. Скористайтесь пошуком у базі або натисніть +"
    override val bluetoothSpecsNotUsed =
        "Бездротові навушники мають власний підсилювач, тому чутливість і опір не визначають їхню " +
                "гучність. Цей профіль лише впізнає пристрій; рівень рахується за загальною моделлю."
}