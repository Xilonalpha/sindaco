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
