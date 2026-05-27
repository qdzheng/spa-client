package com.zane.fwknopclient.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.zane.fwknopclient.model.SpaProfile
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ProfileRepository(private val context: Context) {

    private val sharedPreferences: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "encrypted_profiles",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    private val json = Json { ignoreUnknownKeys = true }

    fun getProfiles(): List<SpaProfile> {
        val jsonString = sharedPreferences.getString(KEY_PROFILES, null) ?: return emptyList()
        return try {
            json.decodeFromString<List<SpaProfile>>(jsonString)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveProfiles(profiles: List<SpaProfile>) {
        val jsonString = json.encodeToString(profiles)
        sharedPreferences.edit().putString(KEY_PROFILES, jsonString).apply()
    }

    fun addProfile(profile: SpaProfile) {
        val profiles = getProfiles().toMutableList()
        profiles.add(profile)
        saveProfiles(profiles)
    }

    fun updateProfile(profile: SpaProfile) {
        val profiles = getProfiles().toMutableList()
        val index = profiles.indexOfFirst { it.id == profile.id }
        if (index != -1) {
            profiles[index] = profile
            saveProfiles(profiles)
        }
    }

    fun deleteProfile(profileId: String) {
        val profiles = getProfiles().toMutableList()
        profiles.removeAll { it.id == profileId }
        saveProfiles(profiles)
        if (getDefaultProfileId() == profileId) {
            setDefaultProfileId(null)
        }
    }

    fun getDefaultProfileId(): String? {
        return sharedPreferences.getString(KEY_DEFAULT_PROFILE_ID, null)
    }

    fun setDefaultProfileId(id: String?) {
        if (id == null) {
            sharedPreferences.edit().remove(KEY_DEFAULT_PROFILE_ID).apply()
        } else {
            sharedPreferences.edit().putString(KEY_DEFAULT_PROFILE_ID, id).apply()
        }
    }

    companion object {
        private const val KEY_PROFILES = "profiles_list"
        private const val KEY_DEFAULT_PROFILE_ID = "default_profile_id"
    }
}
