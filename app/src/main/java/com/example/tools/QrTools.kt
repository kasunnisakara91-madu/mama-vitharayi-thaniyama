package com.example.tools

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object QrTools {

    fun generateQrBitmap(
        content: String,
        sizePx: Int = 640,
        foregroundColor: Int = Color.parseColor("#070B19"),
        backgroundColor: Int = Color.parseColor("#FFFFFF")
    ): Result<Bitmap> = runCatching {
        require(content.isNotBlank()) { "QR content cannot be empty." }
        val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val offset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[offset + x] = if (matrix[x, y]) foregroundColor else backgroundColor
            }
        }
        Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    suspend fun saveQrBitmap(context: Context, bitmap: Bitmap): Result<File> =
        withContext(Dispatchers.IO) {
            runCatching {
                val outFile = File(
                    ImageAndFileTools.exportsDir(context),
                    "qr_${System.currentTimeMillis()}.png"
                )
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                }
                outFile
            }
        }

    fun decodeQrFromBitmap(bitmap: Bitmap): String? {
        return runCatching {
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, pixels)
            val binary = BinaryBitmap(HybridBinarizer(source))
            MultiFormatReader().decode(binary).text
        }.getOrNull()
    }

    fun decodeQrFromImageProxy(image: ImageProxy): String? {
        return runCatching {
            val yPlane = image.planes.firstOrNull() ?: return null
            val buffer = yPlane.buffer
            val data = ByteArray(buffer.remaining())
            buffer.get(data)
            val source = PlanarYUVLuminanceSource(
                data,
                image.width,
                image.height,
                0,
                0,
                image.width,
                image.height,
                false
            )
            val binary = BinaryBitmap(HybridBinarizer(source))
            MultiFormatReader().decode(binary).text
        }.getOrNull()
    }
}
