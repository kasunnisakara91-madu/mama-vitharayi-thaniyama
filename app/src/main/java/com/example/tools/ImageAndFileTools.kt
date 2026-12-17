package com.example.tools

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class ImageFormatOption(val label: String, val ext: String, val mimeType: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WEBP", "webp", "image/webp")
}

enum class StickerShape(val label: String) {
    ROUNDED("Cyber Rounded"),
    CIRCLE("Neon Circle"),
    HEXAGON("Cyber Hex")
}

data class ProcessedFileResult(
    val file: File,
    val originalBytes: Long,
    val outputBytes: Long,
    val width: Int,
    val height: Int,
    val mimeType: String
)

data class ManagedFileItem(
    val file: File,
    val name: String,
    val folder: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val mimeType: String
)

object ImageAndFileTools {

    fun exportsDir(context: Context): File =
        File(context.filesDir, "exports").apply { mkdirs() }

    fun downloadsDir(context: Context): File =
        File(context.filesDir, "downloads").apply { mkdirs() }

    suspend fun loadBitmapFromUri(context: Context, uri: Uri, maxDim: Int = 2048): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                var sample = 1
                while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            }.getOrNull()
        }

    private fun getUriSizeBytes(context: Context, uri: Uri): Long {
        return runCatching {
            context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: 0L
        }.getOrDefault(0L)
    }

    private fun compressFormatFor(option: ImageFormatOption): Bitmap.CompressFormat {
        return when (option) {
            ImageFormatOption.JPEG -> Bitmap.CompressFormat.JPEG
            ImageFormatOption.PNG -> Bitmap.CompressFormat.PNG
            ImageFormatOption.WEBP -> {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
        }
    }

    suspend fun compressOrConvertImage(
        context: Context,
        uri: Uri,
        format: ImageFormatOption,
        quality: Int,
        prefix: String = "img"
    ): Result<ProcessedFileResult> = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = loadBitmapFromUri(context, uri)
                ?: throw IllegalArgumentException("Unable to decode selected image.")
            val originalSize = getUriSizeBytes(context, uri)
            val outFile = File(exportsDir(context), "${prefix}_${System.currentTimeMillis()}.${format.ext}")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(compressFormatFor(format), quality.coerceIn(10, 100), fos)
            }
            ProcessedFileResult(
                file = outFile,
                originalBytes = originalSize,
                outputBytes = outFile.length(),
                width = bitmap.width,
                height = bitmap.height,
                mimeType = format.mimeType
            )
        }
    }

    suspend fun resizeImage(
        context: Context,
        uri: Uri,
        targetWidth: Int,
        targetHeight: Int,
        keepAspect: Boolean,
        format: ImageFormatOption = ImageFormatOption.PNG
    ): Result<ProcessedFileResult> = withContext(Dispatchers.IO) {
        runCatching {
            val source = loadBitmapFromUri(context, uri, maxDim = 4096)
                ?: throw IllegalArgumentException("Unable to decode selected image.")
            val originalSize = getUriSizeBytes(context, uri)
            val finalW: Int
            val finalH: Int
            if (keepAspect) {
                val ratio = minOf(
                    targetWidth.toFloat() / source.width,
                    targetHeight.toFloat() / source.height
                )
                finalW = (source.width * ratio).toInt().coerceAtLeast(16)
                finalH = (source.height * ratio).toInt().coerceAtLeast(16)
            } else {
                finalW = targetWidth.coerceIn(16, 4096)
                finalH = targetHeight.coerceIn(16, 4096)
            }

            val resized = Bitmap.createScaledBitmap(source, finalW, finalH, true)
            val outFile = File(exportsDir(context), "resized_${finalW}x${finalH}_${System.currentTimeMillis()}.${format.ext}")
            FileOutputStream(outFile).use { fos ->
                resized.compress(compressFormatFor(format), 95, fos)
            }
            ProcessedFileResult(
                file = outFile,
                originalBytes = originalSize,
                outputBytes = outFile.length(),
                width = finalW,
                height = finalH,
                mimeType = format.mimeType
            )
        }
    }

    suspend fun createSticker(
        context: Context,
        uri: Uri,
        shape: StickerShape,
        caption: String,
        neonBorder: Boolean
    ): Result<ProcessedFileResult> = withContext(Dispatchers.IO) {
        runCatching {
            val source = loadBitmapFromUri(context, uri, maxDim = 1024)
                ?: throw IllegalArgumentException("Unable to decode image for sticker.")
            val originalSize = getUriSizeBytes(context, uri)
            val size = 512
            val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(output)

            // Center-crop source to 512x512
            val scale = maxOf(size.toFloat() / source.width, size.toFloat() / source.height)
            val dx = (size - source.width * scale) / 2f
            val dy = (size - source.height * scale) / 2f
            val matrix = Matrix().apply {
                postScale(scale, scale)
                postTranslate(dx, dy)
            }

            val clipPath = Path().apply {
                when (shape) {
                    StickerShape.CIRCLE -> addCircle(size / 2f, size / 2f, size * 0.46f, Path.Direction.CW)
                    StickerShape.ROUNDED -> addRoundRect(RectF(20f, 20f, size - 20f, size - 20f), 72f, 72f, Path.Direction.CW)
                    StickerShape.HEXAGON -> {
                        val cx = size / 2f
                        val cy = size / 2f
                        val r = size * 0.46f
                        for (i in 0 until 6) {
                            val angle = Math.toRadians((60.0 * i - 30.0))
                            val px = (cx + r * kotlin.math.cos(angle)).toFloat()
                            val py = (cy + r * kotlin.math.sin(angle)).toFloat()
                            if (i == 0) moveTo(px, py) else lineTo(px, py)
                        }
                        close()
                    }
                }
            }

            val saveCount = canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restoreToCount(saveCount)

            if (neonBorder) {
                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 12f
                    color = Color.parseColor("#00F5D4")
                }
                canvas.drawPath(clipPath, borderPaint)
            }

            if (caption.isNotBlank()) {
                val cleanText = caption.trim().take(24)
                val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#070B19")
                    textSize = 42f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                    style = Paint.Style.STROKE
                    strokeWidth = 10f
                }
                val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 42f
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText(cleanText, size / 2f, size - 54f, strokePaint)
                canvas.drawText(cleanText, size / 2f, size - 54f, textPaint)
            }

            val outFile = File(exportsDir(context), "sticker_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                output.compress(Bitmap.CompressFormat.PNG, 100, fos)
            }
            ProcessedFileResult(
                file = outFile,
                originalBytes = originalSize,
                outputBytes = outFile.length(),
                width = size,
                height = size,
                mimeType = "image/png"
            )
        }
    }

    suspend fun imagesToPdf(
        context: Context,
        uris: List<Uri>,
        titlePrefix: String = "ninja_doc"
    ): Result<ProcessedFileResult> = withContext(Dispatchers.IO) {
        runCatching {
            require(uris.isNotEmpty()) { "Select at least one image." }
            val pdfDoc = PdfDocument()
            var totalOriginal = 0L
            val pageW = 1080
            val pageH = 1528

            uris.forEachIndexed { index, uri ->
                val bmp = loadBitmapFromUri(context, uri, maxDim = 1600) ?: return@forEachIndexed
                totalOriginal += getUriSizeBytes(context, uri)
                val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                val page = pdfDoc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val margin = 48f
                val availW = pageW - margin * 2
                val availH = pageH - margin * 2
                val scale = minOf(availW / bmp.width, availH / bmp.height)
                val drawW = bmp.width * scale
                val drawH = bmp.height * scale
                val left = (pageW - drawW) / 2f
                val top = (pageH - drawH) / 2f
                canvas.drawBitmap(bmp, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                pdfDoc.finishPage(page)
            }

            require(pdfDoc.pages.isNotEmpty()) { "Could not decode any selected images." }
            val outFile = File(exportsDir(context), "${titlePrefix}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(outFile).use { fos ->
                pdfDoc.writeTo(fos)
            }
            pdfDoc.close()

            ProcessedFileResult(
                file = outFile,
                originalBytes = totalOriginal,
                outputBytes = outFile.length(),
                width = pageW,
                height = pageH,
                mimeType = "application/pdf"
            )
        }
    }

    suspend fun listManagedFiles(context: Context): List<ManagedFileItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<ManagedFileItem>()
        listOf("Exports" to exportsDir(context), "Downloads" to downloadsDir(context)).forEach { (label, dir) ->
            dir.listFiles()?.filter { it.isFile }?.forEach { file ->
                val ext = file.extension.lowercase()
                val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                    ?: when (ext) {
                        "apk" -> "application/vnd.android.package-archive"
                        "pdf" -> "application/pdf"
                        "m4a", "mp3" -> "audio/mp4"
                        else -> "application/octet-stream"
                    }
                result.add(
                    ManagedFileItem(
                        file = file,
                        name = file.name,
                        folder = label,
                        sizeBytes = file.length(),
                        lastModified = file.lastModified(),
                        mimeType = mime
                    )
                )
            }
        }
        result.sortedByDescending { it.lastModified }
    }

    fun getShareUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
    }

    fun shareFile(context: Context, file: File, mimeType: String) {
        val uri = getShareUri(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
    }

    fun openFileWithSystem(context: Context, file: File, mimeType: String): Boolean {
        return runCatching {
            val uri = getShareUri(context, file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return "${"%.1f".format(kb)} KB"
        val mb = kb / 1024.0
        return "${"%.2f".format(mb)} MB"
    }
}
