package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ThumbnailGenerator(private val context: Context) {

    suspend fun createAndSaveThumbnail(
        projectId: Long,
        headline: String,
        badgeLabel: String = "AETHER STUDIO",
        backgroundImageBytes: ByteArray? = null,
        backgroundBitmap: Bitmap? = null,
        overlayHeadline: Boolean = true,
    ): String = withContext(Dispatchers.IO) {
        val width = 1280
        val height = 720
        val outBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(outBitmap)

        val decodedAi = backgroundImageBytes?.let { bytes ->
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }
        val bgSource = decodedAi ?: backgroundBitmap

        if (bgSource != null) {
            drawCenterCrop(canvas, bgSource, width, height)
        } else {
            drawFuturisticStudioBackdrop(canvas, width, height)
        }

        if (overlayHeadline) {
            drawCinematicVignette(canvas, width, height)
            drawThumbnailTypography(
                canvas = canvas,
                width = width,
                height = height,
                headline = headline.ifBlank { "NUEVO VIDEO" }.uppercase(),
                badgeLabel = badgeLabel,
            )
        }

        val dir = File(context.filesDir, "thumbnails").apply { mkdirs() }
        // Clean previous generated thumbnails for this project to save space
        dir.listFiles()?.forEach { existing ->
            if (existing.name.startsWith("thumb_${projectId}_")) {
                existing.delete()
            }
        }
        val outFile = File(dir, "thumb_${projectId}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { stream ->
            outBitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        outBitmap.recycle()
        decodedAi?.recycle()
        outFile.absolutePath
    }

    suspend fun saveThumbnailToGallery(filePath: String, title: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            if (!file.exists()) {
                throw IllegalStateException("La miniatura aún no ha sido generada.")
            }
            val safeName = title.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(32).ifBlank { "miniatura" }
            val fileName = "${safeName}_${System.currentTimeMillis()}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/AetherStudio")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("No se pudo crear el archivo en la Galería.")
                resolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("No se pudo escribir la miniatura.")
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Miniatura guardada en Galería (Pictures/AetherStudio)."
            } else {
                val picturesDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "AetherStudio").apply {
                    mkdirs()
                }
                val dest = File(picturesDir, fileName)
                file.copyTo(dest, overwrite = true)
                MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), arrayOf("image/png"), null)
                "Miniatura guardada en ${dest.name}."
            }
        }
    }

    fun buildThumbnailShareIntent(filePath: String, title: String): Intent {
        val file = File(filePath)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun drawCenterCrop(canvas: Canvas, source: Bitmap, targetW: Int, targetH: Int) {
        val scale = maxOf(targetW.toFloat() / source.width, targetH.toFloat() / source.height)
        val scaledW = source.width * scale
        val scaledH = source.height * scale
        val left = (targetW - scaledW) / 2f
        val top = (targetH - scaledH) / 2f
        val dst = RectF(left, top, left + scaledW, top + scaledH)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(source, null, dst, paint)
    }

    private fun drawFuturisticStudioBackdrop(canvas: Canvas, width: Int, height: Int) {
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                width.toFloat(),
                height.toFloat(),
                intArrayOf(
                    Color.parseColor("#080B14"),
                    Color.parseColor("#11172E"),
                    Color.parseColor("#2A124C"),
                ),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(65, 0, 229, 255)
        }
        canvas.drawCircle(width * 0.82f, height * 0.25f, 260f, glowPaint)

        val violetGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(70, 168, 85, 247)
        }
        canvas.drawCircle(width * 0.2f, height * 0.85f, 290f, violetGlow)

        val gridPaint = Paint().apply {
            color = Color.argb(26, 0, 229, 255)
            strokeWidth = 2f
        }
        for (x in 0..width step 80) {
            canvas.drawLine(x.toFloat(), 0f, x.toFloat(), height.toFloat(), gridPaint)
        }
        for (y in 0..height step 80) {
            canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), gridPaint)
        }
    }

    private fun drawCinematicVignette(canvas: Canvas, width: Int, height: Int) {
        val bottomScrim = Paint().apply {
            shader = LinearGradient(
                0f,
                height * 0.35f,
                0f,
                height.toFloat(),
                Color.TRANSPARENT,
                Color.argb(225, 6, 8, 16),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, height * 0.35f, width.toFloat(), height.toFloat(), bottomScrim)

        val leftScrim = Paint().apply {
            shader = LinearGradient(
                0f,
                0f,
                width * 0.65f,
                0f,
                Color.argb(180, 6, 8, 16),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width * 0.65f, height.toFloat(), leftScrim)
    }

    private fun drawThumbnailTypography(
        canvas: Canvas,
        width: Int,
        height: Int,
        headline: String,
        badgeLabel: String,
    ) {
        val displayTypeface = runCatching {
            ResourcesCompat.getFont(context, R.font.space_grotesk)
        }.getOrNull() ?: Typeface.DEFAULT_BOLD

        // Accent top-left badge
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E5FF")
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#080B14")
            textSize = 30f
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            letterSpacing = 0.08f
        }
        val badgeBounds = Rect()
        val cleanBadge = badgeLabel.take(22)
        badgeTextPaint.getTextBounds(cleanBadge, 0, cleanBadge.length, badgeBounds)
        val badgeRect = RectF(
            64f,
            56f,
            64f + badgeBounds.width() + 44f,
            56f + badgeBounds.height() + 34f,
        )
        canvas.drawRoundRect(badgeRect, 18f, 18f, badgePaint)
        canvas.drawText(cleanBadge, badgeRect.left + 22f, badgeRect.bottom - 17f, badgeTextPaint)

        // Headline text block in bottom-left safe area
        val textMaxWidth = (width * 0.78f).toInt()
        val shadowPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 98f
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            setShadowLayer(18f, 0f, 8f, Color.argb(230, 0, 0, 0))
        }
        val mainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 98f
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            setShadowLayer(14f, 0f, 6f, Color.argb(210, 0, 0, 0))
        }

        val cleanHeadline = headline.trim().take(42)
        val layout = StaticLayout.Builder.obtain(cleanHeadline, 0, cleanHeadline.length, mainPaint, textMaxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 0.96f)
            .setMaxLines(2)
            .build()
        val shadowLayout = StaticLayout.Builder.obtain(cleanHeadline, 0, cleanHeadline.length, shadowPaint, textMaxWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 0.96f)
            .setMaxLines(2)
            .build()

        val textY = (height - layout.height - 68).toFloat().coerceAtLeast(180f)
        // Cyan vertical accent bar next to headline
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#00E5FF")
        }
        canvas.drawRoundRect(
            RectF(64f, textY + 10f, 78f, textY + layout.height - 8f),
            7f,
            7f,
            barPaint,
        )

        canvas.save()
        canvas.translate(102f, textY)
        shadowLayout.draw(canvas)
        layout.draw(canvas)
        canvas.restore()
    }
}
