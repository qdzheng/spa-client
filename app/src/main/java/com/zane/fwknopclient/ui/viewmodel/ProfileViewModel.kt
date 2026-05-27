package com.zane.fwknopclient.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.zane.fwknopclient.data.ProfileRepository
import com.zane.fwknopclient.model.SpaProfile
import com.zane.fwknopclient.spa.SpaSender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface KnockState {
    object Idle : KnockState
    object ResolvingIp : KnockState
    object SendingPacket : KnockState
    data class Success(val message: String) : KnockState
    data class Error(val error: String) : KnockState
}

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = ProfileRepository(application.applicationContext)

    private val _profiles = MutableStateFlow<List<SpaProfile>>(emptyList())
    val profiles: StateFlow<List<SpaProfile>> = _profiles.asStateFlow()

    private val _defaultProfileId = MutableStateFlow<String?>(null)
    val defaultProfileId: StateFlow<String?> = _defaultProfileId.asStateFlow()

    // Tracks knock states for profiles by profileId
    private val _knockStates = MutableStateFlow<Map<String, KnockState>>(emptyMap())
    val knockStates: StateFlow<Map<String, KnockState>> = _knockStates.asStateFlow()

    init {
        loadProfiles()
    }

    fun loadProfiles() {
        viewModelScope.launch {
            _profiles.value = repository.getProfiles()
            _defaultProfileId.value = repository.getDefaultProfileId()
        }
    }

    fun saveProfile(profile: SpaProfile) {
        viewModelScope.launch {
            if (profile.id.isBlank() || _profiles.value.none { it.id == profile.id }) {
                repository.addProfile(profile)
            } else {
                repository.updateProfile(profile)
            }
            loadProfiles()
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            repository.deleteProfile(profileId)
            loadProfiles()
        }
    }

    fun setDefaultProfile(profileId: String?) {
        viewModelScope.launch {
            repository.setDefaultProfileId(profileId)
            _defaultProfileId.value = profileId
        }
    }

    fun triggerKnock(profile: SpaProfile, promptIpProvider: suspend () -> String?) {
        viewModelScope.launch {
            val profileId = profile.id
            updateKnockState(profileId, KnockState.ResolvingIp)

            val resolvedIp = when (profile.sourceIpMode) {
                "Prompt" -> {
                    val userIp = promptIpProvider()
                    if (userIp.isNullOrBlank()) {
                        updateKnockState(profileId, KnockState.Error("Knock cancelled: Source IP not provided"))
                        return@launch
                    }
                    userIp
                }
                else -> {
                    SpaSender.resolveSourceIp(profile.sourceIpMode, profile.customSourceIp)
                }
            }

            updateKnockState(profileId, KnockState.SendingPacket)
            val result = SpaSender.sendKnock(profile, resolvedIp)
            
            result.fold(
                onSuccess = { msg ->
                    updateKnockState(profileId, KnockState.Success(msg))
                },
                onFailure = { err ->
                    updateKnockState(profileId, KnockState.Error(err.message ?: "Unknown error occurred"))
                }
            )
        }
    }

    fun clearKnockState(profileId: String) {
        _knockStates.value = _knockStates.value.toMutableMap().apply {
            remove(profileId)
        }
    }

    private fun updateKnockState(profileId: String, state: KnockState) {
        _knockStates.value = _knockStates.value.toMutableMap().apply {
            put(profileId, state)
        }
    }
}
