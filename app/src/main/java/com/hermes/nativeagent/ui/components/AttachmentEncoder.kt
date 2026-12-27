package com.hermes.nativeagent.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import com.hermes.nativeagent.core.llm.ImageAttachment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

object AttachmentEncoder {

    suspend fun loadImage(context: Context, uri: Uri, maxDim: Int = 1280): Result<ImageAttachment> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                val name = resolveFileName(context, uri) ?: "gambar.jpg"
                val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Tidak dapat membaca gambar")
                val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                    ?: error("Format gambar tidak didukung")
                val scaled = scaleDown(decoded, maxDim)
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                if (scaled !== decoded) scaled.recycle()
                decoded.recycle()
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                ImageAttachment(
                    mimeType = "image/jpeg",
                    base64Data = b64,
                    fileName = name
                )
            }
        }

    suspend fun loadTextFile(context: Context, uri: Uri, maxChars: Int = 16_000): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val name = resolveFileName(context, uri) ?: "lampiran.txt"
                val text = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    ?: error("Tidak dapat membaca file")
                name to text.take(maxChars)
            }
        }

    private fun resolveFileName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()

    private fun scaleDown(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val largest = maxOf(w, h)
        if (largest <= maxDim) return src
        val ratio = maxDim.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
