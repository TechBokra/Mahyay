package com.mahyay.app.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream

/**
 * صورة البلاغ: تُصغَّر وتُعاد كتابتها JPEG (فتسقط بيانات الموقع وغيرها من الملف الأصلي)، وتُحفظ داخل مستند البلاغ
 * نفسه لأن Firebase Storage خارج الخطة المجانية. حد المستند 1 ميغابايت، والحد هنا أقل بكثير.
 */
internal object ReportImage {
    private const val MAX_SIDE = 1600
    private const val MAX_BYTES = 300_000

    fun encode(context: Context, uri: Uri): String? = try {
        var bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = MAX_SIDE.toFloat() / maxOf(info.size.width, info.size.height)
            if (scale < 1f) decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1), (info.size.height * scale).toInt().coerceAtLeast(1))
        }
        var bytes = jpeg(bitmap, 75)
        var quality = 60
        while (bytes.size > MAX_BYTES) {
            if (quality < 40) {
                bitmap = Bitmap.createScaledBitmap(bitmap, (bitmap.width * 3 / 4).coerceAtLeast(1), (bitmap.height * 3 / 4).coerceAtLeast(1), true)
                quality = 60
            }
            bytes = jpeg(bitmap, quality)
            quality -= 15
        }
        "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
    } catch (e: Exception) {
        Log.w("ReportImage", "encode failed", e)
        null
    }

    private fun jpeg(b: Bitmap, quality: Int): ByteArray =
        ByteArrayOutputStream().also { b.compress(Bitmap.CompressFormat.JPEG, quality, it) }.toByteArray()
}
