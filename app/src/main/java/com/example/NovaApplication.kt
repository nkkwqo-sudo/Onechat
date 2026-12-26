package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.os.Build
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.imageLoader
import coil.memory.MemoryCache
import com.example.data.local.NovaLocalChatHistoryCache
import com.example.data.remote.NovaBackgroundSyncWorker
import com.example.data.remote.NovaNotifications
import com.example.performance.NovaMediaThumbCache
import com.example.performance.NovaPerformanceOptimizer
import com.example.ui.components.NovaAvatarBitmapCache
import com.example.ui.components.NovaGifCatalog
import java.io.File

class NovaApplication : Application(), ImageLoaderFactory {
  override fun onCreate() {
    super.onCreate()
    NovaPerformanceOptimizer.resolveConfig(this)
    NovaNotifications.ensureAllChannels(this)
    val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    if (!isRobolectric) {
      NovaBackgroundSyncWorker.schedulePeriodic(this)
      runCatching {
        ProcessLifecycleOwner.get().lifecycle.addObserver(
          object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
              NovaBackgroundSyncWorker.markForeground(true)
            }

            override fun onStop(owner: LifecycleOwner) {
              NovaBackgroundSyncWorker.markForeground(false)
              NovaBackgroundSyncWorker.enqueueImmediate(this@NovaApplication)
            }
          },
        )
      }
    }
  }

  override fun newImageLoader(): ImageLoader {
    val perf = NovaPerformanceOptimizer.current(this)
    return ImageLoader.Builder(this)
      .components {
        if (Build.VERSION.SDK_INT >= 28) {
          add(ImageDecoderDecoder.Factory())
        } else {
          add(GifDecoder.Factory())
        }
      }
      .allowRgb565(perf.preferRgb565)
      .allowHardware(Build.VERSION.SDK_INT >= 26 && !perf.isLowRamDevice)
      .bitmapConfig(if (perf.preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888)
      .memoryCache {
        MemoryCache.Builder(this)
          .maxSizePercent(perf.imageMemoryCachePercent)
          .build()
      }
      .diskCache {
        DiskCache.Builder()
          .directory(File(cacheDir, "nova_image_cache"))
          .maxSizeBytes(
            when {
              perf.isUltraLowEnd -> 12L * 1024L * 1024L
              perf.isLowRamDevice -> 24L * 1024L * 1024L
              else -> 48L * 1024L * 1024L
            },
          )
          .build()
      }
      .crossfade(perf.imageCrossfadeMs)
      .respectCacheHeaders(false)
      .build()
  }

  @Suppress("DEPRECATION")
  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    when {
      level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> {
        NovaMediaThumbCache.clear()
        NovaAvatarBitmapCache.clear()
        NovaGifCatalog.clearMemoryIndex()
        NovaLocalChatHistoryCache.trimMemoryCache(0)
        runCatching { imageLoader.memoryCache?.clear() }
      }
      level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
        NovaMediaThumbCache.trimToHalf()
        NovaAvatarBitmapCache.trimToHalf()
        NovaLocalChatHistoryCache.trimMemoryCache(4)
      }
      level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> {
        NovaMediaThumbCache.clear()
        NovaAvatarBitmapCache.trimToHalf()
        NovaGifCatalog.clearMemoryIndex()
        NovaLocalChatHistoryCache.trimMemoryCache(2)
        runCatching { imageLoader.memoryCache?.clear() }
      }
      level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
        NovaMediaThumbCache.trimToHalf()
        NovaAvatarBitmapCache.trimToHalf()
        NovaLocalChatHistoryCache.trimMemoryCache(4)
      }
    }
  }

  override fun onLowMemory() {
    super.onLowMemory()
    NovaMediaThumbCache.clear()
    NovaAvatarBitmapCache.clear()
    NovaGifCatalog.clearMemoryIndex()
    NovaLocalChatHistoryCache.trimMemoryCache(0)
    runCatching { imageLoader.memoryCache?.clear() }
  }
}
