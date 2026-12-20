package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

object MediaUtils {
    suspend fun compressUriToBase64(context: Context, uri: Uri, maxDim: Int = 360, quality: Int = 58): String? =
        withContext(Dispatchers.IO) {
            try {
                val inputStream = context.contentResolver.openInputStream(uri) ?: return@withContext null
                val original = inputStream.use { BitmapFactory.decodeStream(it) } ?: return@withContext null
                val width = original.width
                val height = original.height
                val largest = max(width, height)
                val scaled = if (largest > maxDim && largest > 0) {
                    val ratio = maxDim.toFloat() / largest.toFloat()
                    val newW = (width * ratio).toInt().coerceAtLeast(1)
                    val newH = (height * ratio).toInt().coerceAtLeast(1)
                    Bitmap.createScaledBitmap(original, newW, newH, true)
                } else {
                    original
                }
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                if (scaled !== original) scaled.recycle()
                original.recycle()
                val bytes = out.toByteArray()
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                // Keep comfortably under Firestore rule size limit (240KB per post photo / 280KB gallery)
                if (encoded.length > 220_000) null else encoded
            } catch (_: Exception) {
                null
            }
        }

    fun decodeBase64Bitmap(base64: String): Bitmap? {
        if (base64.isBlank()) return null
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun formatRelativeTime(timestamp: Timestamp?): String {
        val date = timestamp?.toDate() ?: return "just now"
        val diffMillis = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
        val minutes = diffMillis / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 1 -> "just now"
            minutes == 1L -> "1 min"
            minutes < 60 -> "$minutes mins"
            hours == 1L -> "1 hr"
            hours < 24 -> "$hours hrs"
            days == 1L -> "yesterday"
            days < 7 -> "$days days"
            else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(date.time))
        }
    }
}
