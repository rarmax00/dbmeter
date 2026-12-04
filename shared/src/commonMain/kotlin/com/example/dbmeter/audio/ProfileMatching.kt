package com.example.dbmeter.audio

/** Спільна логіка підбору профілю — використовується і головним екраном, і фоновим сервісом сповіщень. */
fun matchNamedProfile(
    profiles: List<HeadphoneProfile>,
    deviceMapping: Map<String, String>,
    deviceName: String?,
    connectionType: ProfileConnectionType
): HeadphoneProfile? {
    if (deviceName.isNullOrBlank()) return null
    deviceMapping[deviceName]?.let { id ->
        profiles.firstOrNull { it.id == id }?.let { return it }
    }
    val normalized = deviceName.lowercase()
    return profiles.filter { it.connectionType == connectionType }
        .firstOrNull { normalized.contains(it.name.lowercase()) || it.name.lowercase().contains(normalized) }
}

fun matchProfileForOutput(
    outputType: OutputType,
    profiles: List<HeadphoneProfile>,
    deviceMapping: Map<String, String>,
    deviceName: String?,
    selectedWiredProfileId: String?
): HeadphoneProfile? = when (outputType) {
    OutputType.BLUETOOTH -> matchNamedProfile(profiles, deviceMapping, deviceName, ProfileConnectionType.BLUETOOTH)
    OutputType.WIRED_USB -> matchNamedProfile(profiles, deviceMapping, deviceName, ProfileConnectionType.USB_C)
    OutputType.WIRED_ANALOG -> profiles.firstOrNull { it.id == selectedWiredProfileId }
    else -> null
}