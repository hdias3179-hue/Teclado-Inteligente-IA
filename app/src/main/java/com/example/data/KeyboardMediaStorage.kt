package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object KeyboardMediaStorage {

  private const val DIR_NAME = "keyboard_bg"
  private const val MAX_IMAGE_DIM = 1440

  suspend fun savePickedBackground(
    context: Context,
    uri: Uri,
    type: KeyboardBackgroundType,
  ): String? = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val dir = File(appCtx.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    // Remove previous saved background files so storage stays clean
    dir.listFiles()?.forEach { file ->
      runCatching { file.delete() }
    }

    val stamp = System.currentTimeMillis()
    return@withContext when (type) {
      KeyboardBackgroundType.IMAGE -> saveScaledImage(appCtx, uri, File(dir, "bg_image_$stamp.jpg"))
      KeyboardBackgroundType.VIDEO -> copyVideoFile(appCtx, uri, File(dir, "bg_video_$stamp.mp4"))
      KeyboardBackgroundType.NONE -> null
    }
  }

  fun clearSavedBackgrounds(context: Context) {
    val dir = File(context.applicationContext.filesDir, DIR_NAME)
    if (dir.exists()) {
      dir.listFiles()?.forEach { runCatching { it.delete() } }
    }
  }

  private fun saveScaledImage(context: Context, uri: Uri, dest: File): String? {
    return try {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }

      val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
      var sampleSize = 1
      while (maxSide / sampleSize > MAX_IMAGE_DIM * 2) {
        sampleSize *= 2
      }

      val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
      val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, decodeOpts)
      } ?: return null

      val finalBitmap = if (maxOf(decoded.width, decoded.height) > MAX_IMAGE_DIM) {
        val scale = MAX_IMAGE_DIM.toFloat() / maxOf(decoded.width, decoded.height).toFloat()
        val w = (decoded.width * scale).toInt().coerceAtLeast(1)
        val h = (decoded.height * scale).toInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(decoded, w, h, true).also {
          if (it != decoded) decoded.recycle()
        }
      } else {
        decoded
      }

      FileOutputStream(dest).use { out ->
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
      }
      finalBitmap.recycle()
      dest.absolutePath
    } catch (_: Exception) {
      runCatching { dest.delete() }
      null
    }
  }

  private fun copyVideoFile(context: Context, uri: Uri, dest: File): String? {
    return try {
      context.contentResolver.openInputStream(uri)?.use { input ->
        FileOutputStream(dest).use { output ->
          input.copyTo(output, bufferSize = 32 * 1024)
        }
      } ?: return null
      if (dest.length() > 0L) dest.absolutePath else {
        dest.delete()
        null
      }
    } catch (_: Exception) {
      runCatching { dest.delete() }
      null
    }
  }
}
