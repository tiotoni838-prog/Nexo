package com.example.media

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Base64
import androidx.annotation.OptIn
import androidx.core.content.FileProvider
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.example.data.local.ProjectEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

data class VideoProbeMetadata(
    val durationMs: Long = 0L,
    val width: Int = 1920,
    val height: Int = 1080,
)

sealed interface ExportState {
    data object Idle : ExportState
    data class Exporting(val projectId: Long, val progressPercent: Int) : ExportState
    data class Completed(val projectId: Long, val filePath: String, val fileSizeBytes: Long) : ExportState
    data class Failed(val message: String) : ExportState
}

@OptIn(UnstableApi::class)
class VideoExportManager(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activeTransformer: Transformer? = null
    private var progressRunnable: Runnable? = null

    private val _exportState = MutableStateFlow<ExportState>(ExportState.Idle)
    val exportState: StateFlow<ExportState> = _exportState.asStateFlow()

    suspend fun persistPickedVideo(uriString: String, projectId: Long): String = withContext(Dispatchers.IO) {
        val uri = Uri.parse(uriString)
        runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            val importsDir = File(context.filesDir, "imports").apply { mkdirs() }
            importsDir.listFiles()?.forEach { existing ->
                if (existing.name.startsWith("source_${projectId}_")) {
                    existing.delete()
                }
            }
            val destFile = File(importsDir, "source_${projectId}_${System.currentTimeMillis()}.mp4")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: return@withContext uriString

            if (destFile.exists() && destFile.length() > 0L) {
                Uri.fromFile(destFile).toString()
            } else {
                uriString
            }
        } catch (_: Exception) {
            uriString
        }
    }

    suspend fun probeVideoMetadata(uriString: String): VideoProbeMetadata = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(uriString))
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 1920
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1080
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                VideoProbeMetadata(durationMs = duration, width = h, height = w)
            } else {
                VideoProbeMetadata(durationMs = duration, width = w, height = h)
            }
        } catch (_: Exception) {
            VideoProbeMetadata()
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun loadSavedThumbnailBitmap(path: String): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val file = File(path)
            if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        } catch (_: Exception) {
            null
        }
    }

    suspend fun extractThumbnailBitmap(uriString: String, timeUs: Long = 500_000L): Bitmap? =
        withContext(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(uriString))
                val frame = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                frame?.let { scaleDownBitmap(it, 480) }
            } catch (_: Exception) {
                null
            } finally {
                runCatching { retriever.release() }
            }
        }

    suspend fun extractFrameStrip(uriString: String, durationMs: Long, count: Int = 6): List<Bitmap> =
        withContext(Dispatchers.IO) {
            if (durationMs <= 0L) return@withContext emptyList()
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, Uri.parse(uriString))
                val frames = mutableListOf<Bitmap>()
                val stepMs = (durationMs / (count + 1)).coerceAtLeast(250L)
                for (i in 1..count) {
                    val timeUs = (i * stepMs).coerceAtMost(durationMs) * 1000L
                    val bmp = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (bmp != null) {
                        frames.add(scaleDownBitmap(bmp, 220))
                    }
                }
                frames
            } catch (_: Exception) {
                emptyList()
            } finally {
                runCatching { retriever.release() }
            }
        }

    suspend fun extractKeyFramesForDirector(
        uriString: String,
        durationMs: Long,
        count: Int = 6,
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(uriString))
            val effectiveDuration = durationMs.coerceAtLeast(1000L)
            val result = mutableListOf<Bitmap>()
            for (i in 0 until count) {
                val fraction = if (count == 1) 0.5f else (i.toFloat() / (count - 1).toFloat()) * 0.92f + 0.04f
                val timeUs = (effectiveDuration * fraction).toLong() * 1000L
                val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (raw != null) {
                    result.add(scaleDownBitmap(raw, 720))
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun extractKeyFramesBase64(
        uriString: String,
        trimStartMs: Long,
        trimEndMs: Long,
        durationMs: Long,
        count: Int = 4,
    ): List<String> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, Uri.parse(uriString))
            val start = trimStartMs.coerceAtLeast(0L)
            val end = if (trimEndMs > start) trimEndMs else durationMs.coerceAtLeast(1000L)
            val span = (end - start).coerceAtLeast(500L)
            val result = mutableListOf<String>()
            for (i in 0 until count) {
                val fraction = if (count == 1) 0.5f else i.toFloat() / (count - 1).toFloat()
                val timeUs = (start + (span * fraction).toLong()) * 1000L
                val raw = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (raw != null) {
                    val scaled = scaleDownBitmap(raw, 512)
                    result.add(bitmapToJpegBase64(scaled, 75))
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun bitmapsToBase64List(bitmaps: List<Bitmap>): List<String> {
        return bitmaps.map { bmp ->
            val scaled = scaleDownBitmap(bmp, 512)
            bitmapToJpegBase64(scaled, 75)
        }
    }

    suspend fun encodeImageUriToBase64(uriString: String): String? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(Uri.parse(uriString))?.use { stream ->
                val decoded = BitmapFactory.decodeStream(stream) ?: return@withContext null
                val scaled = scaleDownBitmap(decoded, 768)
                bitmapToJpegBase64(scaled, 80)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownBitmap(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDimension && height <= maxDimension) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val (targetW, targetH) = if (width >= height) {
            maxDimension to (maxDimension / ratio).toInt().coerceAtLeast(1)
        } else {
            (maxDimension * ratio).toInt().coerceAtLeast(1) to maxDimension
        }
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    private fun bitmapToJpegBase64(bitmap: Bitmap, quality: Int): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    fun startExport(
        projectId: Long,
        sourceUri: String,
        trimStartMs: Long,
        trimEndMs: Long,
        aspectRatio: String,
        removeAudio: Boolean,
    ) {
        cancelExport()

        mainHandler.post {
            try {
                val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
                exportsDir.listFiles()?.forEach { existing ->
                    if (existing.name.startsWith("creatorforge_${projectId}_")) {
                        existing.delete()
                    }
                }
                val outputFile = File(exportsDir, "creatorforge_${projectId}_${System.currentTimeMillis()}.mp4")
                if (outputFile.exists()) outputFile.delete()

                val mediaItemBuilder = MediaItem.Builder().setUri(Uri.parse(sourceUri))
                if (trimEndMs > trimStartMs && trimEndMs > 0L) {
                    mediaItemBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(trimStartMs.coerceAtLeast(0L))
                            .setEndPositionMs(trimEndMs)
                            .build()
                    )
                }

                val videoEffects = mutableListOf<Effect>()
                when (aspectRatio) {
                    "16:9" -> videoEffects.add(
                        Presentation.createForAspectRatio(16f / 9f, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
                    )
                    "9:16" -> videoEffects.add(
                        Presentation.createForAspectRatio(9f / 16f, Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP)
                    )
                }

                val editedMediaItem = EditedMediaItem.Builder(mediaItemBuilder.build())
                    .setRemoveAudio(removeAudio)
                    .setEffects(Effects(emptyList(), videoEffects))
                    .build()

                _exportState.value = ExportState.Exporting(projectId, 0)

                val transformer = Transformer.Builder(context)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            stopProgressPolling()
                            activeTransformer = null
                            val size = if (outputFile.exists()) outputFile.length() else exportResult.fileSizeBytes
                            _exportState.value = ExportState.Completed(
                                projectId = projectId,
                                filePath = outputFile.absolutePath,
                                fileSizeBytes = size,
                            )
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException,
                        ) {
                            stopProgressPolling()
                            activeTransformer = null
                            _exportState.value = ExportState.Failed(
                                exportException.localizedMessage ?: "No se pudo exportar el video."
                            )
                        }
                    })
                    .build()

                activeTransformer = transformer
                transformer.start(editedMediaItem, outputFile.absolutePath)
                startProgressPolling(projectId, transformer)
            } catch (e: Exception) {
                _exportState.value = ExportState.Failed(
                    e.localizedMessage ?: "Error al iniciar la exportación."
                )
            }
        }
    }

    private fun startProgressPolling(projectId: Long, transformer: Transformer) {
        val progressHolder = ProgressHolder()
        val runnable = object : Runnable {
            override fun run() {
                if (activeTransformer !== transformer) return
                val state = transformer.getProgress(progressHolder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    _exportState.value = ExportState.Exporting(projectId, progressHolder.progress.coerceIn(0, 100))
                }
                if (state != Transformer.PROGRESS_STATE_NOT_STARTED) {
                    mainHandler.postDelayed(this, 350L)
                }
            }
        }
        progressRunnable = runnable
        mainHandler.postDelayed(runnable, 250L)
    }

    private fun stopProgressPolling() {
        progressRunnable?.let { mainHandler.removeCallbacks(it) }
        progressRunnable = null
    }

    fun cancelExport() {
        mainHandler.post {
            stopProgressPolling()
            activeTransformer?.cancel()
            activeTransformer = null
            if (_exportState.value is ExportState.Exporting) {
                _exportState.value = ExportState.Idle
            }
        }
    }

    fun resetState() {
        _exportState.value = ExportState.Idle
    }

    fun buildYouTubePublishIntent(
        filePath: String,
        title: String,
        description: String,
    ): Intent {
        val file = File(filePath)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TITLE, title)
            putExtra(Intent.EXTRA_TEXT, "$title\n\n$description")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val ytDirectIntent = Intent(baseIntent).apply {
            setPackage("com.google.android.youtube")
        }
        return if (context.packageManager.resolveActivity(ytDirectIntent, 0) != null) {
            ytDirectIntent
        } else {
            Intent.createChooser(baseIntent, "Publicar video en YouTube")
        }
    }

    fun cleanupProjectFiles(project: ProjectEntity) {
        runCatching {
            project.exportedFilePath?.let { File(it).delete() }
            project.thumbnailPath?.let { File(it).delete() }
            project.sourceVideoUri?.let { uriStr ->
                val uri = Uri.parse(uriStr)
                if (uri.scheme == "file") {
                    uri.path?.let { File(it).delete() }
                }
            }
        }
    }
}
