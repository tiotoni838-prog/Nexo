package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ChatMessageEntity
import com.example.data.local.StudioPreferences
import com.example.data.repository.StudioRepository
import com.example.media.VideoExportManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "CopilotViewModel"

sealed interface CopilotUiState {
    data object Idle : CopilotUiState
    data object Loading : CopilotUiState
    data class Streaming(val partialText: String) : CopilotUiState
    data class Error(val message: String) : CopilotUiState
}

class CopilotViewModel(
    private val repository: StudioRepository,
    private val videoExportManager: VideoExportManager,
) : ViewModel() {

    val messages: StateFlow<List<ChatMessageEntity>> = repository.allMessages
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    val preferences: StateFlow<StudioPreferences> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = StudioPreferences(),
        )

    private val _uiState = MutableStateFlow<CopilotUiState>(CopilotUiState.Idle)
    val uiState: StateFlow<CopilotUiState> = _uiState.asStateFlow()

    private val _personaMode = MutableStateFlow("Asistente General")
    val personaMode: StateFlow<String> = _personaMode.asStateFlow()

    private val _attachedImageUri = MutableStateFlow<String?>(null)
    val attachedImageUri: StateFlow<String?> = _attachedImageUri.asStateFlow()

    val isAiKeyConfigured: Boolean
        get() = repository.isAiKeyConfigured()

    fun setPersonaMode(mode: String) {
        _personaMode.value = mode
    }

    fun setAiDepthMode(mode: String) {
        viewModelScope.launch { repository.updateAiDepthMode(mode) }
    }

    fun toggleConnectorActive(connectorId: String) {
        viewModelScope.launch { repository.toggleConnectorActive(connectorId) }
    }

    fun markConnectorActive(connectorId: String) {
        viewModelScope.launch { repository.markConnectorActive(connectorId) }
    }

    fun attachImage(uriString: String?) {
        _attachedImageUri.value = uriString
    }

    fun sendMessage(prompt: String) {
        val trimmed = prompt.trim()
        val hasImage = _attachedImageUri.value != null
        if ((trimmed.isEmpty() && !hasImage) || _uiState.value is CopilotUiState.Loading || _uiState.value is CopilotUiState.Streaming) {
            return
        }

        val effectivePrompt = trimmed.ifEmpty { "Analiza esta imagen en detalle y dime qué puedo mejorar o crear con ella." }
        val imageUri = _attachedImageUri.value
        _attachedImageUri.value = null

        viewModelScope.launch {
            _uiState.value = CopilotUiState.Loading
            try {
                val imageBase64 = if (imageUri != null) {
                    videoExportManager.encodeImageUriToBase64(imageUri)
                } else {
                    null
                }
                repository.streamCopilotMessage(
                    prompt = effectivePrompt,
                    imageBase64 = imageBase64,
                    personaMode = _personaMode.value,
                ).collect { accumulated ->
                    _uiState.value = CopilotUiState.Streaming(accumulated)
                }
                _uiState.value = CopilotUiState.Idle
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Copilot streaming failed", e)
                _uiState.value = CopilotUiState.Error(
                    e.localizedMessage ?: "No se pudo obtener respuesta de Aether IA."
                )
            }
        }
    }

    fun dismissError() {
        _uiState.value = CopilotUiState.Idle
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearChatHistory()
            _uiState.value = CopilotUiState.Idle
        }
    }
}
