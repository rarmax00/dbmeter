package com.example.dbmeter.audio

interface ProfileStorage {
    fun loadProfiles(): List<HeadphoneProfile>
    fun saveProfiles(profiles: List<HeadphoneProfile>)
    fun loadLastWiredProfileId(): String?
    fun saveLastWiredProfileId(id: String?)
    fun loadDeviceMapping(): Map<String, String>
    fun saveDeviceMapping(mapping: Map<String, String>)
    fun hasShownPermissionRationale(): Boolean
    fun setShownPermissionRationale()
}