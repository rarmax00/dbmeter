package com.example.dbmeter.audio

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import platform.Foundation.NSUserDefaults

class IosProfileStorage : ProfileStorage {
    private val defaults = NSUserDefaults.standardUserDefaults
    private val json = Json { ignoreUnknownKeys = true }

    override fun loadProfiles(): List<HeadphoneProfile> {
        val raw = defaults.stringForKey(KEY_PROFILES) ?: return emptyList()
        return try { json.decodeFromString(raw) } catch (e: Exception) { emptyList() }
    }

    override fun saveProfiles(profiles: List<HeadphoneProfile>) {
        defaults.setObject(json.encodeToString(profiles), KEY_PROFILES)
    }

    override fun loadLastWiredProfileId(): String? = defaults.stringForKey(KEY_LAST_WIRED)
    override fun saveLastWiredProfileId(id: String?) {
        if (id == null) defaults.removeObjectForKey(KEY_LAST_WIRED) else defaults.setObject(id, KEY_LAST_WIRED)
    }

    override fun loadDeviceMapping(): Map<String, String> {
        val raw = defaults.stringForKey(KEY_DEVICE_MAPPING) ?: return emptyMap()
        return try { json.decodeFromString(raw) } catch (e: Exception) { emptyMap() }
    }

    override fun saveDeviceMapping(mapping: Map<String, String>) {
        defaults.setObject(json.encodeToString(mapping), KEY_DEVICE_MAPPING)
    }

    override fun hasShownPermissionRationale(): Boolean = defaults.boolForKey(KEY_RATIONALE_SHOWN)
    override fun setShownPermissionRationale() {
        defaults.setBool(true, KEY_RATIONALE_SHOWN)
    }

    companion object {
        private const val KEY_PROFILES = "profiles_json"
        private const val KEY_LAST_WIRED = "last_wired_profile_id"
        private const val KEY_DEVICE_MAPPING = "device_name_to_profile_id"
        private const val KEY_RATIONALE_SHOWN = "permission_rationale_shown"
    }
}