package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max

object MediaUploadHelper {
    private const val TAG = "MediaUploadHelper"
    private const val MAX_DIMENSION = 960
    private const val FALLBACK_MAX_DIMENSION = 520
    private const val MAX_INLINE_CHARS = 160_000

    /**
     * Compresses a picked image URI and uploads it to Firebase Storage at [storagePath].
     * If Firebase Storage has not yet been initialized in the Firebase Console, falls back
     * to a compact JPEG data URI (< 160 KB) so screenshots and verification docs still work
     * seamlessly in Phase 1 without blocking users.
     */
    suspend fun uploadImage(
        context: Context,
        uri: Uri,
        storagePath: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val uploadBytes = compressUriToJpeg(context, uri, MAX_DIMENSION, 78)
                ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image"))

            try {
                val storageRef = Firebase.storage.reference.child(storagePath)
                storageRef.putBytes(uploadBytes).await()
                val downloadUrl = storageRef.downloadUrl.await().toString()
                return@withContext Result.success(downloadUrl)
            } catch (e: CancellationException) {
                throw e
            } catch (storageError: Exception) {
                Log.w(TAG, "Firebase Storage unavailable ($storagePath), using compact inline fallback: ${storageError.message}")
                val fallbackBytes = compressUriToJpeg(context, uri, FALLBACK_MAX_DIMENSION, 55)
                    ?: uploadBytes
                val base64 = Base64.encodeToString(fallbackBytes, Base64.NO_WRAP)
                val dataUri = "data:image/jpeg;base64,$base64"
                if (dataUri.length <= MAX_INLINE_CHARS) {
                    return@withContext Result.success(dataUri)
                }
                val tinyBytes = compressUriToJpeg(context, uri, 360, 45) ?: fallbackBytes
                val tinyDataUri = "data:image/jpeg;base64,${Base64.encodeToString(tinyBytes, Base64.NO_WRAP)}"
                if (tinyDataUri.length <= MAX_INLINE_CHARS) {
                    Result.success(tinyDataUri)
                } else {
                    Result.failure(IllegalStateException("Selected image is too large. Please enable Firebase Storage or select a smaller image."))
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image upload failed", e)
            Result.failure(e)
        }
    }

    fun decodeBase64DataUri(value: String): Bitmap? {
        if (!value.startsWith("data:image")) return null
        val commaIndex = value.indexOf(',')
        if (commaIndex <= 0) return null
        return try {
            val bytes = Base64.decode(value.substring(commaIndex + 1), Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun compressUriToJpeg(
        context: Context,
        uri: Uri,
        maxDimension: Int,
        quality: Int
    ): ByteArray? {
        val original = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null

        val largest = max(original.width, original.height)
        val scaled = if (largest > maxDimension && largest > 0) {
            val scale = maxDimension.toFloat() / largest.toFloat()
            val targetW = (original.width * scale).toInt().coerceAtLeast(1)
            val targetH = (original.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(original, targetW, targetH, true)
        } else {
            original
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        if (scaled !== original) {
            scaled.recycle()
        }
        original.recycle()
        return out.toByteArray()
    }
}
