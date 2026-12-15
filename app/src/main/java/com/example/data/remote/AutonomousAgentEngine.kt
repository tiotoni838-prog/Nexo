package com.example.data.remote

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.AgentRunEntity
import com.example.data.local.AgentStepEntity
import com.example.data.local.ArtifactEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SettingsPreferences
import com.example.data.local.StudioDao
import com.example.media.ThumbnailGenerator
import com.example.media.VideoExportManager
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class AutonomousAgentEngine(
    private val context: Context,
    private val dao: StudioDao,
    private val preferences: SettingsPreferences,
    private val geminiApiClient: GeminiApiClient,
    private val webFetchTool: WebFetchTool,
    private val thumbnailGenerator: ThumbnailGenerator,
    private val videoExportManager: VideoExportManager,
) {
    suspend fun executeGoal(
        goal: String,
        attachedMediaUri: String? = null,
        isVideoAttachment: Boolean = false,
        continueRunId: Long? = null,
        onRunCreated: (Long) -> Unit,
    ): Long {
        val prefs = preferences.preferencesFlow.first()

        val existingRun = continueRunId?.let { dao.getAgentRunById(it) }
        val existingSteps = if (existingRun != null) dao.getStepsForRunSnapshot(existingRun.id) else emptyList()

        val runId: Long
        var runEntity: AgentRunEntity
        if (existingRun != null) {
            runId = existingRun.id
            runEntity = existingRun.copy(
                status = "RUNNING",
                summary = "Continuando misión con seguimiento...",
            )
            dao.updateAgentRun(runEntity)
        } else {
            val insertedId = dao.insertAgentRun(
                AgentRunEntity(
                    goal = goal,
                    status = "RUNNING",
                    summary = "Planificando estrategia autónoma...",
                )
            )
            runId = insertedId
            runEntity = AgentRunEntity(
                id = runId,
                goal = goal,
                status = "RUNNING",
                summary = "Planificando estrategia autónoma...",
            )
        }
        onRunCreated(runId)

        val accumulatedContext = StringBuilder()
        if (existingSteps.isNotEmpty()) {
            existingSteps.forEach { prev ->
                if (prev.outputText.isNotBlank()) {
                    accumulatedContext.append("\n\n[Paso previo: ${prev.title}]\n")
                        .append(prev.outputText.take(1600))
                }
            }
        }

        val attachedImageBase64 = if (attachedMediaUri != null && !isVideoAttachment) {
            videoExportManager.encodeImageUriToBase64(attachedMediaUri)
        } else {
            null
        }

        try {
            val plannedSteps = geminiApiClient.planAutonomousTask(
                goal = goal,
                aiDepthMode = prefs.aiDepthMode,
                hasAttachedVideo = attachedMediaUri != null && isVideoAttachment,
                hasAttachedImage = attachedImageBase64 != null,
                priorContext = accumulatedContext.toString(),
            )
            val baseIndex = existingSteps.size
            val stepEntities = plannedSteps.mapIndexed { index, dto ->
                val entity = AgentStepEntity(
                    runId = runId,
                    stepIndex = baseIndex + index,
                    title = dto.title.ifBlank { "Paso ${baseIndex + index + 1}" },
                    toolType = dto.toolType,
                    instruction = dto.instruction,
                    status = "PENDING",
                )
                val stepId = dao.insertAgentStep(entity)
                entity.copy(id = stepId)
            }.toMutableList()

            for (i in stepEntities.indices) {
                var currentStep = stepEntities[i].copy(status = "RUNNING")
                dao.updateAgentStep(currentStep)

                try {
                    when (currentStep.toolType) {
                        "WEB_SEARCH" -> {
                            val result = geminiApiClient.runGroundedSearchStep(
                                instruction = currentStep.instruction,
                                priorContext = accumulatedContext.toString(),
                                aiDepthMode = prefs.aiDepthMode,
                            )
                            val sourcesJson = encodeSources(result.sources)
                            currentStep = currentStep.copy(
                                status = "COMPLETED",
                                outputText = result.text,
                                sourcesJson = sourcesJson,
                            )
                            accumulatedContext.append("\n\n[Investigación Web: ${currentStep.title}]\n")
                                .append(result.text)
                        }

                        "WEB_READ" -> {
                            val urlMatch = Regex("https?://[^\\s\"'<>]+").find(currentStep.instruction)?.value
                                ?: Regex("https?://[^\\s\"'<>]+").find(goal)?.value

                            if (urlMatch != null) {
                                val pageResult = webFetchTool.fetchUrl(urlMatch)
                                val page = pageResult.getOrElse { err ->
                                    throw IllegalStateException(err.localizedMessage ?: "No se pudo leer la URL.")
                                }
                                val summary = geminiApiClient.runAnalysisStep(
                                    instruction = "Extrae los puntos clave, datos y estructura útil de esta página (${page.url}) para el objetivo: $goal\n\nContenido de la página:\n${page.readableText}",
                                    priorContext = accumulatedContext.toString(),
                                    aiDepthMode = prefs.aiDepthMode,
                                    attachedImageBase64 = attachedImageBase64,
                                )
                                val sourcesJson = encodeSources(listOf(GroundedSource(page.title, page.url)))
                                currentStep = currentStep.copy(
                                    status = "COMPLETED",
                                    outputText = summary,
                                    sourcesJson = sourcesJson,
                                )
                                accumulatedContext.append("\n\n[Lectura de ${page.url}]\n").append(summary)
                            } else {
                                val fallback = geminiApiClient.runGroundedSearchStep(
                                    instruction = currentStep.instruction,
                                    priorContext = accumulatedContext.toString(),
                                    aiDepthMode = prefs.aiDepthMode,
                                )
                                currentStep = currentStep.copy(
                                    status = "COMPLETED",
                                    outputText = fallback.text,
                                    sourcesJson = encodeSources(fallback.sources),
                                )
                                accumulatedContext.append("\n\n[Investigación: ${currentStep.title}]\n").append(fallback.text)
                            }
                        }

                        "CREATE_VIDEO_PROJECT" -> {
                            val newProjectId = dao.insertProject(
                                ProjectEntity(
                                    title = currentStep.title,
                                    topicPrompt = goal,
                                    aspectRatio = prefs.defaultAspectRatio,
                                    updatedAt = System.currentTimeMillis(),
                                )
                            )

                            val hasVideo = attachedMediaUri != null && isVideoAttachment
                            val persistedUri = if (hasVideo && attachedMediaUri != null) {
                                videoExportManager.persistPickedVideo(attachedMediaUri, newProjectId)
                            } else {
                                null
                            }
                            val probe = if (persistedUri != null) {
                                videoExportManager.probeVideoMetadata(persistedUri)
                            } else {
                                null
                            }
                            val keyFrameBitmaps = if (persistedUri != null && probe != null) {
                                videoExportManager.extractKeyFramesForDirector(
                                    uriString = persistedUri,
                                    durationMs = probe.durationMs,
                                    count = 6,
                                )
                            } else {
                                emptyList()
                            }
                            val keyFramesBase64 = videoExportManager.bitmapsToBase64List(keyFrameBitmaps)

                            val directorPlan = geminiApiClient.autoDirectVideoProject(
                                currentTitle = currentStep.title,
                                topicPrompt = "${currentStep.instruction}\n\nObjetivo: $goal\n\nContexto:\n${accumulatedContext.toString().take(4500)}",
                                videoDurationMs = probe?.durationMs ?: 0L,
                                videoWidth = probe?.width ?: 1920,
                                videoHeight = probe?.height ?: 1080,
                                creatorStyle = prefs.creatorStyle,
                                defaultAspectRatio = prefs.defaultAspectRatio,
                                videoKeyFramesBase64 = keyFramesBase64,
                                aiDepthMode = prefs.aiDepthMode,
                            )

                            val selectedFrame = keyFrameBitmaps.getOrNull(directorPlan.bestFrameIndex)
                                ?: keyFrameBitmaps.firstOrNull()
                            val selectedBase64 = keyFramesBase64.getOrNull(directorPlan.bestFrameIndex)
                                ?: attachedImageBase64
                            val aiBytes = if (selectedFrame == null) {
                                geminiApiClient.generateThumbnailImageBytes(
                                    youtubeTitle = directorPlan.youtubeTitle,
                                    thumbnailConcept = directorPlan.thumbnailConcept,
                                    referenceFrameBase64 = selectedBase64,
                                )
                            } else {
                                null
                            }
                            val thumbPath = thumbnailGenerator.createAndSaveThumbnail(
                                projectId = newProjectId,
                                headline = directorPlan.thumbnailHeadline,
                                badgeLabel = directorPlan.recommendedAspectRatio,
                                backgroundImageBytes = aiBytes,
                                backgroundBitmap = selectedFrame,
                                overlayHeadline = true,
                            )

                            dao.updateProject(
                                ProjectEntity(
                                    id = newProjectId,
                                    title = directorPlan.projectTitle.ifBlank { currentStep.title },
                                    topicPrompt = directorPlan.topicSummary.ifBlank { goal },
                                    sourceVideoUri = persistedUri,
                                    videoDurationMs = probe?.durationMs ?: 0L,
                                    trimStartMs = directorPlan.trimStartMs,
                                    trimEndMs = directorPlan.trimEndMs,
                                    aspectRatio = directorPlan.recommendedAspectRatio,
                                    removeAudio = directorPlan.recommendedMuteAudio,
                                    youtubeTitle = directorPlan.youtubeTitle,
                                    youtubeDescription = directorPlan.youtubeDescription,
                                    youtubeTags = directorPlan.youtubeTags,
                                    narrationScript = directorPlan.narrationScript,
                                    thumbnailConcept = directorPlan.thumbnailConcept,
                                    thumbnailPath = thumbPath,
                                    aiEditSummary = directorPlan.editRationale,
                                    updatedAt = System.currentTimeMillis(),
                                )
                            )

                            if (persistedUri != null) {
                                videoExportManager.startExport(
                                    projectId = newProjectId,
                                    sourceUri = persistedUri,
                                    trimStartMs = directorPlan.trimStartMs,
                                    trimEndMs = directorPlan.trimEndMs,
                                    aspectRatio = directorPlan.recommendedAspectRatio,
                                    removeAudio = directorPlan.recommendedMuteAudio,
                                )
                            }

                            currentStep = currentStep.copy(
                                status = "COMPLETED",
                                relatedProjectId = newProjectId,
                                outputText = buildString {
                                    append(if (persistedUri != null) "Video editado automáticamente y exportándose a MP4 en el Estudio:\n\n" else "Proyecto completo creado en el Estudio con miniatura 1280×720, guion y SEO:\n\n")
                                    append("**Título YouTube:** ").append(directorPlan.youtubeTitle).append("\n")
                                    append("**Formato:** ").append(directorPlan.recommendedAspectRatio).append("\n")
                                    append("**Miniatura:** ").append(directorPlan.thumbnailHeadline).append("\n")
                                    if (directorPlan.editRationale.isNotBlank()) {
                                        append("\n").append(directorPlan.editRationale)
                                    }
                                },
                            )
                            accumulatedContext.append("\n\n[Proyecto de Video Creado: ${directorPlan.youtubeTitle}]")
                        }

                        "BUILD_ARTIFACT" -> {
                            val artifactDto = geminiApiClient.buildArtifactStep(
                                goal = goal,
                                instruction = currentStep.instruction,
                                priorContext = accumulatedContext.toString(),
                                aiDepthMode = prefs.aiDepthMode,
                            )
                            val savedFile = saveArtifactFile(artifactDto.fileName, artifactDto.content)
                            val snippet = artifactDto.content
                                .replace(Regex("<[^>]*>"), " ")
                                .replace(Regex("\\s+"), " ")
                                .trim()
                                .take(180)
                            dao.insertArtifact(
                                ArtifactEntity(
                                    runId = runId,
                                    title = artifactDto.title.ifBlank { currentStep.title },
                                    fileName = savedFile.name,
                                    mimeType = artifactDto.mimeType,
                                    filePath = savedFile.absolutePath,
                                    previewSnippet = snippet,
                                )
                            )
                            currentStep = currentStep.copy(
                                status = "COMPLETED",
                                outputText = "Archivo generado en Archivos (${savedFile.name}): **${artifactDto.title}**",
                            )
                        }

                        else -> {
                            val analysis = geminiApiClient.runAnalysisStep(
                                instruction = currentStep.instruction,
                                priorContext = accumulatedContext.toString(),
                                aiDepthMode = prefs.aiDepthMode,
                                attachedImageBase64 = attachedImageBase64,
                            )
                            currentStep = currentStep.copy(
                                status = "COMPLETED",
                                outputText = analysis,
                            )
                            accumulatedContext.append("\n\n[Análisis: ${currentStep.title}]\n").append(analysis)
                        }
                    }
                    dao.updateAgentStep(currentStep)
                } catch (stepErr: CancellationException) {
                    throw stepErr
                } catch (stepErr: Exception) {
                    currentStep = currentStep.copy(
                        status = "FAILED",
                        outputText = stepErr.localizedMessage ?: "Error en este paso.",
                    )
                    dao.updateAgentStep(currentStep)
                    throw stepErr
                }
            }

            val totalSteps = baseIndex + stepEntities.size
            runEntity = runEntity.copy(
                status = "COMPLETED",
                summary = "Completado ($totalSteps pasos ejecutados).",
            )
            dao.updateAgentRun(runEntity)
            return runId
        } catch (cancel: CancellationException) {
            dao.updateAgentRun(
                runEntity.copy(
                    status = "CANCELLED",
                    summary = "Ejecución detenida por el usuario.",
                )
            )
            throw cancel
        } catch (e: Exception) {
            dao.updateAgentRun(
                runEntity.copy(
                    status = "FAILED",
                    summary = e.localizedMessage ?: "El flujo del agente se detuvo por un error.",
                )
            )
            return runId
        }
    }

    suspend fun analyzeWebPageFromBrowser(url: String, title: String, visibleText: String): Result<String> {
        return try {
            val prefs = preferences.preferencesFlow.first()
            val text = visibleText.ifBlank {
                webFetchTool.fetchUrl(url).getOrNull()?.readableText.orEmpty()
            }
            if (text.isBlank()) {
                return Result.failure(IllegalStateException("No se pudo extraer texto legible de esta página."))
            }
            val result = geminiApiClient.runAnalysisStep(
                instruction = "Analiza esta página web ($title - $url) y resume lo más importante, oportunidades clave e ideas accionables para el creador.",
                priorContext = text,
                aiDepthMode = prefs.aiDepthMode,
            )
            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createStudioProjectFromAnalysis(title: String, sourceUrl: String, analysisMarkdown: String): Long {
        val prefs = preferences.preferencesFlow.first()
        return dao.insertProject(
            ProjectEntity(
                title = title.take(45).ifBlank { "Idea desde Web" },
                topicPrompt = "Fuente: $sourceUrl\n\n${analysisMarkdown.take(600)}",
                aspectRatio = prefs.defaultAspectRatio,
                updatedAt = System.currentTimeMillis(),
            )
        )
    }

    private suspend fun saveArtifactFile(fileName: String, content: String): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "artifacts").apply { mkdirs() }
        val uniqueName = "${System.currentTimeMillis()}_$fileName"
        val file = File(dir, uniqueName)
        file.writeText(content)
        file
    }

    fun readArtifactText(filePath: String): String {
        val file = File(filePath)
        return if (file.exists()) file.readText() else "Archivo no encontrado en el dispositivo."
    }

    fun buildArtifactShareIntent(artifact: ArtifactEntity): Intent {
        val file = File(artifact.filePath)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = artifact.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, artifact.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun encodeSources(sources: List<GroundedSource>): String {
        val arr = JSONArray()
        sources.forEach { src ->
            arr.put(
                JSONObject().apply {
                    put("title", src.title)
                    put("url", src.url)
                }
            )
        }
        return arr.toString()
    }
}
