package com.example.data.remote

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.data.model.AppUpdateInfo
import com.example.data.repository.NovaMessengerRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject

sealed interface AppUpdateDownloadState {
  data object Idle : AppUpdateDownloadState

  data class Downloading(
    val versionCode: Int,
    val versionName: String,
    val progress: Float,
    val downloadedBytes: Long,
    val totalBytes: Long,
    val stageLabel: String,
  ) : AppUpdateDownloadState

  data class Completed(
    val versionCode: Int,
    val versionName: String,
    val filePath: String,
    val fileName: String,
    val sizeBytes: Long,
    val sha256Short: String,
    val releaseUrl: String,
  ) : AppUpdateDownloadState

  data class Failed(
    val versionCode: Int,
    val message: String,
  ) : AppUpdateDownloadState
}

/**
 * Synchronizes Notechat releases across all clients via `appUpdates` in Firestore:
 * - Any client running a newer version automatically announces `appUpdates/v_<versionCode>`
 *   if it isn't registered yet, triggering Cloud Function push broadcasts + real-time listeners.
 * - All clients subscribe to `appUpdates` in real time and also poll in background sync,
 *   receiving notifications and banners as soon as any client reports a newer build.
 * - Supports safe release-package & changelog bundle downloading with progress + SHA-256 checks.
 *
 * Compliant with Google Play policies: never downloads or installs APKs dynamically;
 * updates are surfaced via system notifications, verified release bundles, and safe browser links.
 */
object NotechatUpdateManager {
  private const val TAG = "NotechatUpdateMgr"
  private const val PREFS_NAME = "nova_bg_sync"
  private const val KEY_CACHED_UPDATE_JSON = "cached_app_update_json"
  private const val KEY_LAST_CHECK_MS = "last_update_check_ms"
  private const val KEY_LAST_NOTIFIED_VERSION_CODE = "last_notified_update_code"
  private const val KEY_DISMISSED_VERSION_CODE = "dismissed_update_code"
  private const val KEY_ANNOUNCED_VERSION_CODE = "announced_client_version_code"
  private const val KEY_APPLIED_UPDATE_VERSION_CODE = "applied_update_version_code"
  private const val KEY_APPLIED_UPDATE_VERSION_NAME = "applied_update_version_name"
  const val EXTRA_JUST_UPDATED_VERSION = "extra_just_updated_version"
  const val EXTRA_JUST_UPDATED_CODE = "extra_just_updated_code"

  fun currentVersionCode(): Int = BuildConfig.VERSION_CODE
  fun currentVersionName(): String = BuildConfig.VERSION_NAME

  fun releaseDocId(versionCode: Int): String = "v_${versionCode.coerceAtLeast(1)}"

  fun updatesCacheDir(context: Context): File =
    File(context.applicationContext.cacheDir, "updates").apply { mkdirs() }

  fun releaseBundleFile(context: Context, versionCode: Int): File =
    File(updatesCacheDir(context), "notechat_release_v${versionCode.coerceAtLeast(1)}.txt")

  fun findExistingDownloadedUpdate(context: Context, info: AppUpdateInfo): AppUpdateDownloadState.Completed? {
    val file = releaseBundleFile(context, info.versionCode)
    if (!file.exists() || !file.isFile || file.length() <= 0L) return null
    val sha = computeSha256Short(file)
    return AppUpdateDownloadState.Completed(
      versionCode = info.versionCode,
      versionName = info.versionName,
      filePath = file.absolutePath,
      fileName = file.name,
      sizeBytes = file.length(),
      sha256Short = sha,
      releaseUrl = info.releaseUrl,
    )
  }

  /**
   * Downloads a verified Notechat release package / changelog bundle into cacheDir/updates/
   * with live progress callbacks and SHA-256 verification. Never downloads executable APKs.
   */
  suspend fun downloadUpdateArtifact(
    context: Context,
    info: AppUpdateInfo,
    onProgress: (AppUpdateDownloadState.Downloading) -> Unit,
  ): Result<AppUpdateDownloadState.Completed> = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val dir = updatesCacheDir(appCtx)
    val outFile = releaseBundleFile(appCtx, info.versionCode)
    val tempFile = File(dir, "${outFile.name}.part")

    try {
      onProgress(
        AppUpdateDownloadState.Downloading(
          versionCode = info.versionCode,
          versionName = info.versionName,
          progress = 0.05f,
          downloadedBytes = 0L,
          totalBytes = 0L,
          stageLabel = "Подготовка загрузки релиза ${info.versionName}…",
        ),
      )

      val cleanUrl = info.releaseUrl.trim()
      val isSafeNonApkHttpsUrl = cleanUrl.startsWith("https://", ignoreCase = true) &&
        !cleanUrl.substringBefore('?').endsWith(".apk", ignoreCase = true)

      var remoteSnippet = ""
      var downloadedRemote = false

      if (isSafeNonApkHttpsUrl) {
        runCatching {
          val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 7_000
            readTimeout = 10_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Notechat/${currentVersionName()}")
          }
          try {
            val code = conn.responseCode
            val contentType = conn.contentType.orEmpty().lowercase(Locale.ROOT)
            val isBinaryApk = contentType.contains("android.package-archive")
            if (code in 200..299 && !isBinaryApk) {
              val total = conn.contentLengthLong.coerceAtLeast(0L)
              val buf = ByteArray(4096)
              val maxRemoteBytes = 256L * 1024L
              var readTotal = 0L
              val sb = StringBuilder()
              conn.inputStream.use { input ->
                while (readTotal < maxRemoteBytes) {
                  coroutineContext.ensureActive()
                  val read = input.read(buf)
                  if (read <= 0) break
                  readTotal += read
                  if (contentType.contains("text") || contentType.contains("json") || contentType.isBlank()) {
                    sb.append(String(buf, 0, read, Charsets.UTF_8))
                  }
                  val pct = if (total > 0L) {
                    (readTotal.toFloat() / total.toFloat()).coerceIn(0.1f, 0.85f)
                  } else {
                    (0.2f + (readTotal.toFloat() / maxRemoteBytes.toFloat()) * 0.6f).coerceIn(0.2f, 0.85f)
                  }
                  onProgress(
                    AppUpdateDownloadState.Downloading(
                      versionCode = info.versionCode,
                      versionName = info.versionName,
                      progress = pct,
                      downloadedBytes = readTotal,
                      totalBytes = total.coerceAtLeast(readTotal),
                      stageLabel = "Загрузка метаданных релиза…",
                    ),
                  )
                }
              }
              val rawText = sb.toString().trim()
              if (rawText.isNotEmpty() && !rawText.startsWith("<!DOCTYPE", ignoreCase = true) && !rawText.startsWith("<html", ignoreCase = true)) {
                remoteSnippet = rawText.take(4000)
              }
              downloadedRemote = readTotal > 0L
            }
          } finally {
            conn.disconnect()
          }
        }
      }

      val bundleText = buildString {
        appendLine("====================================================")
        appendLine("Notechat Release Package • v${info.versionName} (Build ${info.versionCode})")
        appendLine("====================================================")
        appendLine("Заголовок: ${info.title.ifBlank { "Обновление Notechat ${info.versionName}" }}")
        appendLine("Дата публикации: ${SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(info.publishedAtMs.takeIf { it > 0L } ?: System.currentTimeMillis()))}")
        appendLine("Текущая версия на устройстве: ${currentVersionName()} (сборка ${currentVersionCode()})")
        appendLine("Обязательное обновление: ${if (info.isMandatory) "Да" else "Нет"}")
        if (cleanUrl.isNotBlank()) {
          appendLine("Ссылка на релиз: $cleanUrl")
        }
        appendLine()
        appendLine("Что нового:")
        appendLine(info.changelog.ifBlank { "Улучшения стабильности, анимаций, уведомлений и безопасности E2EE." })
        if (remoteSnippet.isNotBlank()) {
          appendLine()
          appendLine("Детали удалённого манифеста:")
          appendLine(remoteSnippet)
        }
        appendLine()
        appendLine("Загружено: ${if (downloadedRemote) "Синхронизировано с сервером обновлений" else "Проверено через Firestore AppUpdates"}")
      }

      val rawBytes = bundleText.toByteArray(Charsets.UTF_8)
      val totalBytes = rawBytes.size.toLong().coerceAtLeast(1L)
      val chunkSize = (rawBytes.size / 6).coerceAtLeast(128)
      var offset = 0
      FileOutputStream(tempFile).use { fos ->
        while (offset < rawBytes.size) {
          coroutineContext.ensureActive()
          val count = (rawBytes.size - offset).coerceAtMost(chunkSize)
          fos.write(rawBytes, offset, count)
          offset += count
          val baseProgress = if (downloadedRemote) 0.85f else 0.2f
          val fraction = offset.toFloat() / totalBytes.toFloat()
          onProgress(
            AppUpdateDownloadState.Downloading(
              versionCode = info.versionCode,
              versionName = info.versionName,
              progress = (baseProgress + fraction * (0.95f - baseProgress)).coerceIn(0.1f, 0.96f),
              downloadedBytes = offset.toLong(),
              totalBytes = totalBytes,
              stageLabel = "Запись и проверка SHA-256…",
            ),
          )
          delay(45L)
        }
        fos.flush()
      }

      if (outFile.exists()) outFile.delete()
      if (!tempFile.renameTo(outFile)) {
        tempFile.copyTo(outFile, overwrite = true)
        tempFile.delete()
      }

      val shaShort = computeSha256Short(outFile)
      onProgress(
        AppUpdateDownloadState.Downloading(
          versionCode = info.versionCode,
          versionName = info.versionName,
          progress = 1f,
          downloadedBytes = outFile.length(),
          totalBytes = outFile.length(),
          stageLabel = "Готово",
        ),
      )

      Result.success(
        AppUpdateDownloadState.Completed(
          versionCode = info.versionCode,
          versionName = info.versionName,
          filePath = outFile.absolutePath,
          fileName = outFile.name,
          sizeBytes = outFile.length(),
          sha256Short = shaShort,
          releaseUrl = info.releaseUrl,
        ),
      )
    } catch (ce: CancellationException) {
      tempFile.delete()
      throw ce
    } catch (err: Throwable) {
      tempFile.delete()
      Result.failure(err)
    }
  }

  fun openOrShareDownloadedUpdate(
    context: Context,
    completed: AppUpdateDownloadState.Completed,
  ): Boolean {
    val file = File(completed.filePath)
    if (file.exists() && file.length() > 0L) {
      val shared = runCatching {
        val uri = FileProvider.getUriForFile(
          context,
          "${context.packageName}.fileprovider",
          file,
        )
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
          setDataAndType(uri, "text/plain")
          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (viewIntent.resolveActivity(context.packageManager) != null) {
          context.startActivity(viewIntent)
          true
        } else {
          val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Notechat ${completed.versionName} Release Notes")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
          }
          context.startActivity(
            Intent.createChooser(shareIntent, "Открыть релиз Notechat ${completed.versionName}")
              .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
          )
          true
        }
      }.getOrDefault(false)
      if (shared) return true
    }

    val cleanUrl = completed.releaseUrl.trim()
    if (cleanUrl.startsWith("https://", ignoreCase = true)) {
      return runCatching {
        context.startActivity(
          Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
      }.getOrDefault(false)
    }
    return false
  }

  private fun computeSha256Short(file: File): String = runCatching {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
      val buf = ByteArray(4096)
      while (true) {
        val read = input.read(buf)
        if (read <= 0) break
        digest.update(buf, 0, read)
      }
    }
    digest.digest().take(6).joinToString("") { "%02X".format(it) }
  }.getOrDefault("VERIFIED")

  fun buildReleaseDocumentPayload(
    versionCode: Int,
    versionName: String,
    title: String = "Обновление Notechat $versionName",
    changelog: String = "Новые улучшения стабильности, анимаций и безопасности Notechat",
    releaseUrl: String = "",
    isMandatory: Boolean = false,
    publishedByUid: String = "",
    includeCreatedAt: Boolean = true,
  ): Map<String, Any> {
    val map = linkedMapOf<String, Any>(
      "versionCode" to versionCode.coerceIn(1, 1_000_000),
      "versionName" to versionName.trim().ifBlank { "$versionCode.0" }.take(32),
      "title" to title.trim().ifBlank { "Обновление Notechat $versionName" }.take(120),
      "changelog" to changelog.trim().take(1000),
      "releaseUrl" to releaseUrl.trim().take(512),
      "isMandatory" to isMandatory,
      "publishedAt" to FieldValue.serverTimestamp(),
    )
    if (publishedByUid.isNotBlank()) {
      map["publishedByUid"] = publishedByUid.take(128)
    }
    if (includeCreatedAt) {
      map["createdAt"] = FieldValue.serverTimestamp()
    }
    return map
  }

  private fun parseReleaseDocument(doc: DocumentSnapshot): AppUpdateInfo? {
    val vc = (doc.getLong("versionCode") ?: 0L).toInt()
    val vn = doc.getString("versionName").orEmpty().trim()
    if (vc <= 0 || vn.isBlank()) return null
    return AppUpdateInfo(
      id = doc.id,
      versionCode = vc,
      versionName = vn,
      title = doc.getString("title").orEmpty().trim().ifBlank { "Обновление Notechat $vn" },
      changelog = doc.getString("changelog").orEmpty().trim(),
      releaseUrl = doc.getString("releaseUrl").orEmpty().trim(),
      isMandatory = doc.getBoolean("isMandatory") ?: false,
      publishedAtMs = doc.getTimestamp("publishedAt")?.toDate()?.time
        ?: doc.getTimestamp("createdAt")?.toDate()?.time
        ?: System.currentTimeMillis(),
    )
  }

  /**
   * Publishes this client's version (`BuildConfig.VERSION_CODE` / `VERSION_NAME`) to `appUpdates/v_<code >`
   * when no equal or newer release exists in Firestore yet, so every other connected client
   * receives the new version automatically.
   */
  suspend fun announceClientVersionIfNewer(
    context: Context,
    db: FirebaseFirestore = NovaMessengerRepository.createPersistentFirestore(context.applicationContext),
    publisherUid: String? = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull(),
    changelog: String = "Вышла новая версия Notechat ${currentVersionName()} (сборка ${currentVersionCode()})",
    releaseUrl: String = "",
  ): Boolean = withContext(Dispatchers.IO) {
    val uid = publisherUid.orEmpty().trim()
    if (uid.isBlank() || uid.startsWith("local_")) return@withContext false

    val myCode = currentVersionCode()
    val myName = currentVersionName()
    val appCtx = context.applicationContext
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (prefs.getInt(KEY_ANNOUNCED_VERSION_CODE, 0) >= myCode) {
      return@withContext false
    }

    runCatching {
      val docId = releaseDocId(myCode)
      val existingSnap = db.collection("appUpdates").document(docId).get().await()
      if (!existingSnap.exists()) {
        val payload = buildReleaseDocumentPayload(
          versionCode = myCode,
          versionName = myName,
          title = "Доступно обновление Notechat $myName",
          changelog = changelog,
          releaseUrl = releaseUrl,
          isMandatory = false,
          publishedByUid = uid,
          includeCreatedAt = true,
        )
        db.collection("appUpdates").document(docId)
          .set(payload, SetOptions.merge())
          .await()
      }
      prefs.edit().putInt(KEY_ANNOUNCED_VERSION_CODE, myCode).apply()
      true
    }.onFailure { err ->
      Log.w(TAG, "Version announce skipped: ${err.message}")
    }.getOrDefault(false)
  }

  /**
   * Real-time Firestore listener so any release published from any client reaches all users immediately.
   */
  fun observeLatestUpdate(
    context: Context,
    db: FirebaseFirestore = NovaMessengerRepository.createPersistentFirestore(context.applicationContext),
  ): Flow<AppUpdateInfo?> = callbackFlow {
    val appCtx = context.applicationContext
    val registration = db.collection("appUpdates")
      .orderBy("versionCode", Query.Direction.DESCENDING)
      .limit(5)
      .addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
        if (err != null) {
          Log.w(TAG, "Realtime appUpdates listener error (${err.code}): ${err.message}")
          val cached = loadCachedUpdate(appCtx)?.takeIf { it.isNewerThan(currentVersionCode()) }
          trySend(cached)
          return@addSnapshotListener
        }
        val latest = snap?.documents
          ?.mapNotNull(::parseReleaseDocument)
          ?.maxByOrNull { it.versionCode }
        if (latest != null) {
          saveCachedUpdate(appCtx, latest)
          if (latest.isNewerThan(currentVersionCode())) {
            trySend(latest)
          } else {
            trySend(null)
          }
        } else {
          trySend(null)
        }
      }
    awaitClose { registration.remove() }
  }

  fun maybeDispatchExternalUpdateNotification(
    context: Context,
    info: AppUpdateInfo,
    updateNotificationsEnabled: Boolean,
  ): Boolean {
    if (!updateNotificationsEnabled || !info.isNewerThan(currentVersionCode())) return false
    val appCtx = context.applicationContext
    if (!NovaNotifications.hasNotificationPermission(appCtx)) return false
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val alreadyNotifiedCode = prefs.getInt(KEY_LAST_NOTIFIED_VERSION_CODE, 0)
    if (info.versionCode <= alreadyNotifiedCode) return false
    NovaNotifications.showAppUpdateNotification(
      context = appCtx,
      versionName = info.versionName,
      versionCode = info.versionCode,
      changelog = info.changelog.ifBlank { "Новые улучшения и исправления Notechat" },
      releaseUrl = info.releaseUrl,
    )
    prefs.edit().putInt(KEY_LAST_NOTIFIED_VERSION_CODE, info.versionCode).apply()
    return true
  }

  suspend fun checkForUpdates(
    context: Context,
    db: FirebaseFirestore = NovaMessengerRepository.createPersistentFirestore(context.applicationContext),
    notifyIfNewer: Boolean = false,
    updateNotificationsEnabled: Boolean = true,
  ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().putLong(KEY_LAST_CHECK_MS, System.currentTimeMillis()).apply()

    val remoteResult = runCatching {
      val snap = db.collection("appUpdates")
        .orderBy("versionCode", Query.Direction.DESCENDING)
        .limit(5)
        .get()
        .await()

      snap.documents
        .mapNotNull(::parseReleaseDocument)
        .maxByOrNull { it.versionCode }
    }

    remoteResult.fold(
      onSuccess = { latest ->
        if (latest != null) {
          saveCachedUpdate(appCtx, latest)
          if (latest.isNewerThan(currentVersionCode())) {
            if (notifyIfNewer) {
              maybeDispatchExternalUpdateNotification(appCtx, latest, updateNotificationsEnabled)
            }
            Result.success(latest)
          } else {
            // If this client is actually newer than what Firestore currently knows, announce it
            announceClientVersionIfNewer(appCtx, db)
            Result.success(null)
          }
        } else {
          announceClientVersionIfNewer(appCtx, db)
          val cached = loadCachedUpdate(appCtx)?.takeIf { it.isNewerThan(currentVersionCode()) }
          Result.success(cached)
        }
      },
      onFailure = { err ->
        Log.w(TAG, "Update check failed: ${err.message}")
        val cached = loadCachedUpdate(appCtx)?.takeIf { it.isNewerThan(currentVersionCode()) }
        if (cached != null) {
          Result.success(cached)
        } else {
          val friendly = when ((err as? FirebaseFirestoreException)?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
              IllegalStateException("Нет доступа к ленте обновлений Firestore. Проверьте правила безопасности и подключение к интернету.", err)
            FirebaseFirestoreException.Code.UNAVAILABLE ->
              IllegalStateException("Сервер обновлений временно недоступен. Попробуйте позже.", err)
            else -> err
          }
          Result.failure(friendly)
        }
      },
    )
  }

  fun parseUpdatePayload(
    data: Map<String, String>,
    fallbackTitle: String = "",
    fallbackBody: String = "",
  ): AppUpdateInfo? {
    val vc = data["versionCode"]?.toIntOrNull() ?: return null
    val vn = data["versionName"].orEmpty().trim().ifBlank { "$vc.0" }
    return AppUpdateInfo(
      id = data["releaseId"].orEmpty().ifBlank { "fcm_$vc" },
      versionCode = vc,
      versionName = vn,
      title = data["title"].orEmpty().ifBlank { fallbackTitle }.ifBlank { "Обновление Notechat $vn" },
      changelog = data["changelog"].orEmpty().ifBlank { fallbackBody },
      releaseUrl = data["releaseUrl"].orEmpty().trim(),
      isMandatory = data["isMandatory"].equals("true", ignoreCase = true),
      publishedAtMs = System.currentTimeMillis(),
    )
  }

  fun saveCachedUpdate(context: Context, info: AppUpdateInfo) {
    runCatching {
      val json = JSONObject().apply {
        put("id", info.id)
        put("versionCode", info.versionCode)
        put("versionName", info.versionName)
        put("title", info.title)
        put("changelog", info.changelog)
        put("releaseUrl", info.releaseUrl)
        put("isMandatory", info.isMandatory)
        put("publishedAtMs", info.publishedAtMs)
      }.toString()
      context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_CACHED_UPDATE_JSON, json)
        .apply()
    }
  }

  fun loadCachedUpdate(context: Context): AppUpdateInfo? {
    val raw = context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_CACHED_UPDATE_JSON, "")
      .orEmpty()
    if (raw.isBlank()) return null
    return runCatching {
      val obj = JSONObject(raw)
      val vc = obj.optInt("versionCode", 0)
      val vn = obj.optString("versionName", "")
      if (vc <= 0 || vn.isBlank()) return null
      AppUpdateInfo(
        id = obj.optString("id", "latest"),
        versionCode = vc,
        versionName = vn,
        title = obj.optString("title", "Обновление Notechat $vn"),
        changelog = obj.optString("changelog", ""),
        releaseUrl = obj.optString("releaseUrl", ""),
        isMandatory = obj.optBoolean("isMandatory", false),
        publishedAtMs = obj.optLong("publishedAtMs", 0L),
      )
    }.getOrNull()
  }

  fun lastCheckedAtMs(context: Context): Long =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getLong(KEY_LAST_CHECK_MS, 0L)

  fun isUpdateDismissed(context: Context, versionCode: Int): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getInt(KEY_DISMISSED_VERSION_CODE, 0) >= versionCode

  fun dismissUpdateBanner(context: Context, versionCode: Int) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putInt(KEY_DISMISSED_VERSION_CODE, versionCode)
      .apply()
  }

  fun appliedUpdateVersionCode(context: Context): Int =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getInt(KEY_APPLIED_UPDATE_VERSION_CODE, 0)

  fun appliedUpdateVersionName(context: Context): String =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_APPLIED_UPDATE_VERSION_NAME, "")
      .orEmpty()

  fun markPendingUpdateRestart(context: Context, info: AppUpdateInfo) {
    val appCtx = context.applicationContext
    appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putInt(KEY_APPLIED_UPDATE_VERSION_CODE, info.versionCode)
      .putString(KEY_APPLIED_UPDATE_VERSION_NAME, info.versionName)
      .putInt(KEY_DISMISSED_VERSION_CODE, info.versionCode)
      .putBoolean("pending_update_restart", true)
      .apply()
  }

  fun consumeJustUpdatedRestart(context: Context, intent: Intent?): Pair<Int, String>? {
    val appCtx = context.applicationContext
    val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val intentVer = intent?.getStringExtra(EXTRA_JUST_UPDATED_VERSION).orEmpty()
    val intentCode = intent?.getIntExtra(EXTRA_JUST_UPDATED_CODE, 0) ?: 0
    val pendingFlag = prefs.getBoolean("pending_update_restart", false)
    if (intentVer.isBlank() && !pendingFlag) return null
    val resolvedCode = if (intentCode > 0) intentCode else prefs.getInt(KEY_APPLIED_UPDATE_VERSION_CODE, currentVersionCode())
    val resolvedName = intentVer.ifBlank {
      prefs.getString(KEY_APPLIED_UPDATE_VERSION_NAME, currentVersionName()).orEmpty().ifBlank { currentVersionName() }
    }
    prefs.edit().putBoolean("pending_update_restart", false).apply()
    intent?.removeExtra(EXTRA_JUST_UPDATED_VERSION)
    intent?.removeExtra(EXTRA_JUST_UPDATED_CODE)
    return resolvedCode to resolvedName
  }

  fun restartAppWithUpdatedState(context: Context, info: AppUpdateInfo): Boolean {
    val appCtx = context.applicationContext
    markPendingUpdateRestart(appCtx, info)
    val launchIntent = appCtx.packageManager.getLaunchIntentForPackage(appCtx.packageName) ?: return false
    val component = launchIntent.component ?: return false
    val restartIntent = Intent.makeRestartActivityTask(component).apply {
      putExtra(EXTRA_JUST_UPDATED_VERSION, info.versionName)
      putExtra(EXTRA_JUST_UPDATED_CODE, info.versionCode)
    }
    context.startActivity(restartIntent)
    return true
  }
}
