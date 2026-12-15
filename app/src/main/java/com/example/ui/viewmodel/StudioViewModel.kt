package com.example.ui.viewmodel

import android.content.Intent
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ProjectEntity
import com.example.data.repository.StudioRepository
import com.example.media.ExportState
import com.example.media.ThumbnailGenerator
import com.example.media.VideoExportManager
import com.example.media.VoiceNarrationManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "StudioViewModel"

sealed interface AiPackageUiState {
    data object Idle : AiPackageUiState
    data class Loading(val statusMessage: String) : AiPackageUiState
    data class Success(val message: String = "IA aplicada con éxito") : AiPackageUiState
    data class Error(val message: String) : AiPackageUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class StudioViewModel(
    private val repository: StudioRepository,
    private val videoExportManager: VideoExportManager,
    private val voiceNarrationManager: VoiceNarrationManager,
    private val thumbnailGenerator: ThumbnailGenerator,
) : ViewModel() {

    val projects: StateFlow<List<ProjectEntity>> = repository.allProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    private val _selectedProjectId = MutableStateFlow<Long?>(null)

    val activeProject: StateFlow<ProjectEntity?> = _selectedProjectId
        .filterNotNull()
        .flatMapLatest { id -> repository.observeProject(id) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null,
        )

    private val _frameStrip = MutableStateFlow<List<Bitmap>>(emptyList())
    val frameStrip: StateFlow<List<Bitmap>> = _frameStrip.asStateFlow()

    private val _thumbnailBitmap = MutableStateFlow<Bitmap?>(null)
    val thumbnailBitmap: StateFlow<Bitmap?> = _thumbnailBitmap.asStateFlow()

    private val _aiState = MutableStateFlow<AiPackageUiState>(AiPackageUiState.Idle)
    val aiState: StateFlow<AiPackageUiState> = _aiState.asStateFlow()

    private val _isImportingVideo = MutableStateFlow(false)
    val isImportingVideo: StateFlow<Boolean> = _isImportingVideo.asStateFlow()

    private val _gallerySaveMessage = MutableStateFlow<String?>(null)
    val gallerySaveMessage: StateFlow<String?> = _gallerySaveMessage.asStateFlow()

    val exportState: StateFlow<ExportState> = videoExportManager.exportState
    val isTtsReady: StateFlow<Boolean> = voiceNarrationManager.isReady
    val isTtsSpeaking: StateFlow<Boolean> = voiceNarrationManager.isSpeaking

    val isAiKeyConfigured: Boolean
        get() = repository.isAiKeyConfigured()

    private var lastLoadedVideoUri: String? = null
    private var lastLoadedThumbPath: String? = null

    init {
        viewModelScope.launch {
            videoExportManager.exportState.collect { state ->
                if (state is ExportState.Completed) {
                    val target = repository.getProjectById(state.projectId) ?: return@collect
                    repository.updateProject(target.copy(exportedFilePath = state.filePath))
                }
            }
        }

        viewModelScope.launch {
            activeProject.collect { project ->
                val uri = project?.sourceVideoUri
                if (uri != null && project.videoDurationMs > 0L) {
                    if (uri != lastLoadedVideoUri) {
                        lastLoadedVideoUri = uri
                        _frameStrip.value = videoExportManager.extractFrameStrip(
                            uriString = uri,
                            durationMs = project.videoDurationMs,
                            count = 6,
                        )
                    }
                } else {
                    lastLoadedVideoUri = null
                    _frameStrip.value = emptyList()
                }

                val thumbPath = project?.thumbnailPath
                if (thumbPath != null) {
                    if (thumbPath != lastLoadedThumbPath) {
                        lastLoadedThumbPath = thumbPath
                        _thumbnailBitmap.value = videoExportManager.loadSavedThumbnailBitmap(thumbPath)
                    }
                } else {
                    lastLoadedThumbPath = null
                    _thumbnailBitmap.value = null
                }
            }
        }
    }

    suspend fun loadCardThumbnail(project: ProjectEntity): Bitmap? {
        project.thumbnailPath?.let { path ->
            videoExportManager.loadSavedThumbnailBitmap(path)?.let { return it }
        }
        return project.sourceVideoUri?.let { videoExportManager.extractThumbnailBitmap(it) }
    }

    fun selectProject(projectId: Long) {
        if (_selectedProjectId.value != projectId) {
            lastLoadedVideoUri = null
            lastLoadedThumbPath = null
        }
        _selectedProjectId.value = projectId
        _aiState.value = AiPackageUiState.Idle
        _gallerySaveMessage.value = null
        videoExportManager.resetState()
    }

    fun createProject(
        title: String,
        topicPrompt: String,
        aspectRatioOverride: String? = null,
        onCreated: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val id = repository.createProject(title.trim(), topicPrompt.trim(), aspectRatioOverride)
            _selectedProjectId.value = id
            onCreated(id)
        }
    }

    fun deleteProject(projectId: Long) {
        viewModelScope.launch {
            repository.getProjectById(projectId)?.let { videoExportManager.cleanupProjectFiles(it) }
            repository.deleteProject(projectId)
        }
    }

    fun updateTitleAndTopic(title: String, topicPrompt: String) {
        val current = activeProject.value ?: return
        if (current.title == title && current.topicPrompt == topicPrompt) return
        viewModelScope.launch {
            repository.updateProject(current.copy(title = title, topicPrompt = topicPrompt))
        }
    }

    fun attachVideoUri(uriString: String) {
        val current = activeProject.value ?: return
        viewModelScope.launch {
            _isImportingVideo.value = true
            try {
                val persistedUri = videoExportManager.persistPickedVideo(uriString, current.id)
                val probe = videoExportManager.probeVideoMetadata(persistedUri)
                lastLoadedVideoUri = null
                repository.updateProject(
                    current.copy(
                        sourceVideoUri = persistedUri,
                        videoDurationMs = probe.durationMs,
                        trimStartMs = 0L,
                        trimEndMs = probe.durationMs,
                        exportedFilePath = null,
                    )
                )
            } finally {
                _isImportingVideo.value = false
            }
        }
    }

    fun updateTrimRange(startMs: Long, endMs: Long) {
        val current = activeProject.value ?: return
        viewModelScope.launch {
            repository.updateProject(
                current.copy(
                    trimStartMs = startMs.coerceAtLeast(0L),
                    trimEndMs = endMs.coerceAtLeast(startMs),
                )
            )
        }
    }

    fun updateAspectRatio(aspectRatio: String) {
        val current = activeProject.value ?: return
        viewModelScope.launch {
            repository.updateProject(current.copy(aspectRatio = aspectRatio))
        }
    }

    fun updateRemoveAudio(removeAudio: Boolean) {
        val current = activeProject.value ?: return
        viewModelScope.launch {
            repository.updateProject(current.copy(removeAudio = removeAudio))
        }
    }

    fun updateMonetizationPrepared(prepared: Boolean) {
        val current = activeProject.value ?: return
        viewModelScope.launch {
            repository.updateProject(current.copy(monetizationPrepared = prepared))
        }
    }

    fun updateMetadata(
        youtubeTitle: String,
        youtubeDescription: String,
        youtubeTags: String,
        narrationScript: String,
    ) {
        val current = activeProject.value ?: return
        if (
            current.youtubeTitle == youtubeTitle &&
            current.youtubeDescription == youtubeDescription &&
            current.youtubeTags == youtubeTags &&
            current.narrationScript == narrationScript
        ) return
        viewModelScope.launch {
            repository.updateProject(
                current.copy(
                    youtubeTitle = youtubeTitle,
                    youtubeDescription = youtubeDescription,
                    youtubeTags = youtubeTags,
                    narrationScript = narrationScript,
                )
            )
        }
    }

    fun autoEditAndFillProject(autoExport: Boolean) {
        val current = activeProject.value ?: return
        viewModelScope.launch {
            try {
                val probe = if (current.sourceVideoUri != null) {
                    _aiState.value = AiPackageUiState.Loading("Analizando video y extrayendo escenas...")
                    videoExportManager.probeVideoMetadata(current.sourceVideoUri)
                } else {
                    null
                }

                val keyFrameBitmaps = if (current.sourceVideoUri != null) {
                    videoExportManager.extractKeyFramesForDirector(
                        uriString = current.sourceVideoUri,
                        durationMs = probe?.durationMs ?: current.videoDurationMs,
                        count = 6,
                    )
                } else {
                    emptyList()
                }
                val keyFramesBase64 = videoExportManager.bitmapsToBase64List(keyFrameBitmaps)

                _aiState.value = AiPackageUiState.Loading("IA decidiendo cortes, formato, miniatura y SEO...")

                val result = repository.autoDirectAndSaveProject(
                    projectId = current.id,
                    videoWidth = probe?.width ?: 1920,
                    videoHeight = probe?.height ?: 1080,
                    keyFrameBitmaps = keyFrameBitmaps,
                    keyFramesBase64 = keyFramesBase64,
                )

                result.fold(
                    onSuccess = { plan ->
                        _aiState.value = AiPackageUiState.Success(
                            "Listo: video editado, miniatura 1280×720 y campos SEO completados."
                        )
                        if (autoExport && current.sourceVideoUri != null) {
                            videoExportManager.startExport(
                                projectId = current.id,
                                sourceUri = current.sourceVideoUri,
                                trimStartMs = plan.trimStartMs,
                                trimEndMs = plan.trimEndMs,
                                aspectRatio = plan.recommendedAspectRatio,
                                removeAudio = plan.recommendedMuteAudio,
                            )
                        }
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        Log.e(TAG, "Auto-edit failed", error)
                        _aiState.value = AiPackageUiState.Error(
                            error.localizedMessage ?: "No se pudo completar la auto-edición."
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun regenerateThumbnailWithAi() {
        val current = activeProject.value ?: return
        viewModelScope.launch {
            _aiState.value = AiPackageUiState.Loading("Generando imagen de miniatura 1280×720...")
            val frameBmp = if (current.sourceVideoUri != null) {
                videoExportManager.extractThumbnailBitmap(current.sourceVideoUri, (current.trimStartMs + 500L) * 1000L)
            } else {
                null
            }
            val frameBase64 = frameBmp?.let { videoExportManager.bitmapsToBase64List(listOf(it)).firstOrNull() }
            val headline = current.youtubeTitle
                .split(Regex("\\s+"))
                .filter { it.isNotBlank() }
                .take(4)
                .joinToString(" ")
                .ifBlank { current.title }

            val result = repository.regenerateThumbnailImage(
                projectId = current.id,
                headline = headline,
                referenceFrameBitmap = frameBmp,
                referenceFrameBase64 = frameBase64,
            )
            result.fold(
                onSuccess = {
                    _aiState.value = AiPackageUiState.Success("Nueva miniatura 1280×720 generada.")
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    _aiState.value = AiPackageUiState.Error(
                        error.localizedMessage ?: "No se pudo regenerar la miniatura."
                    )
                }
            )
        }
    }

    fun generateCreatorPackage() {
        val current = activeProject.value ?: return
        viewModelScope.launch {
            try {
                val keyFrames = if (current.sourceVideoUri != null) {
                    _aiState.value = AiPackageUiState.Loading("Analizando fotogramas del video...")
                    videoExportManager.extractKeyFramesBase64(
                        uriString = current.sourceVideoUri,
                        trimStartMs = current.trimStartMs,
                        trimEndMs = current.trimEndMs,
                        durationMs = current.videoDurationMs,
                        count = 4,
                    )
                } else {
                    emptyList()
                }
                val fallbackBmp = current.sourceVideoUri?.let {
                    videoExportManager.extractThumbnailBitmap(it, (current.trimStartMs + 400L) * 1000L)
                }

                _aiState.value = AiPackageUiState.Loading(
                    if (keyFrames.isNotEmpty()) {
                        "Creando guion y SEO con Gemini Vision..."
                    } else {
                        "Creando guion y paquete SEO con Gemini..."
                    }
                )

                val result = repository.generateAndSaveCreatorPackage(
                    projectId = current.id,
                    videoKeyFramesBase64 = keyFrames,
                    fallbackBitmap = fallbackBmp,
                )
                result.fold(
                    onSuccess = {
                        _aiState.value = AiPackageUiState.Success("Guion, SEO y miniatura generados.")
                    },
                    onFailure = { error ->
                        if (error is CancellationException) throw error
                        Log.e(TAG, "Failed generating creator package", error)
                        _aiState.value = AiPackageUiState.Error(
                            error.localizedMessage ?: "No se pudo generar el paquete con IA."
                        )
                    }
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun saveThumbnailToGallery() {
        val current = activeProject.value ?: return
        val path = current.thumbnailPath ?: return
        viewModelScope.launch {
            val res = thumbnailGenerator.saveThumbnailToGallery(
                filePath = path,
                title = current.youtubeTitle.ifBlank { current.title },
            )
            res.fold(
                onSuccess = { msg -> _gallerySaveMessage.value = msg },
                onFailure = { err -> _gallerySaveMessage.value = err.localizedMessage ?: "Error al guardar imagen." },
            )
        }
    }

    fun clearGalleryMessage() {
        _gallerySaveMessage.value = null
    }

    fun toggleNarrationPlayback(script: String) {
        if (voiceNarrationManager.isSpeaking.value) {
            voiceNarrationManager.stop()
            return
        }
        viewModelScope.launch {
            val prefs = repository.settingsFlow.first()
            voiceNarrationManager.speak(script, prefs.ttsSpeechRate)
        }
    }

    fun stopNarration() {
        voiceNarrationManager.stop()
    }

    fun exportProjectVideo() {
        val current = activeProject.value ?: return
        val uri = current.sourceVideoUri ?: return
        videoExportManager.startExport(
            projectId = current.id,
            sourceUri = uri,
            trimStartMs = current.trimStartMs,
            trimEndMs = current.trimEndMs,
            aspectRatio = current.aspectRatio,
            removeAudio = current.removeAudio,
        )
    }

    fun cancelVideoExport() {
        videoExportManager.cancelExport()
    }

    fun buildYouTubePublishIntent(filePath: String, title: String, description: String): Intent {
        return videoExportManager.buildYouTubePublishIntent(filePath, title, description)
    }

    fun buildThumbnailShareIntent(filePath: String, title: String): Intent {
        return thumbnailGenerator.buildThumbnailShareIntent(filePath, title)
    }

    override fun onCleared() {
        super.onCleared()
        voiceNarrationManager.shutdown()
    }
}
