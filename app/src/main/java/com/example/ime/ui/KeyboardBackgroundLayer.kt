package com.example.ime.ui

import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.KeyboardBackgroundType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun KeyboardBackgroundLayer(
  backgroundType: KeyboardBackgroundType,
  mediaPath: String?,
  dimAlpha: Float,
  modifier: Modifier = Modifier,
) {
  val fileExists = remember(backgroundType, mediaPath) {
    backgroundType != KeyboardBackgroundType.NONE &&
      !mediaPath.isNullOrBlank() &&
      File(mediaPath).exists()
  }

  if (!fileExists || mediaPath == null) return

  Box(modifier = modifier) {
    when (backgroundType) {
      KeyboardBackgroundType.IMAGE -> {
        val imageBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = mediaPath) {
          value = withContext(Dispatchers.IO) {
            decodeSampledBitmap(mediaPath, maxDim = 1280)?.asImageBitmap()
          }
        }
        val bmp = imageBitmap
        if (bmp != null) {
          Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }

      KeyboardBackgroundType.VIDEO -> {
        key(mediaPath) {
          VideoLoopBackground(
            videoPath = mediaPath,
            modifier = Modifier.fillMaxSize(),
          )
        }
      }

      KeyboardBackgroundType.NONE -> Unit
    }

    // Contrast scrim so keys always remain crisp and readable
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0.15f, 0.85f)))
    )
  }
}

@Composable
private fun VideoLoopBackground(
  videoPath: String,
  modifier: Modifier = Modifier,
) {
  val holder = remember(videoPath) { VideoPlayerHolder() }

  DisposableEffect(videoPath) {
    onDispose {
      holder.release()
    }
  }

  AndroidView(
    modifier = modifier,
    factory = { ctx ->
      TextureView(ctx).apply {
        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
          override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
            holder.start(this@apply, surface, videoPath)
          }

          override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
            holder.applyCenterCropTransform(this@apply)
          }

          override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
            holder.release()
            return true
          }

          override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
        }
      }
    },
  )
}

private class VideoPlayerHolder {
  private var player: MediaPlayer? = null
  private var surface: Surface? = null
  private var videoWidth: Int = 0
  private var videoHeight: Int = 0

  fun start(textureView: TextureView, surfaceTexture: SurfaceTexture, path: String) {
    release()
    val newSurface = Surface(surfaceTexture)
    surface = newSurface
    val mp = MediaPlayer()
    player = mp
    try {
      mp.setDataSource(path)
      mp.setSurface(newSurface)
      mp.isLooping = true
      mp.setVolume(0f, 0f)
      mp.setOnVideoSizeChangedListener { _, w, h ->
        videoWidth = w
        videoHeight = h
        applyCenterCropTransform(textureView)
      }
      mp.setOnPreparedListener { prepared ->
        videoWidth = prepared.videoWidth
        videoHeight = prepared.videoHeight
        applyCenterCropTransform(textureView)
        prepared.start()
      }
      mp.prepareAsync()
    } catch (_: Exception) {
      release()
    }
  }

  fun applyCenterCropTransform(textureView: TextureView) {
    val viewW = textureView.width.toFloat()
    val viewH = textureView.height.toFloat()
    if (viewW <= 0f || viewH <= 0f || videoWidth <= 0 || videoHeight <= 0) return

    val scaleX = viewW / videoWidth.toFloat()
    val scaleY = viewH / videoHeight.toFloat()
    val maxScale = maxOf(scaleX, scaleY)

    val scaledW = maxScale / scaleX
    val scaledH = maxScale / scaleY

    val matrix = Matrix()
    matrix.setScale(scaledW, scaledH, viewW / 2f, viewH / 2f)
    textureView.setTransform(matrix)
  }

  fun release() {
    runCatching { player?.stop() }
    runCatching { player?.release() }
    player = null
    runCatching { surface?.release() }
    surface = null
  }
}

private fun decodeSampledBitmap(path: String, maxDim: Int): android.graphics.Bitmap? {
  return try {
    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, opts)
    val maxSide = maxOf(opts.outWidth, opts.outHeight)
    var sample = 1
    while (maxSide / sample > maxDim * 2) {
      sample *= 2
    }
    BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample })
  } catch (_: Exception) {
    null
  }
}
