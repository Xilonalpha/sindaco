package com.example.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.integrity.IntegrityGuard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

data class SanitizedPhotoResult(
    val sanitizedFilePath: String,
    val bitmap: Bitmap,
    val mimeType: String,
    val fileSizeBytes: Long,
    val sha256Hash: String,
    val exifStripped: Boolean = true
)

/**
 * Privacy-first photo processor (P0 vertical workflow):
 * - Validates MIME type and maximum file size (<= 5 MB).
 * - Decodes & re-encodes bitmap as clean JPEG to strip ALL sensitive EXIF metadata
 *   (device serial, embedded camera GPS, owner tags) from distributed copies.
 * - Stores sanitized evidence exclusively in app-private storage (zero broad storage permissions).
 */
object MediaPrivacyProcessor {

    private const val MAX_DIMENSION_PX = 1280

    fun createPrivateCaptureUri(context: Context): Pair<Uri, File> {
        val dir = File(context.cacheDir, "civic_captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return uri to file
    }

    suspend fun sanitizeAndHashPhoto(
        context: Context,
        sourceUri: Uri
    ): Result<SanitizedPhotoResult> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val detectedMime = resolver.getType(sourceUri)?.lowercase() ?: "image/jpeg"
            require(detectedMime in IntegrityGuard.ALLOWED_IMAGE_MIMES) {
                "Tipo MIME non consentito ($detectedMime). Ammessi solo JPEG, PNG, WebP."
            }

            val rawBytes = resolver.openInputStream(sourceUri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    require(total <= IntegrityGuard.MAX_MEDIA_BYTES * 2) {
                        "Immagine sorgente troppo grande prima della compressione."
                    }
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            } ?: error("Impossibile leggere il file immagine selezionato.")

            // Decode bounds first for safe memory footprint
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            require(bounds.outWidth > 0 && bounds.outHeight > 0) {
                "File immagine non valido o corrotto."
            }

            var sampleSize = 1
            while (bounds.outWidth / sampleSize > MAX_DIMENSION_PX * 2 ||
                bounds.outHeight / sampleSize > MAX_DIMENSION_PX * 2
            ) {
                sampleSize *= 2
            }

            val decoded = BitmapFactory.decodeByteArray(
                rawBytes,
                0,
                rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: error("Decodifica immagine fallita.")

            val scaled = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)

            // Re-compressing via Bitmap.compress strips all EXIF metadata completely
            val cleanStream = ByteArrayOutputStream()
            check(scaled.compress(Bitmap.CompressFormat.JPEG, 85, cleanStream)) { "Compressione foto fallita." }
            val cleanBytes = cleanStream.toByteArray()

            require(IntegrityGuard.isValidMediaUpload("image/jpeg", cleanBytes.size.toLong())) {
                "Immagine sanitizzata supera il limite di 5 MB (${cleanBytes.size} byte)."
            }

            val sha256 = IntegrityGuard.sha256Bytes(cleanBytes)
            val privateDir = File(context.filesDir, "sanitized_evidence").apply { mkdirs() }
            val outFile = File(privateDir, "ev_${UUID.randomUUID()}_${sha256.take(12)}.jpg")
            val atomic = android.util.AtomicFile(outFile)
            val stream = atomic.startWrite()
            try {
                stream.write(cleanBytes)
                atomic.finishWrite(stream)
            } catch (e: Exception) {
                atomic.failWrite(stream)
                throw e
            }

            SanitizedPhotoResult(
                sanitizedFilePath = outFile.absolutePath,
                bitmap = scaled,
                mimeType = "image/jpeg",
                fileSizeBytes = cleanBytes.size.toLong(),
                sha256Hash = sha256,
                exifStripped = true
            )
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        val newW = (w * ratio).toInt().coerceAtLeast(1)
        val newH = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
