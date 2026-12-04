package com.example.dbmeter.audio

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class AndroidProfileStorage(context: Context) : ProfileStorage {
    private val prefs = context.getSharedPreferences("dbmeter_profiles", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    override fun loadProfiles(): List<HeadphoneProfile> {
        val raw = prefs.getString(KEY_PROFILES, null) ?: return emptyList()
        return try {
            json.decodeFromString(raw)
        } catch (e: Exception) {
            emptyList()
        }
    }

    override fun saveProfiles(profiles: List<HeadphoneProfile>) {
        prefs.edit().putString(KEY_PROFILES, json.encodeToString(profiles)).apply()
    }

    override fun loadLastWiredProfileId(): String? = prefs.getString(KEY_LAST_WIRED, null)
    override fun saveLastWiredProfileId(id: String?) {
        prefs.edit().putString(KEY_LAST_WIRED, id).apply()
    }

    override fun loadDeviceMapping(): Map<String, String> {
        val raw = prefs.getString(KEY_DEVICE_MAPPING, null) ?: return emptyMap()
        return try {
            json.decodeFromString(raw)
        } catch (e: Exception) {
            emptyMap()
        }
    }

    override fun saveDeviceMapping(mapping: Map<String, String>) {
        prefs.edit().putString(KEY_DEVICE_MAPPING, json.encodeToString(mapping)).apply()
    }

    override fun hasShownPermissionRationale(): Boolean = prefs.getBoolean(KEY_RATIONALE_SHOWN, false)
    override fun setShownPermissionRationale() {
        prefs.edit().putBoolean(KEY_RATIONALE_SHOWN, true).apply()
    }

    companion object {
        private const val KEY_PROFILES = "profiles_json"
        private const val KEY_LAST_WIRED = "last_wired_profile_id"
        private const val KEY_DEVICE_MAPPING = "device_name_to_profile_id"
        private const val KEY_RATIONALE_SHOWN = "permission_rationale_shown"
    }
}