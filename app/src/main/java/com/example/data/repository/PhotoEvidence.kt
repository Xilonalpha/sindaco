package com.example.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

/** Re-encode selected evidence to remove EXIF; hash the actual uploaded bytes. */
object PhotoEvidence {
    suspend fun uploadSanitized(context: Context, uid: String, reportId: String, rawPath: String, expectedHash: String): Pair<String, String> {
        val bytes = withContext(Dispatchers.IO) {
            val root = java.io.File(context.filesDir, "sanitized_evidence").canonicalFile
            val file = java.io.File(rawPath).canonicalFile
            require(file.parentFile == root && file.name.endsWith(".jpg") && file.length() in 1L..5_000_000L)
            file.inputStream().use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(out.size() + n <= 5_000_000)
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            }.also { require(it.size in 1..5_000_000) }
        }
        val hash = com.example.core.integrity.IntegrityGuard.sha256Bytes(bytes)
        require(hash == expectedHash) { "Integrità foto non valida" }
        val path = "municipalities/084011/evidence/$uid/$reportId.jpg"
        val ref = FirebaseStorage.getInstance().reference.child(path)
        try {
            ref.putBytes(bytes, StorageMetadata.Builder().setContentType("image/jpeg").build()).await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            // Immutable storage: a previous attempt may already have uploaded the object.
            val existing = ref.getBytes(5_000_000L).await()
            require(com.example.core.integrity.IntegrityGuard.sha256Bytes(existing) == hash) {
                "Foto esistente diversa: ripetizione rifiutata"
            }
        }
        return path to hash
    }

    suspend fun upload(context: Context, uid: String, reportId: String, rawUri: String): Pair<String, String> {
        val bytes = withContext(Dispatchers.IO) {
            val uri = Uri.parse(rawUri)
            require(uri.scheme == "content") { "Foto non valida" }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            require(bounds.outWidth > 0 && bounds.outHeight > 0)
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
            val bitmap = requireNotNull(context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            })
            try {
                ByteArrayOutputStream().use { out ->
                    check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out))
                    out.toByteArray().also { require(it.size in 1..5_000_000) }
                }
            } finally { bitmap.recycle() }
        }
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it.toInt() and 255) }
        val path = "municipalities/084011/evidence/$uid/$reportId.jpg"
        FirebaseStorage.getInstance().reference.child(path).putBytes(bytes, StorageMetadata.Builder().setContentType("image/jpeg").build()).await()
        return path to hash
    }
}
