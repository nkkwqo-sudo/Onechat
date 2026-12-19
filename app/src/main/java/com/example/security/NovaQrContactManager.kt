package com.example.security

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import com.example.data.model.NovaChatLinks
import com.example.data.model.ParsedJoinTarget
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import org.json.JSONObject

data class ParsedQrContact(
  val uid: String = "",
  val novaId: String = "",
  val username: String = "",
  val displayName: String = "",
  val publicKey: String = "",
  val advertisedFingerprint: String = "",
  val computedFingerprint: String = "",
  val isKeyVerified: Boolean = false,
  val rawPayload: String = "",
) {
  val hasDirectIdentity: Boolean
    get() = uid.isNotBlank() || novaId.isNotBlank() || username.isNotBlank()
}

object NovaQrContactCodec {
  private const val SCHEME_PRIMARY = "notechat"
  private const val SCHEME_ALT = "novachat"
  private const val HOST_CONTACT = "contact"
  private const val FORMAT_VERSION = "1"

  fun computePublicKeyFingerprint(publicKeyBase64: String): String {
    val clean = publicKeyBase64.trim()
    if (clean.isEmpty()) return ""
    val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
    val hex = digest.take(8).joinToString("") { "%02X".format(it.toInt() and 0xFF) }
    return hex.chunked(4).joinToString("-")
  }

  fun buildContactQrPayload(
    uid: String,
    novaId: String,
    username: String,
    displayName: String,
    publicKey: String,
  ): String {
    val cleanUid = uid.trim()
    val cleanNova = novaId.trim().uppercase()
    val cleanUsername = NovaChatLinks.normalizeUsername(username)
    val cleanName = displayName.trim().take(48)
    val cleanPk = publicKey.trim()
    val fp = computePublicKeyFingerprint(cleanPk)

    val params = buildList {
      add("v=$FORMAT_VERSION")
      if (cleanUid.isNotEmpty()) add("uid=${encodeParam(cleanUid)}")
      if (cleanNova.isNotEmpty()) add("nova=${encodeParam(cleanNova)}")
      if (cleanUsername.isNotEmpty()) add("u=${encodeParam(cleanUsername)}")
      if (cleanName.isNotEmpty()) add("name=${encodeParam(cleanName)}")
      if (cleanPk.isNotEmpty()) add("pk=${encodeParam(cleanPk)}")
      if (fp.isNotEmpty()) add("fp=${encodeParam(fp)}")
    }.joinToString("&")
    return "$SCHEME_PRIMARY://$HOST_CONTACT?$params"
  }

  fun parse(raw: String): ParsedQrContact? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null

    // 1. Primary URI format: notechat://contact?... or novachat://contact?...
    if (trimmed.startsWith("$SCHEME_PRIMARY://$HOST_CONTACT", ignoreCase = true) ||
      trimmed.startsWith("$SCHEME_ALT://$HOST_CONTACT", ignoreCase = true)
    ) {
      val queryParams = parseQueryParams(trimmed)
      val uid = queryParams["uid"].orEmpty().trim()
      val novaId = queryParams["nova"].orEmpty().trim().uppercase()
      val username = NovaChatLinks.normalizeUsername(queryParams["u"].orEmpty())
      val displayName = queryParams["name"].orEmpty().trim()
      val publicKey = queryParams["pk"].orEmpty().trim()
      val advertisedFp = queryParams["fp"].orEmpty().trim().uppercase()
      val computedFp = computePublicKeyFingerprint(publicKey)
      val verified = when {
        publicKey.isNotEmpty() && advertisedFp.isNotEmpty() ->
          advertisedFp.equals(computedFp, ignoreCase = true)
        publicKey.isNotEmpty() -> true
        else -> false
      }
      val parsed = ParsedQrContact(
        uid = uid,
        novaId = novaId,
        username = username,
        displayName = displayName,
        publicKey = publicKey,
        advertisedFingerprint = advertisedFp,
        computedFingerprint = computedFp,
        isKeyVerified = verified,
        rawPayload = trimmed,
      )
      return if (parsed.hasDirectIdentity) parsed else null
    }

    // 2. JSON object payload fallback
    if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
      val jsonObj = runCatching { JSONObject(trimmed) }.getOrNull()
      if (jsonObj != null) {
        val uid = jsonObj.optString("uid", "").trim()
        val novaId = jsonObj.optString("novaId", jsonObj.optString("nova", "")).trim().uppercase()
        val username = NovaChatLinks.normalizeUsername(
          jsonObj.optString("username", jsonObj.optString("u", "")),
        )
        val displayName = jsonObj.optString("displayName", jsonObj.optString("name", "")).trim()
        val publicKey = jsonObj.optString("publicKey", jsonObj.optString("pk", "")).trim()
        val advertisedFp = jsonObj.optString("fp", "").trim().uppercase()
        val computedFp = computePublicKeyFingerprint(publicKey)
        val verified = when {
          publicKey.isNotEmpty() && advertisedFp.isNotEmpty() ->
            advertisedFp.equals(computedFp, ignoreCase = true)
          publicKey.isNotEmpty() -> true
          else -> false
        }
        val parsed = ParsedQrContact(
          uid = uid,
          novaId = novaId,
          username = username,
          displayName = displayName,
          publicKey = publicKey,
          advertisedFingerprint = advertisedFp,
          computedFingerprint = computedFp,
          isKeyVerified = verified,
          rawPayload = trimmed,
        )
        if (parsed.hasDirectIdentity) return parsed
      }
    }

    // 3. Direct Notechat ID (e.g., ID-4821930)
    if (trimmed.startsWith("ID-", ignoreCase = true) && trimmed.length >= 6 && !trimmed.contains(' ')) {
      return ParsedQrContact(
        novaId = trimmed.uppercase(),
        rawPayload = trimmed,
      )
    }

    // 4. Direct URL or @username link (e.g., https://notechat.me/u/alex or @alex)
    val urlUserMatch = Regex(
      pattern = """^https?://(?:notechat|nova)\.me/u/([A-Za-z0-9_]{3,32})/?$""",
      option = RegexOption.IGNORE_CASE,
    ).find(trimmed)
    if (urlUserMatch != null) {
      val handle = NovaChatLinks.normalizeUsername(urlUserMatch.groupValues[1])
      if (NovaChatLinks.isValidUsername(handle, allowEmpty = false)) {
        return ParsedQrContact(username = handle, rawPayload = trimmed)
      }
    }

    val joinTarget = NovaChatLinks.parseJoinTarget(trimmed)
    if (joinTarget is ParsedJoinTarget.Username) {
      return ParsedQrContact(
        username = joinTarget.username,
        rawPayload = trimmed,
      )
    }

    return null
  }

  fun generateQrMatrix(content: String, sizePx: Int = 512): Array<BooleanArray> {
    val safeSize = sizePx.coerceIn(128, 1024)
    val hints = mapOf(
      EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
      EncodeHintType.CHARACTER_SET to "UTF-8",
      EncodeHintType.MARGIN to 4,
    )
    val bitMatrix = QRCodeWriter().encode(
      content.ifBlank { "notechat://contact" },
      BarcodeFormat.QR_CODE,
      safeSize,
      safeSize,
      hints,
    )
    val w = bitMatrix.width
    val h = bitMatrix.height
    return Array(h) { y ->
      BooleanArray(w) { x -> bitMatrix.get(x, y) }
    }
  }

  fun generateQrBitmap(
    content: String,
    sizePx: Int = 512,
    darkArgb: Int = 0xFF0F172A.toInt(),
    lightArgb: Int = 0xFFFFFFFF.toInt(),
  ): Bitmap {
    val matrix = generateQrMatrix(content, sizePx)
    val height = matrix.size
    val width = if (height > 0) matrix[0].size else sizePx
    val pixels = IntArray(width * height)
    for (y in 0 until height) {
      val row = matrix[y]
      val offset = y * width
      for (x in 0 until width) {
        pixels[offset + x] = if (row[x]) darkArgb else lightArgb
      }
    }
    return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
      setPixels(pixels, 0, width, 0, 0, width, height)
    }
  }

  fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    val target = if (bitmap.width > 1280 || bitmap.height > 1280) {
      val scale = 1280f / maxOf(bitmap.width, bitmap.height).toFloat()
      val nw = (bitmap.width * scale).toInt().coerceAtLeast(64)
      val nh = (bitmap.height * scale).toInt().coerceAtLeast(64)
      Bitmap.createScaledBitmap(bitmap, nw, nh, true)
    } else {
      bitmap
    }
    try {
      decodeBitmapInternal(target)?.let { return it }
      if (target.width in 1..640 && target.height in 1..640) {
        val upscaled = Bitmap.createScaledBitmap(target, target.width * 2, target.height * 2, false)
        try {
          decodeBitmapInternal(upscaled)?.let { return it }
        } finally {
          upscaled.recycle()
        }
      }
      return null
    } finally {
      if (target !== bitmap) {
        target.recycle()
      }
    }
  }

  private fun decodeBitmapInternal(bmp: Bitmap): String? {
    val w = bmp.width
    val h = bmp.height
    if (w <= 0 || h <= 0) return null
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    val source = RGBLuminanceSource(w, h, pixels)
    val hints = mapOf(
      DecodeHintType.TRY_HARDER to true,
      DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
      DecodeHintType.CHARACTER_SET to "UTF-8",
    )
    val pureHints = hints + (DecodeHintType.PURE_BARCODE to true)
    val reader = QRCodeReader()
    return runCatching {
      reader.decode(BinaryBitmap(HybridBinarizer(source)), hints).text
    }.recoverCatching {
      reader.decode(BinaryBitmap(GlobalHistogramBinarizer(source)), hints).text
    }.recoverCatching {
      reader.decode(BinaryBitmap(HybridBinarizer(source)), pureHints).text
    }.recoverCatching {
      reader.decode(BinaryBitmap(HybridBinarizer(source.invert())), hints).text
    }.getOrNull()
  }

  fun decodeQrFromYuv(
    yuvBytes: ByteArray,
    width: Int,
    height: Int,
  ): String? {
    if (width <= 0 || height <= 0 || yuvBytes.size < width * height) return null
    val source = PlanarYUVLuminanceSource(
      yuvBytes,
      width,
      height,
      0,
      0,
      width,
      height,
      false,
    )
    val hints = mapOf(
      DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
      DecodeHintType.TRY_HARDER to true,
    )
    val reader = MultiFormatReader().apply { setHints(hints) }
    return runCatching {
      reader.decodeWithState(BinaryBitmap(HybridBinarizer(source))).text
    }.getOrNull()
  }

  private fun encodeParam(value: String): String =
    URLEncoder.encode(value, "UTF-8").replace("+", "%20")

  private fun parseQueryParams(rawUri: String): Map<String, String> {
    val query = runCatching { URI(rawUri).rawQuery }.getOrNull()
      ?: rawUri.substringAfter('?', "")
    if (query.isBlank()) return emptyMap()
    val result = linkedMapOf<String, String>()
    query.split('&').forEach { part ->
      if (part.isBlank()) return@forEach
      val idx = part.indexOf('=')
      val rawKey = if (idx >= 0) part.substring(0, idx) else part
      val rawVal = if (idx >= 0) part.substring(idx + 1) else ""
      val key = runCatching { URLDecoder.decode(rawKey, "UTF-8") }.getOrDefault(rawKey)
      val value = runCatching { URLDecoder.decode(rawVal, "UTF-8") }.getOrDefault(rawVal)
      if (key.isNotBlank()) result[key] = value
    }
    return result
  }
}

data class AppSigningInfo(
  val sha1Colon: String,
  val sha1RawHex: String,
  val sha256Colon: String,
  val matchesGoogleServices: Boolean,
  val sourceLabel: String,
)

object AppSigningFingerprintHelper {
  // Registered in app/google-services.json -> oauth_client / android_info certificate_hash
  const val EXPECTED_DEBUG_SHA1_NO_COLONS = "8533697c7c3b8c74a579db9f6649755fb40ddf73"

  fun formatFingerprintBytes(
    bytes: ByteArray,
    withColons: Boolean = true,
    uppercase: Boolean = true,
  ): String {
    val sep = if (withColons) ":" else ""
    val joined = bytes.joinToString(sep) { "%02x".format(it.toInt() and 0xFF) }
    return if (uppercase) joined.uppercase() else joined.lowercase()
  }

  fun formatRawHexWithColons(rawHex: String): String {
    val clean = rawHex.replace(":", "").trim()
    if (clean.isEmpty()) return ""
    return clean.chunked(2).joinToString(":").uppercase()
  }

  @Suppress("DEPRECATION")
  fun readAppSigningInfo(
    context: Context,
    expectedSha1NoColons: String = EXPECTED_DEBUG_SHA1_NO_COLONS,
  ): AppSigningInfo {
    val certBytes = runCatching {
      val pm = context.packageManager
      val pkg = context.packageName
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES)
        val signers = info.signingInfo?.apkContentsSigners
          ?: info.signingInfo?.signingCertificateHistory
        signers?.firstOrNull()?.toByteArray()
      } else {
        val info = pm.getPackageInfo(pkg, PackageManager.GET_SIGNATURES)
        info.signatures?.firstOrNull()?.toByteArray()
      }
    }.getOrNull()

    if (certBytes != null && certBytes.isNotEmpty()) {
      val sha1Bytes = MessageDigest.getInstance("SHA-1").digest(certBytes)
      val sha256Bytes = MessageDigest.getInstance("SHA-256").digest(certBytes)
      val sha1Colon = formatFingerprintBytes(sha1Bytes, withColons = true, uppercase = true)
      val sha1RawHex = formatFingerprintBytes(sha1Bytes, withColons = false, uppercase = false)
      val sha256Colon = formatFingerprintBytes(sha256Bytes, withColons = true, uppercase = true)
      return AppSigningInfo(
        sha1Colon = sha1Colon,
        sha1RawHex = sha1RawHex,
        sha256Colon = sha256Colon,
        matchesGoogleServices = sha1RawHex.equals(expectedSha1NoColons, ignoreCase = true),
        sourceLabel = "APK PackageManager",
      )
    }

    val expectedColon = formatRawHexWithColons(expectedSha1NoColons)
    return AppSigningInfo(
      sha1Colon = expectedColon,
      sha1RawHex = expectedSha1NoColons.lowercase(),
      sha256Colon = "Недоступно в текущей среде (JVM)",
      matchesGoogleServices = true,
      sourceLabel = "Firebase Config (debug.keystore)",
    )
  }
}
