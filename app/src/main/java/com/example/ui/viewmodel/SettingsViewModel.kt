package com.example.ui.viewmodel

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.StudioPreferences
import com.example.data.repository.StudioRepository
import com.example.media.VoiceNarrationManager
import com.example.updates.AppUpdateCoordinator
import com.example.updates.AppUpdateUiState
import com.google.android.play.core.appupdate.AppUpdateInfo
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: StudioRepository,
    private val voiceNarrationManager: VoiceNarrationManager,
    private val appUpdateCoordinator: AppUpdateCoordinator,
) : ViewModel() {

    val preferences: StateFlow<StudioPreferences> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StudioPreferences(),
        )

    val updateState: StateFlow<AppUpdateUiState> = appUpdateCoordinator.updateState

    val currentVersionInfo: Pair<String, Long> = appUpdateCoordinator.getCurrentVersionInfo()

    val isAiKeyConfigured: Boolean
        get() = repository.isAiKeyConfigured()

    val isTtsReady: StateFlow<Boolean> = voiceNarrationManager.isReady
    val isTtsSpeaking: StateFlow<Boolean> = voiceNarrationManager.isSpeaking

    fun setDefaultAspectRatio(ratio: String) {
        viewModelScope.launch { repository.updateDefaultAspectRatio(ratio) }
    }

    fun setTtsSpeechRate(rate: Float) {
        viewModelScope.launch { repository.updateTtsSpeechRate(rate) }
    }

    fun setCreatorStyle(style: String) {
        viewModelScope.launch { repository.updateCreatorStyle(style) }
    }

    fun setAiDepthMode(mode: String) {
        viewModelScope.launch { repository.updateAiDepthMode(mode) }
    }

    fun setUpdateChannel(channel: String) {
        viewModelScope.launch { repository.updateUpdateChannel(channel) }
    }

    fun setRemoteManifestUrl(url: String) {
        viewModelScope.launch { repository.updateRemoteManifestUrl(url) }
    }

    fun checkForUpdates(userInitiated: Boolean) {
        viewModelScope.launch {
            val prefs = repository.settingsFlow.first()
            appUpdateCoordinator.checkForUpdates(
                updateChannel = prefs.updateChannel,
                remoteManifestUrl = prefs.remoteManifestUrl,
                userInitiated = userInitiated,
            )
        }
    }

    fun previewUpdateDialog() {
        appUpdateCoordinator.triggerPreviewDialog(preferences.value.remoteManifestUrl)
    }

    fun startPlayUpdate(activity: Activity, info: AppUpdateInfo) {
        appUpdateCoordinator.startPlayFlexibleUpdate(activity, info)
    }

    fun completePlayUpdate() {
        appUpdateCoordinator.completePlayUpdate()
    }

    fun dismissUpdatePrompt() {
        appUpdateCoordinator.dismissPrompt()
    }

    fun testTtsVoice() {
        if (voiceNarrationManager.isSpeaking.value) {
            voiceNarrationManager.stop()
        } else {
            voiceNarrationManager.speak(
                "Hola, así sonará tu narración profesional en Aether Studio.",
                preferences.value.ttsSpeechRate,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        appUpdateCoordinator.cleanup()
    }
}
