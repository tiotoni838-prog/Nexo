package com.example.data.remote

import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.ChatMessageEntity
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Streaming

private const val TAG = "GeminiApiClient"
private const val BASE_URL = "https://generativelanguage.googleapis.com/v1beta/"
private const val DEEP_MODEL = "gemini-4-hydrogen"
private const val FAST_MODEL = "gemini-3.5-flash-lite"
private val IMAGE_GEN_MODELS = listOf("gemini-2.5-flash-image", "gemini-3.1-flash-image-preview")

@JsonClass(generateAdapter = true)
data class GeminiInlineData(
    val mimeType: String,
    val data: String,
)

@JsonClass(generateAdapter = true)
data class GeminiPart(
    val text: String? = null,
    val inlineData: GeminiInlineData? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiContent(
    val role: String? = null,
    val parts: List<GeminiPart> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GeminiThinkingConfig(
    val thinkingLevel: String,
)

@JsonClass(generateAdapter = true)
data class GeminiGenerationConfig(
    val temperature: Double = 0.7,
    val maxOutputTokens: Int = 4096,
    val responseMimeType: String? = null,
    val responseModalities: List<String>? = null,
    val thinkingConfig: GeminiThinkingConfig? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiTool(
    val googleSearch: Map<String, String>? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiRequest(
    val contents: List<GeminiContent>,
    val systemInstruction: GeminiContent? = null,
    val generationConfig: GeminiGenerationConfig? = null,
    val tools: List<GeminiTool>? = null,
)

@JsonClass(generateAdapter = true)
data class GroundingWeb(
    val uri: String? = null,
    val title: String? = null,
)

@JsonClass(generateAdapter = true)
data class GroundingChunk(
    val web: GroundingWeb? = null,
)

@JsonClass(generateAdapter = true)
data class GroundingMetadata(
    val webSearchQueries: List<String>? = null,
    val groundingChunks: List<GroundingChunk>? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiCandidate(
    val content: GeminiContent? = null,
    val groundingMetadata: GroundingMetadata? = null,
)

@JsonClass(generateAdapter = true)
data class GeminiResponse(
    val candidates: List<GeminiCandidate>? = null,
)

@JsonClass(generateAdapter = true)
data class CreatorPackage(
    @Json(name = "youtubeTitle") val youtubeTitle: String = "",
    @Json(name = "youtubeDescription") val youtubeDescription: String = "",
    @Json(name = "youtubeTags") val youtubeTags: String = "",
    @Json(name = "narrationScript") val narrationScript: String = "",
    @Json(name = "thumbnailConcept") val thumbnailConcept: String = "",
)

@JsonClass(generateAdapter = true)
data class AutoEditDirectorPlan(
    @Json(name = "projectTitle") val projectTitle: String = "",
    @Json(name = "topicSummary") val topicSummary: String = "",
    @Json(name = "trimStartMs") val trimStartMs: Long = 0L,
    @Json(name = "trimEndMs") val trimEndMs: Long = 0L,
    @Json(name = "recommendedAspectRatio") val recommendedAspectRatio: String = "16:9",
    @Json(name = "recommendedMuteAudio") val recommendedMuteAudio: Boolean = false,
    @Json(name = "youtubeTitle") val youtubeTitle: String = "",
    @Json(name = "youtubeDescription") val youtubeDescription: String = "",
    @Json(name = "youtubeTags") val youtubeTags: String = "",
    @Json(name = "narrationScript") val narrationScript: String = "",
    @Json(name = "thumbnailHeadline") val thumbnailHeadline: String = "",
    @Json(name = "thumbnailConcept") val thumbnailConcept: String = "",
    @Json(name = "bestFrameIndex") val bestFrameIndex: Int = 0,
    @Json(name = "editRationale") val editRationale: String = "",
)

@JsonClass(generateAdapter = true)
data class PlannedStepDto(
    @Json(name = "title") val title: String = "",
    @Json(name = "toolType") val toolType: String = "ANALYSIS",
    @Json(name = "instruction") val instruction: String = "",
)

@JsonClass(generateAdapter = true)
data class AgentPlanDto(
    @Json(name = "steps") val steps: List<PlannedStepDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class GeneratedArtifactDto(
    @Json(name = "title") val title: String = "",
    @Json(name = "fileName") val fileName: String = "resultado.md",
    @Json(name = "mimeType") val mimeType: String = "text/markdown",
    @Json(name = "content") val content: String = "",
)

data class GroundedSource(
    val title: String,
    val url: String,
)

data class GroundedStepResult(
    val text: String,
    val sources: List<GroundedSource>,
    val searchQueries: List<String>,
)

interface GeminiRestService {
    @POST("models/{model}:generateContent")
    suspend fun generateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest,
    ): Response<GeminiResponse>

    @Streaming
    @POST("models/{model}:streamGenerateContent?alt=sse")
    suspend fun streamGenerateContent(
        @Path("model") model: String,
        @Header("x-goog-api-key") apiKey: String,
        @Body request: GeminiRequest,
    ): Response<ResponseBody>
}

class GeminiApiClient {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .build()

    private val service: GeminiRestService = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GeminiRestService::class.java)

    private val responseAdapter = moshi.adapter(GeminiResponse::class.java)
    private val creatorPackageAdapter = moshi.adapter(CreatorPackage::class.java)
    private val autoEditAdapter = moshi.adapter(AutoEditDirectorPlan::class.java)
    private val agentPlanAdapter = moshi.adapter(AgentPlanDto::class.java)
    private val artifactAdapter = moshi.adapter(GeneratedArtifactDto::class.java)

    fun isApiKeyConfigured(): Boolean {
        val key = BuildConfig.GEMINI_API_KEY
        return key.isNotBlank() && key != "MY_GEMINI_API_KEY"
    }

    private fun requireApiKey(): String {
        val key = BuildConfig.GEMINI_API_KEY
        if (key.isBlank() || key == "MY_GEMINI_API_KEY") {
            throw IllegalStateException(
                "Falta configurar GEMINI_API_KEY en el panel Secrets de AI Studio."
            )
        }
        return key
    }

    suspend fun planAutonomousTask(
        goal: String,
        aiDepthMode: String,
        hasAttachedVideo: Boolean = false,
        hasAttachedImage: Boolean = false,
        priorContext: String = "",
    ): List<PlannedStepDto> = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey()
        val systemPrompt = """
            Eres el Agente Planificador principal de un taller autónomo estilo Manus AI en español.
            Divide el objetivo del usuario en 2 a 5 pasos concretos y ejecutables en secuencia.
            ${if (hasAttachedVideo) "IMPORTANTE: El usuario ADJUNTÓ UN VIDEO REAL en esta misión. Incluye OBLIGATORIAMENTE un paso con toolType=\"CREATE_VIDEO_PROJECT\" para analizar sus escenas, recortarlo, generar miniatura 1280x720, llenar SEO/guion y exportar el MP4." else ""}
            ${if (hasAttachedImage) "El usuario adjuntó una imagen de referencia para analizar." else ""}
            Responde EXCLUSIVAMENTE con JSON válido con clave "steps", donde cada elemento tenga:
            - "title": título corto del paso (máx. 6 palabras)
            - "toolType": exactamente uno de ["WEB_SEARCH", "WEB_READ", "ANALYSIS", "BUILD_ARTIFACT", "CREATE_VIDEO_PROJECT"]
              * Usa "WEB_SEARCH" cuando haya que investigar datos actuales en internet con Google Search.
              * Usa "WEB_READ" solo si el usuario dio una URL explícita https://... (pon la URL exacta dentro de instruction).
              * Usa "ANALYSIS" para sintetizar, analizar imágenes o estructurar estrategias, planes o guiones profundos.
              * Usa "CREATE_VIDEO_PROJECT" si el usuario adjuntó un video o pidió crear/planificar un video para YouTube (creará/editará el proyecto real en el Estudio con corte, MP4, SEO y miniatura 1280x720).
              * Usa "BUILD_ARTIFACT" al final cuando corresponda entregar un archivo descargable (página web HTML interactiva, informe Markdown completo, plan o código).
            - "instruction": instrucción clara y detallada para ejecutar ese paso.
        """.trimIndent()

        val primaryModel = if (aiDepthMode == "PROFUNDO") DEEP_MODEL else FAST_MODEL
        val secondaryModel = if (primaryModel == DEEP_MODEL) FAST_MODEL else DEEP_MODEL

        val userPrompt = buildString {
            append("Objetivo del usuario: ").append(goal)
            if (priorContext.isNotBlank()) {
                append("\n\nContexto de la misión previa que el usuario está continuando:\n").append(priorContext.take(3500))
            }
        }

        val request = GeminiRequest(
            contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = userPrompt)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.4,
                maxOutputTokens = 2048,
                responseMimeType = "application/json",
                thinkingConfig = if (primaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null,
            ),
        )

        val rawJson = executeUnaryWithFallback(primaryModel, secondaryModel, apiKey, request)
        val clean = extractJsonObject(rawJson)
        val parsed = runCatching { agentPlanAdapter.fromJson(clean)?.steps.orEmpty() }.getOrDefault(emptyList())
        if (parsed.isEmpty()) {
            if (hasAttachedVideo) {
                listOf(
                    PlannedStepDto("Editar video y generar paquete YouTube", "CREATE_VIDEO_PROJECT", goal),
                    PlannedStepDto("Resumen estratégico de publicación", "ANALYSIS", "Sintetizar recomendaciones finales para publicar y monetizar este video."),
                )
            } else {
                listOf(
                    PlannedStepDto("Investigación web inicial", "WEB_SEARCH", goal),
                    PlannedStepDto("Análisis profundo y estrategia", "ANALYSIS", "Sintetizar hallazgos y crear plan accionable para: $goal"),
                    PlannedStepDto("Generar archivo entregable", "BUILD_ARTIFACT", "Generar documento completo en Markdown o HTML para: $goal"),
                )
            }
        } else {
            parsed
        }
    }

    suspend fun runGroundedSearchStep(
        instruction: String,
        priorContext: String,
        aiDepthMode: String,
    ): GroundedStepResult = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey()
        val systemPrompt = """
            Eres un Agente Investigador con acceso en vivo a Google Search.
            Investiga con máxima profundidad y rigor datos actuales, cifras reales, comparativas y fuentes verificables.
            Responde en español bien estructurado con puntos clave claros.
        """.trimIndent()

        val prompt = buildString {
            append("Tarea de investigación: ").append(instruction)
            if (priorContext.isNotBlank()) {
                append("\n\nContexto de pasos previos:\n").append(priorContext.take(4500))
            }
        }

        val primaryModel = if (aiDepthMode == "PROFUNDO") DEEP_MODEL else FAST_MODEL
        val secondaryModel = if (primaryModel == DEEP_MODEL) FAST_MODEL else DEEP_MODEL

        val groundedRequest = GeminiRequest(
            contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.5,
                maxOutputTokens = 4096,
                thinkingConfig = if (primaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null,
            ),
            tools = listOf(GeminiTool(googleSearch = emptyMap())),
        )

        try {
            callGroundedModel(primaryModel, apiKey, groundedRequest)
        } catch (e: CancellationException) {
            throw e
        } catch (primaryErr: Exception) {
            Log.w(TAG, "Grounded search failed on $primaryModel, trying $secondaryModel", primaryErr)
            try {
                val fallbackGrounded = groundedRequest.copy(
                    generationConfig = groundedRequest.generationConfig?.copy(
                        thinkingConfig = if (secondaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null
                    )
                )
                callGroundedModel(secondaryModel, apiKey, fallbackGrounded)
            } catch (e2: CancellationException) {
                throw e2
            } catch (_: Exception) {
                val plainRequest = groundedRequest.copy(tools = null)
                val text = executeUnaryWithFallback(primaryModel, secondaryModel, apiKey, plainRequest)
                GroundedStepResult(text = text, sources = emptyList(), searchQueries = emptyList())
            }
        }
    }

    suspend fun runAnalysisStep(
        instruction: String,
        priorContext: String,
        aiDepthMode: String,
        attachedImageBase64: String? = null,
    ): String = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey()
        val systemPrompt = """
            Eres un Agente Analista y Estratega experto de alto nivel.
            Usa la información recopilada (y cualquier imagen adjunta) para producir un análisis completo, detallado, práctico y sin relleno en español.
        """.trimIndent()

        val prompt = buildString {
            append("Instrucción del paso: ").append(instruction)
            if (priorContext.isNotBlank()) {
                append("\n\nInformación recopilada hasta ahora:\n").append(priorContext.take(9000))
            }
        }

        val parts = buildList {
            if (!attachedImageBase64.isNullOrBlank()) {
                add(GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = attachedImageBase64)))
            }
            add(GeminiPart(text = prompt))
        }

        val primaryModel = if (aiDepthMode == "PROFUNDO") DEEP_MODEL else FAST_MODEL
        val secondaryModel = if (primaryModel == DEEP_MODEL) FAST_MODEL else DEEP_MODEL

        val request = GeminiRequest(
            contents = listOf(GeminiContent(role = "user", parts = parts)),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.65,
                maxOutputTokens = 4096,
                thinkingConfig = if (primaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null,
            ),
        )
        executeUnaryWithFallback(primaryModel, secondaryModel, apiKey, request)
    }

    suspend fun buildArtifactStep(
        goal: String,
        instruction: String,
        priorContext: String,
        aiDepthMode: String,
    ): GeneratedArtifactDto = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey()
        val wantsHtml = goal.contains("web", ignoreCase = true) ||
            goal.contains("html", ignoreCase = true) ||
            goal.contains("página", ignoreCase = true) ||
            goal.contains("pagina", ignoreCase = true) ||
            goal.contains("landing", ignoreCase = true) ||
            goal.contains("dashboard", ignoreCase = true) ||
            goal.contains("app", ignoreCase = true) ||
            instruction.contains("html", ignoreCase = true)

        val systemPrompt = """
            Eres un Agente Constructor de Entregables (código web HTML/CSS/JS o informes profesionales en Markdown).
            Responde EXCLUSIVAMENTE con un objeto JSON válido con estas 4 claves:
            - "title": nombre claro del entregable
            - "fileName": nombre de archivo seguro sin espacios (terminado en ${if (wantsHtml) ".html" else ".md"})
            - "mimeType": "${if (wantsHtml) "text/html" else "text/markdown"}"
            - "content": contenido completo y listo para usar. ${if (wantsHtml) "Debe ser un HTML5 completo autocontenido con CSS moderno oscuro y JavaScript funcional si aplica." else "Debe ser un documento Markdown completo, detallado y bien estructurado."}
        """.trimIndent()

        val prompt = buildString {
            append("Objetivo global: ").append(goal)
            append("\nInstrucción de entrega: ").append(instruction)
            if (priorContext.isNotBlank()) {
                append("\n\nDatos e investigación recopilados:\n").append(priorContext.take(9000))
            }
        }

        val primaryModel = if (aiDepthMode == "PROFUNDO") DEEP_MODEL else FAST_MODEL
        val secondaryModel = if (primaryModel == DEEP_MODEL) FAST_MODEL else DEEP_MODEL

        val request = GeminiRequest(
            contents = listOf(GeminiContent(role = "user", parts = listOf(GeminiPart(text = prompt)))),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.55,
                maxOutputTokens = 8192,
                responseMimeType = "application/json",
                thinkingConfig = if (primaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null,
            ),
        )

        val rawJson = executeUnaryWithFallback(primaryModel, secondaryModel, apiKey, request)
        val clean = extractJsonObject(rawJson)
        val parsed = artifactAdapter.fromJson(clean)
            ?: throw IllegalStateException("No se pudo construir el archivo entregable.")

        val safeName = parsed.fileName
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .ifBlank { if (wantsHtml) "taller_resultado.html" else "investigacion.md" }
        parsed.copy(fileName = safeName)
    }

    suspend fun autoDirectVideoProject(
        currentTitle: String,
        topicPrompt: String,
        videoDurationMs: Long,
        videoWidth: Int,
        videoHeight: Int,
        creatorStyle: String,
        defaultAspectRatio: String,
        videoKeyFramesBase64: List<String>,
        aiDepthMode: String,
    ): AutoEditDirectorPlan = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey()
        val hasFrames = videoKeyFramesBase64.isNotEmpty()
        val frameCount = videoKeyFramesBase64.size

        val systemPrompt = """
            Eres el Director Autónomo de Edición y Estratega de YouTube de Aether Studio.
            Tu trabajo es analizar los fotogramas del video del usuario y configurar AUTOMÁTICAMENTE toda la edición y publicación de YouTube.
            ${if (hasFrames) "Se adjuntan $frameCount fotogramas reales ordenados cronológicamente (índices 0 a ${frameCount - 1}). Analiza lo que ocurre en cada escena para elegir el mejor recorte, formato, guion, SEO y miniatura." else ""}
            Política ética: trabaja solo sobre contenido propio/autorizado. No intentes evadir derechos de autor.
            Responde EXCLUSIVAMENTE con JSON válido con estas claves exactas:
            - "projectTitle": nombre claro del proyecto (máx 45 chars)
            - "topicSummary": resumen preciso de lo que trata el video y enfoque creativo (1-2 frases)
            - "trimStartMs": entero en milisegundos donde debe empezar el corte (0 a ${videoDurationMs.coerceAtLeast(0L)})
            - "trimEndMs": entero en milisegundos donde debe terminar el corte (mayor que trimStartMs, máximo ${videoDurationMs.coerceAtLeast(0L)})
            - "recommendedAspectRatio": exactamente uno de ["16:9", "9:16", "ORIGINAL"] (usa 9:16 si es clip vertical o Short dinámico, 16:9 si es horizontal de YouTube)
            - "recommendedMuteAudio": booleano (true si conviene silenciar el audio original para poner voz en off narrativa, false si el audio original aporta)
            - "youtubeTitle": título magnético con alto CTR para YouTube (máx 75 caracteres)
            - "youtubeDescription": descripción SEO completa en español con gancho, resumen, capítulos 00:00 realistas y llamado a la acción
            - "youtubeTags": 10 etiquetas y hashtags separados por comas
            - "narrationScript": guion original listo para locución en español adaptado a la duración del tramo recortado
            - "thumbnailHeadline": texto breve de impacto para estampar en la miniatura (MÁXIMO 4 PALABRAS en mayúsculas)
            - "thumbnailConcept": descripción visual exacta de la miniatura ideal
            - "bestFrameIndex": índice entero (0 a ${(frameCount - 1).coerceAtLeast(0)}) del fotograma más expresivo o visualmente impactante para usar en la miniatura
            - "editRationale": explicación breve (2 frases) de las decisiones de corte y edición aplicadas.
        """.trimIndent()

        val userParts = buildList {
            videoKeyFramesBase64.forEach { base64 ->
                add(GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64)))
            }
            add(
                GeminiPart(
                    text = """
                        Título actual: $currentTitle
                        Indicaciones del creador: ${topicPrompt.ifBlank { "Sin notas previas: deduce el tema viendo el video." }}
                        Duración total del video: $videoDurationMs ms
                        Resolución original: ${videoWidth}x${videoHeight}
                        Formato preferido por defecto: $defaultAspectRatio
                        Estilo de narración: $creatorStyle
                    """.trimIndent()
                )
            )
        }

        val primaryModel = if (aiDepthMode == "PROFUNDO") DEEP_MODEL else FAST_MODEL
        val secondaryModel = if (primaryModel == DEEP_MODEL) FAST_MODEL else DEEP_MODEL

        val request = GeminiRequest(
            contents = listOf(GeminiContent(role = "user", parts = userParts)),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.55,
                maxOutputTokens = 4096,
                responseMimeType = "application/json",
                thinkingConfig = if (primaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null,
            ),
        )

        val rawJson = executeUnaryWithFallback(primaryModel, secondaryModel, apiKey, request)
        val clean = extractJsonObject(rawJson)
        val parsed = autoEditAdapter.fromJson(clean)
            ?: throw IllegalStateException("La IA no devolvió el plan de auto-edición esperado.")

        val safeDuration = videoDurationMs.coerceAtLeast(0L)
        val safeStart = if (safeDuration > 0L) parsed.trimStartMs.coerceIn(0L, (safeDuration - 500L).coerceAtLeast(0L)) else 0L
        val safeEnd = if (safeDuration > 0L) {
            val proposedEnd = if (parsed.trimEndMs <= safeStart) safeDuration else parsed.trimEndMs
            proposedEnd.coerceIn((safeStart + 500L).coerceAtMost(safeDuration), safeDuration)
        } else {
            0L
        }
        val safeRatio = when (parsed.recommendedAspectRatio.uppercase()) {
            "16:9", "9:16", "ORIGINAL" -> parsed.recommendedAspectRatio.uppercase()
            else -> defaultAspectRatio
        }
        val safeFrameIdx = if (frameCount > 0) parsed.bestFrameIndex.coerceIn(0, frameCount - 1) else 0

        parsed.copy(
            trimStartMs = safeStart,
            trimEndMs = safeEnd,
            recommendedAspectRatio = safeRatio,
            bestFrameIndex = safeFrameIdx,
        )
    }

    suspend fun generateThumbnailImageBytes(
        youtubeTitle: String,
        thumbnailConcept: String,
        referenceFrameBase64: String? = null,
    ): ByteArray? = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey()
        val prompt = buildString {
            append("Create a high-contrast, cinematic 16:9 YouTube thumbnail background image without any text or watermarks. ")
            append("Topic: ").append(youtubeTitle).append(". ")
            append("Visual scene concept: ").append(thumbnailConcept).append(". ")
            append("Vibrant futuristic lighting, clean focal point, crisp photography look.")
        }

        val parts = buildList {
            if (!referenceFrameBase64.isNullOrBlank()) {
                add(GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = referenceFrameBase64)))
            }
            add(GeminiPart(text = prompt))
        }

        val request = GeminiRequest(
            contents = listOf(GeminiContent(role = "user", parts = parts)),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.8,
                maxOutputTokens = 2048,
                responseModalities = listOf("TEXT", "IMAGE"),
            ),
        )

        for (model in IMAGE_GEN_MODELS) {
            try {
                val response = service.generateContent(model = model, apiKey = apiKey, request = request)
                if (!response.isSuccessful) {
                    Log.w(TAG, "Image generation HTTP ${response.code()} on $model")
                    continue
                }
                val inline = response.body()
                    ?.candidates
                    ?.firstOrNull()
                    ?.content
                    ?.parts
                    ?.firstOrNull { it.inlineData?.data?.isNotBlank() == true }
                    ?.inlineData
                if (inline != null) {
                    return@withContext Base64.decode(inline.data, Base64.DEFAULT)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Image generation error on $model", e)
            }
        }
        null
    }

    fun streamChatTurn(
        history: List<ChatMessageEntity>,
        userPrompt: String,
        imageBase64: String?,
        creatorStyle: String,
        personaMode: String,
        aiDepthMode: String,
    ): Flow<String> = flow {
        val apiKey = requireApiKey()
        val systemPrompt = """
            Eres Aether IA (de Aether Studio), una inteligencia artificial de nivel frontera comparable a Claude, ChatGPT, Grok y Gemini, optimizada para razonamiento profundo, creación audiovisual, música/Hip-Hop, programación, estrategia de YouTube y orquestación de conectores en español.
            Modo de especialista activo: $personaMode.
            Estilo preferido del usuario: $creatorStyle.
            Instrucciones de excelencia:
            1. Responde con claridad editorial, estructura limpia, precisión técnica y cero relleno genérico. Si el usuario pide código, guiones, letras/barras de Hip-Hop, análisis o estrategia, entrégalo completo y listo para usar.
            2. Si el usuario adjunta una imagen (miniatura, captura o diseño), analízala con ojo experto: composición, contraste, legibilidad y mejoras concretas.
            3. CONECTORES UNIVERSALES: Siempre que el usuario pida conectar, vincular, abrir, entrar o publicar en cualquier plataforma o servicio del mundo (ej. YouTube, YouTube Studio, Google, Drive, Gmail, BeatStars, SoundCloud, Genius, BandLab, Spotify, TikTok, Instagram, PayPal, Shopify, Canva, GitHub, etc.), explícale qué puede hacer y añade OBLIGATORIAMENTE al final de tu respuesta uno o más bloques exactos en líneas separadas con este formato JSON válido:
               [[CONNECTOR:{"name":"Nombre Plataforma","category":"Categoría","url":"https://url-oficial.com","tagline":"Acción breve que puede hacer el usuario","supportsVideoStudio":false}]]
               (Pon "supportsVideoStudio":true si es una plataforma de video como YouTube, YouTube Studio o TikTok).
            4. Seguridad y derechos de autor: nunca finjas haber entrado en contraseñas privadas o cuentas bancarias/PayPal por detrás; entrega el conector oficial para que el usuario abra su sesión segura en Google Chrome. Tampoco ayudes a quitar derechos de autor de películas comerciales.
        """.trimIndent()

        val userParts = buildList {
            if (!imageBase64.isNullOrBlank()) {
                add(GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = imageBase64)))
            }
            add(GeminiPart(text = userPrompt))
        }

        val contents = history.takeLast(14).map { msg ->
            GeminiContent(
                role = if (msg.role == "user") "user" else "model",
                parts = listOf(GeminiPart(text = msg.content)),
            )
        } + GeminiContent(role = "user", parts = userParts)

        val primaryModel = if (aiDepthMode == "PROFUNDO") DEEP_MODEL else FAST_MODEL
        val secondaryModel = if (primaryModel == DEEP_MODEL) FAST_MODEL else DEEP_MODEL

        val primaryRequest = GeminiRequest(
            contents = contents,
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.75,
                maxOutputTokens = 4096,
                thinkingConfig = if (primaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null,
            ),
        )

        var emittedAny = false
        try {
            streamFromModel(primaryModel, apiKey, primaryRequest).collect { delta ->
                emittedAny = true
                emit(delta)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedAny || !isFallbackEligible(e)) throw e
            Log.w(TAG, "Streaming failed on $primaryModel, falling back to $secondaryModel", e)
            val fallbackRequest = primaryRequest.copy(
                generationConfig = primaryRequest.generationConfig?.copy(
                    thinkingConfig = if (secondaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null
                )
            )
            streamFromModel(secondaryModel, apiKey, fallbackRequest).collect { delta ->
                emit(delta)
            }
        }
    }.flowOn(Dispatchers.IO)

    private fun streamFromModel(
        model: String,
        apiKey: String,
        request: GeminiRequest,
    ): Flow<String> = flow {
        val response = service.streamGenerateContent(model = model, apiKey = apiKey, request = request)
        if (!response.isSuccessful) {
            val code = response.code()
            val errorBody = response.errorBody()?.string().orEmpty()
            Log.e(TAG, "Stream HTTP $code on $model: $errorBody")
            throw classifyHttpError(code, errorBody)
        }
        val body = response.body() ?: throw IllegalStateException("Respuesta vacía del servidor.")
        var receivedText = false
        body.use { responseBody ->
            val reader = BufferedReader(InputStreamReader(responseBody.byteStream()))
            while (true) {
                val line = reader.readLine() ?: break
                if (!line.startsWith("data:")) continue
                val payload = line.removePrefix("data:").trim()
                if (payload.isEmpty() || payload == "[DONE]") continue
                val parsed = runCatching { responseAdapter.fromJson(payload) }.getOrNull() ?: continue
                val chunkText = parsed.candidates
                    ?.firstOrNull()
                    ?.content
                    ?.parts
                    ?.mapNotNull { it.text }
                    ?.joinToString("")
                    .orEmpty()
                if (chunkText.isNotEmpty()) {
                    receivedText = true
                    emit(chunkText)
                }
            }
        }
        if (!receivedText) {
            throw IllegalStateException("El modelo no generó contenido.")
        }
    }

    suspend fun generateCreatorPackage(
        projectTitle: String,
        topicPrompt: String,
        aspectRatio: String,
        creatorStyle: String,
        videoKeyFramesBase64: List<String>,
        aiDepthMode: String,
    ): CreatorPackage = withContext(Dispatchers.IO) {
        val apiKey = requireApiKey()
        val hasFrames = videoKeyFramesBase64.isNotEmpty()
        val systemPrompt = """
            Eres un director creativo, guionista y estratega SEO de YouTube de élite.
            ${if (hasFrames) "Se han adjuntado fotogramas reales del video del usuario. Analiza visualmente qué ocurre en las escenas, la iluminación, el sujeto y el ambiente para que el guion, título y miniatura correspondan exactamente con lo que se ve." else ""}
            Responde EXCLUSIVAMENTE con un objeto JSON válido con estas 5 claves exactas:
            "youtubeTitle" (título irresistible y natural de máximo 72 caracteres),
            "youtubeDescription" (descripción completa con gancho inicial, resumen de valor, capítulos 00:00 realistas y llamado a la acción),
            "youtubeTags" (8 a 12 etiquetas y hashtags separados por comas),
            "narrationScript" (guion original listo para locución en español con gancho en los primeros 5 segundos y ritmo ágil),
            "thumbnailConcept" (composición visual exacta basada en las escenas o tema, colores y texto corto de máximo 3 palabras).
        """.trimIndent()

        val userParts = buildList {
            videoKeyFramesBase64.forEach { base64 ->
                add(GeminiPart(inlineData = GeminiInlineData(mimeType = "image/jpeg", data = base64)))
            }
            add(
                GeminiPart(
                    text = """
                        Proyecto: $projectTitle
                        Formato de exportación: $aspectRatio
                        Estilo de narración: $creatorStyle
                        Idea u objetivo del creador: $topicPrompt
                    """.trimIndent()
                )
            )
        }

        val primaryModel = if (aiDepthMode == "PROFUNDO") DEEP_MODEL else FAST_MODEL
        val secondaryModel = if (primaryModel == DEEP_MODEL) FAST_MODEL else DEEP_MODEL

        val primaryRequest = GeminiRequest(
            contents = listOf(GeminiContent(role = "user", parts = userParts)),
            systemInstruction = GeminiContent(parts = listOf(GeminiPart(text = systemPrompt))),
            generationConfig = GeminiGenerationConfig(
                temperature = 0.65,
                maxOutputTokens = 4096,
                responseMimeType = "application/json",
                thinkingConfig = if (primaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null,
            ),
        )

        val rawJson = executeUnaryWithFallback(primaryModel, secondaryModel, apiKey, primaryRequest)
        val cleanJson = extractJsonObject(rawJson)
        creatorPackageAdapter.fromJson(cleanJson)
            ?: throw IllegalStateException("La respuesta de IA no tuvo el formato JSON esperado.")
    }

    private suspend fun callGroundedModel(
        model: String,
        apiKey: String,
        request: GeminiRequest,
    ): GroundedStepResult {
        val response = service.generateContent(model = model, apiKey = apiKey, request = request)
        if (!response.isSuccessful) {
            val code = response.code()
            val errorBody = response.errorBody()?.string().orEmpty()
            Log.e(TAG, "Grounded HTTP $code on $model: $errorBody")
            throw classifyHttpError(code, errorBody)
        }
        val candidate = response.body()?.candidates?.firstOrNull()
        val text = candidate?.content?.parts?.mapNotNull { it.text }?.joinToString("").orEmpty()
        if (text.isBlank()) throw IllegalStateException("El modelo no devolvió texto.")

        val metadata = candidate?.groundingMetadata
        val sources = metadata?.groundingChunks
            ?.mapNotNull { chunk ->
                val web = chunk.web
                val uri = web?.uri
                if (!uri.isNullOrBlank()) {
                    GroundedSource(title = web.title?.ifBlank { uri } ?: uri, url = uri)
                } else {
                    null
                }
            }
            ?.distinctBy { it.url }
            .orEmpty()

        return GroundedStepResult(
            text = text,
            sources = sources,
            searchQueries = metadata?.webSearchQueries.orEmpty(),
        )
    }

    private suspend fun executeUnaryWithFallback(
        primaryModel: String,
        secondaryModel: String,
        apiKey: String,
        primaryRequest: GeminiRequest,
    ): String {
        return try {
            callUnaryModel(primaryModel, apiKey, primaryRequest)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isFallbackEligible(e)) throw e
            Log.w(TAG, "Unary call failed on $primaryModel, falling back to $secondaryModel", e)
            val fallbackRequest = primaryRequest.copy(
                generationConfig = primaryRequest.generationConfig?.copy(
                    thinkingConfig = if (secondaryModel == DEEP_MODEL) GeminiThinkingConfig("LOW") else null
                )
            )
            callUnaryModel(secondaryModel, apiKey, fallbackRequest)
        }
    }

    private suspend fun callUnaryModel(
        model: String,
        apiKey: String,
        request: GeminiRequest,
    ): String {
        val response = service.generateContent(model = model, apiKey = apiKey, request = request)
        if (!response.isSuccessful) {
            val code = response.code()
            val errorBody = response.errorBody()?.string().orEmpty()
            Log.e(TAG, "Gemini HTTP $code on $model: $errorBody")
            throw classifyHttpError(code, errorBody)
        }

        val text = response.body()
            ?.candidates
            ?.firstOrNull()
            ?.content
            ?.parts
            ?.mapNotNull { it.text }
            ?.joinToString("")
            .orEmpty()

        if (text.isBlank()) {
            throw IllegalStateException("El modelo devolvió una respuesta vacía.")
        }
        return text
    }

    private fun extractJsonObject(raw: String): String {
        val stripped = raw.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val firstBrace = stripped.indexOf('{')
        val lastBrace = stripped.lastIndexOf('}')
        return if (firstBrace != -1 && lastBrace > firstBrace) {
            stripped.substring(firstBrace, lastBrace + 1)
        } else {
            stripped
        }
    }

    private fun classifyHttpError(code: Int, errorBody: String): Exception {
        if (code == 404 || code == 429 || code == 503 || code == 504) {
            return FallbackEligibleException(code, "Modelo o servicio temporalmente no disponible (HTTP $code).")
        }
        if (code == 400 && errorBody.contains("thinking", ignoreCase = true)) {
            return FallbackEligibleException(code, "Configuración de modelo incompatible (HTTP 400).")
        }
        if (code == 400 || code == 401 || code == 403) {
            return IllegalStateException("Clave API inválida o sin permisos (HTTP $code). Revisa GEMINI_API_KEY en Secrets.")
        }
        return IllegalStateException("Error de Gemini API (HTTP $code).")
    }

    private fun isFallbackEligible(e: Exception): Boolean {
        return e is FallbackEligibleException || e is SocketTimeoutException
    }

    private class FallbackEligibleException(val code: Int, message: String) : Exception(message)
}
