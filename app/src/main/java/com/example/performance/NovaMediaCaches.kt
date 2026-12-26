package com.example.performance

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.runtime.Immutable
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Shared, heap-byte-bounded thumbnail cache for decrypted photos, video / video-note frames.
 * Automatically scales byte capacity from low-RAM Entry devices (2 GB) to Flagships (12+ GB),
 * and trims gracefully under Android memory pressure callbacks.
 */
object NovaMediaThumbCache {
  @Volatile
  private var maxSizeKb: Int = 12 * 1024

  @Volatile
  var preferRgb565Thumbs: Boolean = true
    private set

  private val cache = object : LruCache<String, Bitmap>(12 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int {
      if (value.isRecycled) return 1
      return (value.allocationByteCount / 1024).coerceAtLeast(1)
    }
  }

  fun configure(
    memoryClassMb: Int,
    isLowRam: Boolean,
    preferRgb565: Boolean,
    isUltraLowEnd: Boolean = false,
  ) {
    preferRgb565Thumbs = preferRgb565 || isLowRam || isUltraLowEnd
    val targetKb = when {
      isUltraLowEnd || memoryClassMb <= 128 -> 3 * 1024
      isLowRam || memoryClassMb <= 192 -> 6 * 1024
      memoryClassMb >= 384 -> 28 * 1024
      else -> 14 * 1024
    }
    maxSizeKb = targetKb
    synchronized(cache) {
      cache.resize(targetKb)
    }
  }

  private fun keyFor(file: File): String =
    "${file.absolutePath}:${file.length()}:${file.lastModified()}"

  fun get(file: File): Bitmap? {
    val key = keyFor(file)
    val bmp = synchronized(cache) { cache.get(key) }
    return if (bmp != null && !bmp.isRecycled) bmp else null
  }

  fun getByKey(key: String): Bitmap? {
    val bmp = synchronized(cache) { cache.get(key) }
    return if (bmp != null && !bmp.isRecycled) bmp else null
  }

  fun put(file: File, bitmap: Bitmap) {
    if (bitmap.isRecycled) return
    val key = keyFor(file)
    synchronized(cache) {
      cache.put(key, bitmap)
    }
  }

  fun putByKey(key: String, bitmap: Bitmap) {
    if (bitmap.isRecycled) return
    synchronized(cache) {
      cache.put(key, bitmap)
    }
  }

  fun currentSizeKb(): Int = synchronized(cache) { cache.size() }

  fun maxCapacityKb(): Int = maxSizeKb

  fun hitRatePercent(): Int = synchronized(cache) {
    val hits = cache.hitCount()
    val misses = cache.missCount()
    val total = hits + misses
    if (total <= 0) 0 else ((hits.toFloat() / total.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
  }

  fun trimToHalf() {
    synchronized(cache) {
      cache.trimToSize((cache.size() / 2).coerceAtLeast(0))
    }
  }

  fun removeMatching(keyFragment: String) {
    if (keyFragment.isBlank()) return
    synchronized(cache) {
      val keys = cache.snapshot().keys.filter { it.contains(keyFragment) }
      keys.forEach { cache.remove(it) }
    }
  }

  fun clear() {
    synchronized(cache) {
      cache.evictAll()
    }
  }
}

object NovaBitmapDecoder {
  fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, maxDimPx: Int): Int {
    if (srcWidth <= 0 || srcHeight <= 0 || maxDimPx <= 0) return 1
    var inSampleSize = 1
    var halfW = srcWidth
    var halfH = srcHeight
    while (max(halfW, halfH) > maxDimPx) {
      halfW /= 2
      halfH /= 2
      if (max(halfW, halfH) < maxDimPx / 2 && inSampleSize > 1) break
      inSampleSize *= 2
    }
    return inSampleSize.coerceAtLeast(1)
  }

  fun decodeSampledBitmapFromFile(
    file: File,
    maxDimPx: Int = 1440,
    preferRgb565: Boolean = false,
  ): Bitmap? {
    if (!file.exists() || !file.isFile) return null
    return runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeFile(file.absolutePath, bounds)
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
      val opts = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
        inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
      }
      BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull()
  }

  fun decodeSampledBitmapFromUri(
    context: Context,
    uri: Uri,
    maxDimPx: Int = 1600,
    preferRgb565: Boolean = false,
  ): Bitmap? {
    return runCatching {
      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
      }
      if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
      val opts = BitmapFactory.Options().apply {
        inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimPx)
        inPreferredConfig = if (preferRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
      }
      context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, opts)
      }
    }.getOrNull()
  }
}

@Immutable
data class NovaCacheBreakdown(
  val imagesBytes: Long = 0L,
  val audioBytes: Long = 0L,
  val videoBytes: Long = 0L,
  val wallpaperBytes: Long = 0L,
  val otherBytes: Long = 0L,
  val fileCount: Int = 0,
  val memoryCacheKb: Int = 0,
  val memoryCacheMaxKb: Int = 1,
  val memoryCacheHitPercent: Int = 0,
  val usedHeapMb: Int = 0,
  val maxHeapMb: Int = 256,
  val gifBytes: Long = 0L,
) {
  val totalDiskBytes: Long
    get() = imagesBytes + audioBytes + videoBytes + wallpaperBytes + gifBytes + otherBytes
}

object NovaCacheAnalyzer {
  fun inspect(context: Context): NovaCacheBreakdown {
    var images = 0L
    var audio = 0L
    var video = 0L
    var wallpapers = 0L
    var gifs = 0L
    var other = 0L
    var count = 0

    fun scanDir(dir: File?, forceCategory: String? = null) {
      if (dir == null || !dir.exists()) return
      val files = dir.listFiles() ?: return
      for (entry in files) {
        if (entry.isDirectory) {
          val nextCat = when (entry.name.lowercase()) {
            "chat_wallpapers" -> "WALLPAPER"
            "voice_records" -> "AUDIO"
            "photo_editor" -> "IMAGE"
            "nova_gif_cache", "nova_gifs" -> "GIF"
            else -> forceCategory
          }
          scanDir(entry, nextCat)
        } else if (entry.isFile) {
          val len = entry.length().coerceAtLeast(0L)
          count++
          val ext = entry.extension.lowercase()
          val name = entry.name.lowercase()
          when {
            forceCategory == "WALLPAPER" || name.startsWith("wallpaper_") -> wallpapers += len
            forceCategory == "GIF" || ext == "gif" -> gifs += len
            forceCategory == "IMAGE" || ext in setOf("jpg", "jpeg", "png", "webp", "bmp") -> images += len
            forceCategory == "AUDIO" || ext in setOf("m4a", "mp3", "aac", "ogg", "opus", "wav") -> audio += len
            ext in setOf("mp4", "mov", "webm", "mkv", "3gp") -> video += len
            else -> other += len
          }
        }
      }
    }

    runCatching { scanDir(context.cacheDir) }
    runCatching { scanDir(File(context.filesDir, "nova_decrypted_media")) }
    runCatching { scanDir(File(context.filesDir, "chat_wallpapers"), "WALLPAPER") }

    val rt = Runtime.getRuntime()
    val usedHeap = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt().coerceAtLeast(1)
    val maxHeap = (rt.maxMemory() / (1024L * 1024L)).toInt().coerceAtLeast(usedHeap)

    return NovaCacheBreakdown(
      imagesBytes = images,
      audioBytes = audio,
      videoBytes = video,
      wallpaperBytes = wallpapers,
      otherBytes = other,
      fileCount = count,
      memoryCacheKb = NovaMediaThumbCache.currentSizeKb(),
      memoryCacheMaxKb = NovaMediaThumbCache.maxCapacityKb().coerceAtLeast(1),
      memoryCacheHitPercent = NovaMediaThumbCache.hitRatePercent(),
      usedHeapMb = usedHeap,
      maxHeapMb = maxHeap,
      gifBytes = gifs,
    )
  }

  fun smartClearMediaCache(context: Context, keepWallpapers: Boolean = true): Long {
    var freed = 0L
    fun clearDir(dir: File?, skipWallpapers: Boolean) {
      if (dir == null || !dir.exists()) return
      dir.listFiles()?.forEach { f ->
        if (f.isDirectory) {
          if (skipWallpapers && f.name == "chat_wallpapers") return@forEach
          clearDir(f, skipWallpapers)
        } else if (f.isFile) {
          if (skipWallpapers && f.name.startsWith("wallpaper_")) return@forEach
          val len = f.length()
          if (runCatching { f.delete() }.getOrDefault(false)) {
            freed += len
          }
        }
      }
    }
    clearDir(context.cacheDir, keepWallpapers)
    clearDir(File(context.filesDir, "nova_decrypted_media"), keepWallpapers)
    if (!keepWallpapers) {
      clearDir(File(context.filesDir, "chat_wallpapers"), false)
    }
    NovaMediaThumbCache.clear()
    return freed
  }

  fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes Б"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f КБ", kb)
    val mb = kb / 1024.0
    return String.format(java.util.Locale.US, "%.1f МБ", mb)
  }
}
