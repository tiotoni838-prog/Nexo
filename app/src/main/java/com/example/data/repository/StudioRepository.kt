package com.example.data.repository

import android.graphics.Bitmap
import com.example.connectors.ConnectorRegistry
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SettingsPreferences
import com.example.data.local.StudioDao
import com.example.data.local.StudioPreferences
import com.example.data.remote.AutoEditDirectorPlan
import com.example.data.remote.CreatorPackage
import com.example.data.remote.GeminiApiClient
import com.example.media.ThumbnailGenerator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import org.json.JSONObject

class StudioRepository(
    private val dao: StudioDao,
    private val preferences: SettingsPreferences,
    private val geminiApiClient: GeminiApiClient,
    private val thumbnailGenerator: ThumbnailGenerator,
) {
    val allProjects: Flow<List<ProjectEntity>> = dao.observeAllProjects()
    val allMessages: Flow<List<ChatMessageEntity>> = dao.observeAllMessages()
    val settingsFlow: Flow<StudioPreferences> = preferences.preferencesFlow

    fun isAiKeyConfigured(): Boolean = geminiApiClient.isApiKeyConfigured()

    fun observeProject(projectId: Long): Flow<ProjectEntity?> = dao.observeProjectById(projectId)

    suspend fun getProjectById(projectId: Long): ProjectEntity? = dao.getProjectById(projectId)

    suspend fun createProject(title: String, topicPrompt: String, aspectRatioOverride: String? = null): Long {
        val prefs = preferences.preferencesFlow.first()
        val entity = ProjectEntity(
            title = title.ifBlank { "Nuevo Video" },
            topicPrompt = topicPrompt,
            aspectRatio = aspectRatioOverride ?: prefs.defaultAspectRatio,
            updatedAt = System.currentTimeMillis(),
        )
        return dao.insertProject(entity)
    }

    suspend fun updateProject(project: ProjectEntity) {
        dao.updateProject(project.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteProject(projectId: Long) {
        dao.deleteProjectById(projectId)
    }

    suspend fun autoDirectAndSaveProject(
        projectId: Long,
        videoWidth: Int,
        videoHeight: Int,
        keyFrameBitmaps: List<Bitmap>,
        keyFramesBase64: List<String>,
    ): Result<AutoEditDirectorPlan> {
        return try {
            val project = dao.getProjectById(projectId)
                ?: return Result.failure(IllegalStateException("Proyecto no encontrado."))
            val prefs = preferences.preferencesFlow.first()
            val plan = geminiApiClient.autoDirectVideoProject(
                currentTitle = project.title,
                topicPrompt = project.topicPrompt,
                videoDurationMs = project.videoDurationMs,
                videoWidth = videoWidth,
                videoHeight = videoHeight,
                creatorStyle = prefs.creatorStyle,
                defaultAspectRatio = prefs.defaultAspectRatio,
                videoKeyFramesBase64 = keyFramesBase64,
                aiDepthMode = prefs.aiDepthMode,
            )

            val selectedFrame = keyFrameBitmaps.getOrNull(plan.bestFrameIndex) ?: keyFrameBitmaps.firstOrNull()
            val selectedBase64 = keyFramesBase64.getOrNull(plan.bestFrameIndex) ?: keyFramesBase64.firstOrNull()
            val aiBytes = if (selectedFrame == null) {
                geminiApiClient.generateThumbnailImageBytes(
                    youtubeTitle = plan.youtubeTitle,
                    thumbnailConcept = plan.thumbnailConcept,
                    referenceFrameBase64 = selectedBase64,
                )
            } else {
                null
            }

            val thumbnailPath = thumbnailGenerator.createAndSaveThumbnail(
                projectId = project.id,
                headline = plan.thumbnailHeadline,
                badgeLabel = plan.recommendedAspectRatio,
                backgroundImageBytes = aiBytes,
                backgroundBitmap = selectedFrame,
                overlayHeadline = true,
            )

            dao.updateProject(
                project.copy(
                    title = plan.projectTitle.ifBlank { project.title },
                    topicPrompt = plan.topicSummary.ifBlank { project.topicPrompt },
                    trimStartMs = plan.trimStartMs,
                    trimEndMs = plan.trimEndMs,
                    aspectRatio = plan.recommendedAspectRatio,
                    removeAudio = plan.recommendedMuteAudio,
                    youtubeTitle = plan.youtubeTitle,
                    youtubeDescription = plan.youtubeDescription,
                    youtubeTags = plan.youtubeTags,
                    narrationScript = plan.narrationScript,
                    thumbnailConcept = plan.thumbnailConcept,
                    thumbnailPath = thumbnailPath,
                    aiEditSummary = plan.editRationale,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            Result.success(plan)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun regenerateThumbnailImage(
        projectId: Long,
        headline: String,
        referenceFrameBitmap: Bitmap?,
        referenceFrameBase64: String?,
    ): Result<String> {
        return try {
            val project = dao.getProjectById(projectId)
                ?: return Result.failure(IllegalStateException("Proyecto no encontrado."))
            val aiBytes = geminiApiClient.generateThumbnailImageBytes(
                youtubeTitle = project.youtubeTitle.ifBlank { project.title },
                thumbnailConcept = project.thumbnailConcept.ifBlank { project.topicPrompt },
                referenceFrameBase64 = referenceFrameBase64,
            )
            val thumbPath = thumbnailGenerator.createAndSaveThumbnail(
                projectId = project.id,
                headline = headline.ifBlank { project.youtubeTitle.take(28) },
                badgeLabel = project.aspectRatio,
                backgroundImageBytes = aiBytes,
                backgroundBitmap = if (aiBytes == null) referenceFrameBitmap else null,
                overlayHeadline = true,
            )
            dao.updateProject(
                project.copy(
                    thumbnailPath = thumbPath,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            Result.success(thumbPath)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun generateAndSaveCreatorPackage(
        projectId: Long,
        videoKeyFramesBase64: List<String>,
        fallbackBitmap: Bitmap? = null,
    ): Result<CreatorPackage> {
        return try {
            val project = dao.getProjectById(projectId)
                ?: return Result.failure(IllegalStateException("Proyecto no encontrado."))
            val prefs = preferences.preferencesFlow.first()
            val pkg = geminiApiClient.generateCreatorPackage(
                projectTitle = project.title,
                topicPrompt = project.topicPrompt.ifBlank { project.title },
                aspectRatio = project.aspectRatio,
                creatorStyle = prefs.creatorStyle,
                videoKeyFramesBase64 = videoKeyFramesBase64,
                aiDepthMode = prefs.aiDepthMode,
            )
            val thumbPath = if (project.thumbnailPath == null) {
                thumbnailGenerator.createAndSaveThumbnail(
                    projectId = project.id,
                    headline = pkg.youtubeTitle.split(" ").take(4).joinToString(" "),
                    badgeLabel = project.aspectRatio,
                    backgroundBitmap = fallbackBitmap,
                    overlayHeadline = true,
                )
            } else {
                project.thumbnailPath
            }
            dao.updateProject(
                project.copy(
                    youtubeTitle = pkg.youtubeTitle,
                    youtubeDescription = pkg.youtubeDescription,
                    youtubeTags = pkg.youtubeTags,
                    narrationScript = pkg.narrationScript,
                    thumbnailConcept = pkg.thumbnailConcept,
                    thumbnailPath = thumbPath,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            Result.success(pkg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun streamCopilotMessage(
        prompt: String,
        imageBase64: String?,
        personaMode: String,
    ): Flow<String> = flow {
        val prefs = preferences.preferencesFlow.first()
        val historySnapshot = dao.getAllMessagesSnapshot()
        val displayPrompt = if (!imageBase64.isNullOrBlank()) {
            "[Imagen adjunta] $prompt"
        } else {
            prompt
        }
        dao.insertMessage(
            ChatMessageEntity(
                role = "user",
                content = displayPrompt,
                timestamp = System.currentTimeMillis(),
            )
        )

        val accumulated = StringBuilder()
        geminiApiClient.streamChatTurn(
            history = historySnapshot,
            userPrompt = prompt,
            imageBase64 = imageBase64,
            creatorStyle = prefs.creatorStyle,
            personaMode = personaMode,
            aiDepthMode = prefs.aiDepthMode,
        ).collect { delta ->
            accumulated.append(delta)
            emit(accumulated.toString())
        }

        val rawReply = accumulated.toString().trim()
        if (rawReply.isNotEmpty()) {
            val parsed = ConnectorRegistry.parseConnectorsAndCleanText(rawReply, prompt)
            val finalToStore = if (!rawReply.contains("[[CONNECTOR:") && parsed.connectors.isNotEmpty()) {
                val tags = parsed.connectors.joinToString("\n") { spec ->
                    val json = JSONObject().apply {
                        put("name", spec.name)
                        put("category", spec.category)
                        put("url", spec.url)
                        put("tagline", spec.tagline)
                        put("supportsVideoStudio", spec.supportsVideoStudio)
                        spec.secondaryUrl?.let { put("secondaryUrl", it) }
                        spec.secondaryLabel?.let { put("secondaryLabel", it) }
                    }
                    "[[CONNECTOR:$json]]"
                }
                "$rawReply\n\n$tags"
            } else {
                rawReply
            }
            dao.insertMessage(
                ChatMessageEntity(
                    role = "assistant",
                    content = finalToStore,
                    timestamp = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun clearChatHistory() {
        dao.clearAllMessages()
    }

    suspend fun updateDefaultAspectRatio(ratio: String) = preferences.setDefaultAspectRatio(ratio)
    suspend fun updateTtsSpeechRate(rate: Float) = preferences.setTtsSpeechRate(rate)
    suspend fun updateCreatorStyle(style: String) = preferences.setCreatorStyle(style)
    suspend fun updateAiDepthMode(mode: String) = preferences.setAiDepthMode(mode)
    suspend fun updateUpdateChannel(channel: String) = preferences.setUpdateChannel(channel)
    suspend fun updateRemoteManifestUrl(url: String) = preferences.setRemoteManifestUrl(url)
    suspend fun toggleConnectorActive(connectorId: String) = preferences.toggleConnectorActive(connectorId)
    suspend fun markConnectorActive(connectorId: String) = preferences.markConnectorActive(connectorId)
}
