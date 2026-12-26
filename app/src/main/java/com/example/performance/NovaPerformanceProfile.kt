package com.example.performance

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.local.NovaLocalChatHistoryCache
import com.example.security.NovaSecureWipeEngine
import com.example.ui.components.NovaAvatarBitmapCache
import com.example.ui.components.NovaGifCatalog
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi

enum class NovaPerfMode(val labelRu: String, val descRu: String) {
  AUTO("Авто (Все CPU)", "Автоподбор под Snapdragon, Helio/Dimensity, Exynos, Tensor, Kirin и Unisoc"),
  ECO("Эко (Базовые CPU)", "Минимум перерисовки, RGB_565, 2 потока крипто, экономия ОЗУ"),
  BALANCED("Баланс (Средние CPU)", "Оптимальный баланс плавности GPU и энергопотребления"),
  TURBO("Турбо (Мощные CPU)", "Максимум потоков E2EE, высокая частота кадров и расширенный кэш"),
  ;

  companion object {
    fun fromRaw(raw: String?): NovaPerfMode =
      when (raw) {
        "HELIO_ECO" -> ECO
        "HELIO_BALANCED" -> BALANCED
        "HELIO_TURBO" -> TURBO
        else -> entries.firstOrNull { it.name == raw } ?: AUTO
      }
  }
}

enum class SocTier(val labelRu: String) {
  ENTRY("Базовый / Энергоэффективный CPU"),
  MID("Сбалансированный средний CPU"),
  PERFORMANCE("Флагманский / Производительный CPU"),
}

@Immutable
data class NovaPerfConfig(
  val detectedChipLabel: String = "Универсальный ARM64/x86 CPU",
  val detectedTier: SocTier = SocTier.MID,
  val activeMode: NovaPerfMode = NovaPerfMode.AUTO,
  val cpuCores: Int = 8,
  val memoryClassMb: Int = 256,
  val isLowRamDevice: Boolean = false,
  val preferRgb565: Boolean = true,
  val imageMemoryCachePercent: Double = 0.14,
  val imageCrossfadeMs: Int = 90,
  val enablePulseAnimations: Boolean = true,
  val enableShimmerEffects: Boolean = false,
  val videoNoteBitrateBps: Int = 950_000,
  val videoNoteFrameRate: Int = 30,
  val cryptoParallelism: Int = 3,
  val searchChatLimit: Int = 28,
  val firestoreCacheMb: Long = 60L,
  val decryptedMessageCacheSize: Int = 450,
  val maxAvatarDecodePx: Int = 224,
  val wallpaperPatternDetailLevel: Int = 2,
  val maxDiskMediaCacheMb: Long = 160L,
  val maxChatSearchCacheRooms: Int = 18,
  val maxGifDiskCacheMb: Long = 28L,
  val gifPrewarmBatchSize: Int = 12,
  val allowBackdropBlur: Boolean = true,
  val allowInfiniteUiAnimations: Boolean = true,
  val cardShadowElevationDp: Int = 2,
  val isUltraLowEnd: Boolean = false,
  val prewarmOnBoot: Boolean = true,
  val maxAvatarCacheEntries: Int = 56,
  val maxVisibleMessagesWindow: Int = 180,
) {
  val isEcoMode: Boolean
    get() = activeMode == NovaPerfMode.ECO || (activeMode == NovaPerfMode.AUTO && detectedTier == SocTier.ENTRY)

  fun effectiveBlurDp(requestedDp: Float): Float {
    val safe = requestedDp.coerceIn(0f, 32f)
    if (!allowBackdropBlur || isEcoMode || isUltraLowEnd) return 0f
    return safe
  }

  val summaryBadgeRu: String
    get() = when {
      isUltraLowEnd ->
        "$detectedChipLabel • Ультра-Лайт • RGB565 • $cryptoParallelism поток"
      isEcoMode ->
        "$detectedChipLabel • Эко • RGB565 • $cryptoParallelism потока"
      activeMode == NovaPerfMode.TURBO || (activeMode == NovaPerfMode.AUTO && detectedTier == SocTier.PERFORMANCE) ->
        "$detectedChipLabel • Турбо • ${videoNoteFrameRate}fps • $cryptoParallelism потоков"
      else ->
        "$detectedChipLabel • Баланс • E2EE LruCache"
    }
}

val LocalNovaPerf = staticCompositionLocalOf { NovaPerfConfig() }

@Immutable
data class NovaOptimizationReport(
  val freedBytes: Long = 0L,
  val purgedExpiredMessages: Int = 0,
  val trimmedMemoryRooms: Int = 0,
  val usedHeapMb: Int = 0,
  val durationMs: Long = 0L,
)

object NovaPerformanceOptimizer {
  @Volatile
  private var cachedConfig: NovaPerfConfig? = null

  @OptIn(ExperimentalCoroutinesApi::class)
  @Volatile
  var cryptoDispatcher: CoroutineDispatcher = Dispatchers.Default.limitedParallelism(3)
    private set

  @OptIn(ExperimentalCoroutinesApi::class)
  @Volatile
  var mediaDispatcher: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(2)
    private set

  fun resolveConfig(
    context: Context,
    mode: NovaPerfMode = NovaPerfMode.AUTO,
    liteModeOverride: Boolean = false,
  ): NovaPerfConfig {
    val hardware = detectHardwareSnapshot(context)
    val effectiveTier = if (liteModeOverride) {
      SocTier.ENTRY
    } else {
      when (mode) {
        NovaPerfMode.AUTO -> hardware.tier
        NovaPerfMode.ECO -> SocTier.ENTRY
        NovaPerfMode.BALANCED -> SocTier.MID
        NovaPerfMode.TURBO -> SocTier.PERFORMANCE
      }
    }
    val effectiveMode = if (liteModeOverride) NovaPerfMode.ECO else mode
    val isRobolectric = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)
    val ultraWeak = liteModeOverride || (!isRobolectric && effectiveTier == SocTier.ENTRY && hardware.isVeryWeakDevice)
    val maxCores = hardware.cpuCores.coerceAtLeast(1)
    val config = when (effectiveTier) {
      SocTier.ENTRY -> NovaPerfConfig(
        detectedChipLabel = hardware.chipLabel,
        detectedTier = if (liteModeOverride) SocTier.ENTRY else hardware.tier,
        activeMode = effectiveMode,
        cpuCores = hardware.cpuCores,
        memoryClassMb = hardware.memoryClassMb,
        isLowRamDevice = hardware.isLowRam || liteModeOverride,
        preferRgb565 = true,
        imageMemoryCachePercent = if (ultraWeak) 0.06 else 0.10,
        imageCrossfadeMs = 0,
        enablePulseAnimations = false,
        enableShimmerEffects = false,
        videoNoteBitrateBps = if (ultraWeak) 450_000 else 720_000,
        videoNoteFrameRate = if (ultraWeak) 20 else 24,
        cryptoParallelism = if (ultraWeak && maxCores <= 4) 1 else 2.coerceAtMost(maxCores),
        searchChatLimit = if (ultraWeak) 8 else 16,
        firestoreCacheMb = if (ultraWeak) 16L else 40L,
        decryptedMessageCacheSize = if (ultraWeak) 140 else 260,
        maxAvatarDecodePx = if (ultraWeak) 96 else 128,
        wallpaperPatternDetailLevel = if (ultraWeak) 0 else 1,
        maxDiskMediaCacheMb = if (ultraWeak) 48L else 84L,
        maxChatSearchCacheRooms = if (ultraWeak) 4 else 8,
        maxGifDiskCacheMb = if (ultraWeak) 6L else 12L,
        gifPrewarmBatchSize = if (ultraWeak) 0 else 4,
        allowBackdropBlur = false,
        allowInfiniteUiAnimations = false,
        cardShadowElevationDp = 0,
        isUltraLowEnd = ultraWeak,
        prewarmOnBoot = !ultraWeak,
        maxAvatarCacheEntries = if (ultraWeak) 18 else 28,
        maxVisibleMessagesWindow = if (ultraWeak) 75 else 115,
      )
      SocTier.MID -> NovaPerfConfig(
        detectedChipLabel = hardware.chipLabel,
        detectedTier = hardware.tier,
        activeMode = mode,
        cpuCores = hardware.cpuCores,
        memoryClassMb = hardware.memoryClassMb,
        isLowRamDevice = hardware.isLowRam,
        preferRgb565 = hardware.memoryClassMb < 384,
        imageMemoryCachePercent = 0.15,
        imageCrossfadeMs = 90,
        enablePulseAnimations = true,
        enableShimmerEffects = false,
        videoNoteBitrateBps = 950_000,
        videoNoteFrameRate = 30,
        cryptoParallelism = 4.coerceAtMost(maxCores.coerceAtLeast(2)),
        searchChatLimit = 30,
        firestoreCacheMb = 64L,
        decryptedMessageCacheSize = 500,
        maxAvatarDecodePx = 224,
        wallpaperPatternDetailLevel = 2,
        maxDiskMediaCacheMb = 180L,
        maxChatSearchCacheRooms = 18,
        maxGifDiskCacheMb = 28L,
        gifPrewarmBatchSize = 12,
        allowBackdropBlur = true,
        allowInfiniteUiAnimations = true,
        cardShadowElevationDp = 1,
        isUltraLowEnd = false,
        prewarmOnBoot = true,
        maxAvatarCacheEntries = 44,
        maxVisibleMessagesWindow = 200,
      )
      SocTier.PERFORMANCE -> NovaPerfConfig(
        detectedChipLabel = hardware.chipLabel,
        detectedTier = hardware.tier,
        activeMode = mode,
        cpuCores = hardware.cpuCores,
        memoryClassMb = hardware.memoryClassMb,
        isLowRamDevice = hardware.isLowRam,
        preferRgb565 = false,
        imageMemoryCachePercent = 0.20,
        imageCrossfadeMs = 130,
        enablePulseAnimations = true,
        enableShimmerEffects = true,
        videoNoteBitrateBps = 1_350_000,
        videoNoteFrameRate = 30,
        cryptoParallelism = 6.coerceAtMost(maxCores.coerceAtLeast(2)),
        searchChatLimit = 50,
        firestoreCacheMb = 96L,
        decryptedMessageCacheSize = 800,
        maxAvatarDecodePx = 320,
        wallpaperPatternDetailLevel = 2,
        maxDiskMediaCacheMb = 360L,
        maxChatSearchCacheRooms = 32,
        maxGifDiskCacheMb = 56L,
        gifPrewarmBatchSize = 24,
        allowBackdropBlur = true,
        allowInfiniteUiAnimations = true,
        cardShadowElevationDp = 3,
        isUltraLowEnd = false,
        prewarmOnBoot = true,
        maxAvatarCacheEntries = 64,
        maxVisibleMessagesWindow = 320,
      )
    }
    applyDispatcherTuning(config, effectiveTier)
    NovaMediaThumbCache.configure(
      memoryClassMb = config.memoryClassMb,
      isLowRam = config.isLowRamDevice,
      preferRgb565 = config.preferRgb565,
      isUltraLowEnd = config.isUltraLowEnd,
    )
    NovaAvatarBitmapCache.configureMaxEntries(config.maxAvatarCacheEntries)
    NovaLocalChatHistoryCache.configureMemoryLimit(config.maxChatSearchCacheRooms)
    cachedConfig = config
    return config
  }

  fun isVeryWeakDevice(context: Context): Boolean = detectHardwareSnapshot(context).isVeryWeakDevice

  fun current(context: Context): NovaPerfConfig {
    return cachedConfig ?: resolveConfig(context, NovaPerfMode.AUTO)
  }

  fun runDeepOptimizationPass(
    context: Context,
    uid: String,
    staleMaxAgeMs: Long = 72L * 3600L * 1000L,
    nowMs: Long = System.currentTimeMillis(),
  ): NovaOptimizationReport {
    val startMs = System.currentTimeMillis()
    val appCtx = context.applicationContext
    val config = current(appCtx)

    val purgedExpired = if (uid.isNotBlank()) {
      NovaSecureWipeEngine.purgeAllExpiredSecretMessages(appCtx, uid, nowMs)
    } else {
      0
    }

    var freedBytes = 0L
    val cutoffMs = nowMs - staleMaxAgeMs.coerceAtLeast(0L)
    fun sweepStaleDir(dir: File?) {
      if (dir == null || !dir.exists()) return
      dir.listFiles()?.forEach { entry ->
        if (entry.isDirectory) {
          val lower = entry.name.lowercase()
          if (lower == "datastore" || lower == "chat_wallpapers" || lower == "wallpapers") {
            return@forEach
          }
          sweepStaleDir(entry)
          if (entry.listFiles()?.isEmpty() == true) {
            runCatching { entry.delete() }
          }
        } else if (entry.isFile) {
          if (entry.name.lowercase().startsWith("wallpaper_")) return@forEach
          if (entry.lastModified() in 1L..cutoffMs) {
            val size = entry.length().coerceAtLeast(0L)
            if (NovaSecureWipeEngine.secureWipeFile(entry)) {
              freedBytes += size
            }
          }
        }
      }
    }

    runCatching { sweepStaleDir(appCtx.cacheDir) }
    runCatching { sweepStaleDir(File(appCtx.filesDir, "nova_decrypted_media")) }

    val beforeRooms = NovaLocalChatHistoryCache.memoryRoomCount()
    val targetRooms = if (config.isUltraLowEnd) 2 else (config.maxChatSearchCacheRooms / 2).coerceAtLeast(2)
    NovaLocalChatHistoryCache.trimMemoryCache(targetRooms)
    val afterRooms = NovaLocalChatHistoryCache.memoryRoomCount()
    if (config.isUltraLowEnd) {
      NovaMediaThumbCache.clear()
      NovaAvatarBitmapCache.clear()
    } else {
      NovaMediaThumbCache.trimToHalf()
      NovaAvatarBitmapCache.trimToHalf()
    }
    freedBytes += NovaGifCatalog.enforceDiskCacheBudget(
      appCtx,
      config.maxGifDiskCacheMb.coerceAtLeast(4L) * 1024L * 1024L,
    )
    NovaGifCatalog.clearMemoryIndex()

    val rt = Runtime.getRuntime()
    val usedHeapMb = ((rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)).toInt().coerceAtLeast(1)
    val durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

    return NovaOptimizationReport(
      freedBytes = freedBytes,
      purgedExpiredMessages = purgedExpired,
      trimmedMemoryRooms = (beforeRooms - afterRooms).coerceAtLeast(0),
      usedHeapMb = usedHeapMb,
      durationMs = durationMs,
    )
  }

  @OptIn(ExperimentalCoroutinesApi::class)
  private fun applyDispatcherTuning(config: NovaPerfConfig, effectiveTier: SocTier) {
    val maxCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    val safeCrypto = config.cryptoParallelism.coerceIn(1, maxCores)
    val safeMedia = when (effectiveTier) {
      SocTier.ENTRY -> 1
      SocTier.MID -> 2
      SocTier.PERFORMANCE -> 3.coerceAtMost(maxCores)
    }
    cryptoDispatcher = Dispatchers.Default.limitedParallelism(safeCrypto)
    mediaDispatcher = Dispatchers.IO.limitedParallelism(safeMedia)
  }

  private data class HardwareSnapshot(
    val chipLabel: String,
    val tier: SocTier,
    val cpuCores: Int,
    val memoryClassMb: Int,
    val isLowRam: Boolean,
    val isVeryWeakDevice: Boolean,
  )

  private fun detectHardwareSnapshot(context: Context): HardwareSnapshot {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memClass = am?.memoryClass ?: 256
    val memInfo = ActivityManager.MemoryInfo()
    runCatching { am?.getMemoryInfo(memInfo) }
    val lowTotalRam = memInfo.totalMem in 1L..3_000_000_000L
    val veryLowTotalRam = memInfo.totalMem in 1L..2_300_000_000L
    val lowRam = (am?.isLowRamDevice ?: false) || lowTotalRam
    val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    val isVeryWeak = (am?.isLowRamDevice == true) || veryLowTotalRam || memClass <= 128 || (cores <= 4 && memClass <= 192)
    val pm = runCatching { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }.getOrNull()
    val isPowerSave = runCatching { pm?.isPowerSaveMode == true }.getOrDefault(false)

    val socRaw = buildString {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        append(Build.SOC_MODEL).append(' ')
        append(Build.SOC_MANUFACTURER).append(' ')
      }
      append(Build.HARDWARE).append(' ')
      append(Build.BOARD).append(' ')
      append(Build.SUPPORTED_ABIS.joinToString(" ")).append(' ')
      append(readCpuInfoHardwareHint())
    }.uppercase()

    val (chipLabel, socTier) = classifySoc(socRaw, cores, memClass, lowRam)
    var adjustedTier = if (lowRam && socTier != SocTier.ENTRY) SocTier.ENTRY else socTier
    if (isPowerSave) {
      adjustedTier = when (adjustedTier) {
        SocTier.PERFORMANCE -> SocTier.MID
        SocTier.MID -> SocTier.ENTRY
        SocTier.ENTRY -> SocTier.ENTRY
      }
    }
    return HardwareSnapshot(
      chipLabel = chipLabel,
      tier = adjustedTier,
      cpuCores = cores,
      memoryClassMb = memClass,
      isLowRam = lowRam,
      isVeryWeakDevice = isVeryWeak,
    )
  }

  internal fun classifySoc(
    socRawInput: String,
    cores: Int,
    memClassMb: Int,
    lowRam: Boolean,
  ): Pair<String, SocTier> {
    val socRaw = socRawInput.uppercase()
    return when {
      // Qualcomm Snapdragon (8/7 vs 6/4 series)
      socRaw.contains("SM8") || socRaw.contains("SM7") || socRaw.contains("SNAPDRAGON 8") ||
        socRaw.contains("SNAPDRAGON 7") || socRaw.contains("KONA") || socRaw.contains("LAHAINA") ||
        socRaw.contains("TARO") || socRaw.contains("KALAMA") || socRaw.contains("PINEAPPLE") ||
        socRaw.contains("SUN") ->
        "Qualcomm Snapdragon Flagship" to SocTier.PERFORMANCE

      socRaw.contains("SM6") || socRaw.contains("SM4") || socRaw.contains("SDM") ||
        socRaw.contains("QCOM") || socRaw.contains("QUALCOMM") || socRaw.contains("SNAPDRAGON") ->
        if (memClassMb >= 384 && cores >= 8) {
          "Qualcomm Snapdragon" to SocTier.MID
        } else {
          "Qualcomm Snapdragon Eco" to SocTier.ENTRY
        }

      // Google Tensor
      socRaw.contains("TENSOR") || socRaw.contains("GS101") || socRaw.contains("GS201") ||
        socRaw.contains("ZUMA") || socRaw.contains("LAGUNA") ->
        "Google Tensor" to SocTier.PERFORMANCE

      // MediaTek Dimensity & Helio
      socRaw.contains("MT69") || socRaw.contains("MT68") || socRaw.contains("DIMENSITY") ->
        "MediaTek Dimensity" to SocTier.PERFORMANCE

      socRaw.contains("G200") || socRaw.contains("G100") || socRaw.contains("G99") ||
        socRaw.contains("MT6789") || socRaw.contains("G96") || socRaw.contains("G95") ||
        socRaw.contains("MT6785") ->
        "MediaTek Helio G95–G200" to SocTier.PERFORMANCE

      socRaw.contains("G90") || socRaw.contains("G88") || socRaw.contains("G85") ||
        socRaw.contains("G80") || socRaw.contains("G70") || socRaw.contains("MT6769") ||
        socRaw.contains("MT6768") ->
        "MediaTek Helio G70–G90" to SocTier.MID

      socRaw.contains("G37") || socRaw.contains("G36") || socRaw.contains("G35") ||
        socRaw.contains("G25") || socRaw.contains("G15") || socRaw.contains("MT6765") ||
        socRaw.contains("MT6762") || socRaw.contains("HELIO") || socRaw.contains("MT6") ->
        "MediaTek Helio" to SocTier.ENTRY

      // Samsung Exynos
      socRaw.contains("EXYNOS") || socRaw.contains("S5E") ->
        if (memClassMb >= 384 && cores >= 8) {
          "Samsung Exynos" to SocTier.PERFORMANCE
        } else {
          "Samsung Exynos" to SocTier.MID
        }

      // Huawei HiSilicon Kirin
      socRaw.contains("KIRIN") || socRaw.contains("HI36") || socRaw.contains("HI62") ->
        if (memClassMb >= 384 && cores >= 8) "HiSilicon Kirin" to SocTier.PERFORMANCE
        else "HiSilicon Kirin" to SocTier.MID

      // Unisoc / Spreadtrum
      socRaw.contains("UNISOC") || socRaw.contains("UMS") || socRaw.contains("T606") ||
        socRaw.contains("T612") || socRaw.contains("T616") || socRaw.contains("SC98") ->
        "Unisoc (${cores}x CPU)" to if (cores >= 8 && !lowRam) SocTier.MID else SocTier.ENTRY

      // Generic fallback across ARM64, ARMv7, x86, x86_64
      lowRam || cores <= 4 || memClassMb <= 192 ->
        "Универсальный профиль Эко (${cores}x CPU)" to SocTier.ENTRY

      memClassMb >= 384 && cores >= 8 ->
        "Универсальный профиль Турбо (${cores}x CPU)" to SocTier.PERFORMANCE

      else ->
        "Универсальный профиль (${cores}x CPU)" to SocTier.MID
    }
  }

  private fun readCpuInfoHardwareHint(): String {
    return runCatching {
      val file = File("/proc/cpuinfo")
      if (!file.exists()) return ""
      file.bufferedReader().useLines { lines ->
        lines.filter {
          it.startsWith("Hardware", ignoreCase = true) ||
            it.startsWith("Processor", ignoreCase = true) ||
            it.startsWith("model name", ignoreCase = true)
        }.take(3).joinToString(" ")
      }
    }.getOrDefault("")
  }
}
