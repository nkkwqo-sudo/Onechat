package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

data class EncryptedPayload(
  val ciphertextBase64: String,
  val ivBase64: String,
)

data class EncryptedBytesPayload(
  val ciphertextBytes: ByteArray,
  val ivBase64: String,
)

data class EcKeyPairEncoded(
  val publicKeyBase64: String,
  val privateKeyBase64: String,
)

data class DecryptedArchivePayload(
  val chatId: String,
  val chatTitle: String,
  val messageCount: Int,
  val historyJson: String,
  val historyTxt: String,
)

object E2eeCryptoManager {
  private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
  private const val GCM_TAG_LENGTH_BITS = 128
  private const val GCM_IV_LENGTH_BYTES = 12
  private const val ROOM_KEY_SALT = "NOVA_MESSENGER_E2EE_V1"
  private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
  private const val IDENTITY_VAULT_ALIAS = "notechat_identity_vault_v1"
  private const val SEALED_KEYSTORE_PREFIX = "NVKS1:"
  private const val SEALED_LOCAL_PREFIX = "NVWS1:"
  private const val ARCHIVE_FORMAT_ID = "NOTECHAT_ENCRYPTED_ARCHIVE_V1"
  private const val ARCHIVE_PBKDF2_ITERATIONS = 120_000
  private const val ARCHIVE_SALT_BYTES = 16

  private val roomKeyCache = object : LruCache<String, ByteArray>(64) {}
  private val fallbackSpecCache = object : LruCache<String, SecretKeySpec>(64) {}
  private val sessionVaultLocked = AtomicBoolean(false)
  private val STREAM_MAGIC = byteArrayOf(
    'N'.code.toByte(),
    'V'.code.toByte(),
    'E'.code.toByte(),
    'N'.code.toByte(),
    'C'.code.toByte(),
    '1'.code.toByte(),
  )
  const val STREAM_IV_PREFIX = "STREAM_NVENC1:"
  private const val STREAM_BASE_NONCE_BYTES = 8
  private const val STREAM_CHUNK_SIZE_BYTES = 512 * 1024

  fun isSessionVaultLocked(): Boolean = sessionVaultLocked.get()

  fun lockSessionCryptoCaches() {
    sessionVaultLocked.set(true)
    synchronized(roomKeyCache) {
      roomKeyCache.evictAll()
    }
    synchronized(fallbackSpecCache) {
      fallbackSpecCache.evictAll()
    }
  }

  fun unlockSessionCryptoCaches() {
    sessionVaultLocked.set(false)
  }

  fun isSealedPrivateKey(value: String): Boolean =
    value.startsWith(SEALED_KEYSTORE_PREFIX) || value.startsWith(SEALED_LOCAL_PREFIX)

  fun sealIdentityPrivateKey(rawPrivateKeyBase64: String, scopeUid: String): String {
    if (rawPrivateKeyBase64.isBlank()) return ""
    if (isSealedPrivateKey(rawPrivateKeyBase64)) return rawPrivateKeyBase64
    val scope = scopeUid.ifBlank { "default" }
    val plainBytes = rawPrivateKeyBase64.toByteArray(Charsets.UTF_8)

    val ksSealed = runCatching {
      val masterKey = getOrCreateAndroidKeyStoreAesKey()
      val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, masterKey)
      val iv = cipher.iv
      val aad = "NVKS1|$scope".toByteArray(Charsets.UTF_8)
      cipher.updateAAD(aad)
      val enc = cipher.doFinal(plainBytes)
      val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
      val encB64 = Base64.encodeToString(enc, Base64.NO_WRAP)
      "$SEALED_KEYSTORE_PREFIX$ivB64:$encB64"
    }.getOrNull()
    if (ksSealed != null) return ksSealed

    // Fallback envelope (e.g., Robolectric JVM or devices without Keystore provider)
    val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
    val localKey = deriveLocalVaultKey(scope)
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, localKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    cipher.updateAAD("NVWS1|$scope".toByteArray(Charsets.UTF_8))
    val enc = cipher.doFinal(plainBytes)
    val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
    val encB64 = Base64.encodeToString(enc, Base64.NO_WRAP)
    return "$SEALED_LOCAL_PREFIX$ivB64:$encB64"
  }

  fun unsealIdentityPrivateKey(storedValue: String, scopeUid: String): String {
    if (storedValue.isBlank()) return ""
    if (sessionVaultLocked.get()) return ""
    val scope = scopeUid.ifBlank { "default" }
    return when {
      storedValue.startsWith(SEALED_KEYSTORE_PREFIX) -> {
        runCatching {
          val parts = storedValue.removePrefix(SEALED_KEYSTORE_PREFIX).split(':', limit = 2)
          require(parts.size == 2)
          val iv = Base64.decode(parts[0], Base64.NO_WRAP)
          val enc = Base64.decode(parts[1], Base64.NO_WRAP)
          val masterKey = getOrCreateAndroidKeyStoreAesKey()
          val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
          cipher.init(Cipher.DECRYPT_MODE, masterKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
          cipher.updateAAD("NVKS1|$scope".toByteArray(Charsets.UTF_8))
          String(cipher.doFinal(enc), Charsets.UTF_8)
        }.getOrDefault("")
      }
      storedValue.startsWith(SEALED_LOCAL_PREFIX) -> {
        runCatching {
          val parts = storedValue.removePrefix(SEALED_LOCAL_PREFIX).split(':', limit = 2)
          require(parts.size == 2)
          val iv = Base64.decode(parts[0], Base64.NO_WRAP)
          val enc = Base64.decode(parts[1], Base64.NO_WRAP)
          val localKey = deriveLocalVaultKey(scope)
          val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
          cipher.init(Cipher.DECRYPT_MODE, localKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
          cipher.updateAAD("NVWS1|$scope".toByteArray(Charsets.UTF_8))
          String(cipher.doFinal(enc), Charsets.UTF_8)
        }.getOrDefault("")
      }
      else -> storedValue
    }
  }

  private fun getOrCreateAndroidKeyStoreAesKey(): SecretKey {
    val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    val existing = runCatching { ks.getKey(IDENTITY_VAULT_ALIAS, null) as? SecretKey }.getOrNull()
    if (existing != null) return existing
    val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
    val spec = KeyGenParameterSpec.Builder(
      IDENTITY_VAULT_ALIAS,
      KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
    )
      .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
      .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
      .setKeySize(256)
      .setRandomizedEncryptionRequired(true)
      .build()
    keyGen.init(spec)
    return keyGen.generateKey()
  }

  private fun deriveLocalVaultKey(scopeUid: String): SecretKeySpec {
    val bytes = hkdfSha256(
      ikm = "NOTECHAT_LOCAL_IDENTITY_VAULT|$scopeUid".toByteArray(Charsets.UTF_8),
      salt = "NOTECHAT_VAULT_SALT_V1".toByteArray(Charsets.UTF_8),
      info = "ec-private-key-$scopeUid".toByteArray(Charsets.UTF_8),
      length = 32,
    )
    return SecretKeySpec(bytes, "AES")
  }

  fun generateEcIdentityKeyPair(): EcKeyPairEncoded {
    return try {
      val kpg = KeyPairGenerator.getInstance("EC")
      kpg.initialize(ECGenParameterSpec("secp256r1"))
      val pair = kpg.generateKeyPair()
      EcKeyPairEncoded(
        publicKeyBase64 = Base64.encodeToString(pair.public.encoded, Base64.NO_WRAP),
        privateKeyBase64 = Base64.encodeToString(pair.private.encoded, Base64.NO_WRAP),
      )
    } catch (_: Exception) {
      val randomBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
      val pubBytes = MessageDigest.getInstance("SHA-256").digest(randomBytes)
      EcKeyPairEncoded(
        publicKeyBase64 = Base64.encodeToString(pubBytes, Base64.NO_WRAP),
        privateKeyBase64 = Base64.encodeToString(randomBytes, Base64.NO_WRAP),
      )
    }
  }

  fun deriveSharedRoomKey(
    chatId: String,
    localPrivateKeyBase64: String? = null,
    peerPublicKeyBase64: String? = null,
  ): ByteArray {
    val cacheKey = if (localPrivateKeyBase64.isNullOrBlank() || peerPublicKeyBase64.isNullOrBlank()) {
      "base:$chatId"
    } else {
      "ecdh:$chatId:${localPrivateKeyBase64.hashCode()}:${peerPublicKeyBase64.hashCode()}"
    }
    synchronized(roomKeyCache) {
      roomKeyCache.get(cacheKey)?.let { return it }
    }

    val ikm: ByteArray =
      if (!localPrivateKeyBase64.isNullOrBlank() && !peerPublicKeyBase64.isNullOrBlank()) {
        try {
          val kf = KeyFactory.getInstance("EC")
          val priv = kf.generatePrivate(PKCS8EncodedKeySpec(Base64.decode(localPrivateKeyBase64, Base64.NO_WRAP)))
          val pub = kf.generatePublic(X509EncodedKeySpec(Base64.decode(peerPublicKeyBase64, Base64.NO_WRAP)))
          val ka = KeyAgreement.getInstance("ECDH")
          ka.init(priv)
          ka.doPhase(pub, true)
          ka.generateSecret()
        } catch (_: Exception) {
          chatId.toByteArray(Charsets.UTF_8)
        }
      } else {
        chatId.toByteArray(Charsets.UTF_8)
      }

    val derived = hkdfSha256(
      ikm = ikm + chatId.toByteArray(Charsets.UTF_8),
      salt = ROOM_KEY_SALT.toByteArray(Charsets.UTF_8),
      info = "nova-chat-$chatId".toByteArray(Charsets.UTF_8),
      length = 32,
    )
    synchronized(roomKeyCache) {
      roomKeyCache.put(cacheKey, derived)
    }
    return derived
  }

  private fun fallbackAesSpec(chatId: String): SecretKeySpec {
    synchronized(fallbackSpecCache) {
      fallbackSpecCache.get(chatId)?.let { return it }
    }
    val spec = SecretKeySpec(deriveSharedRoomKey(chatId), "AES")
    synchronized(fallbackSpecCache) {
      fallbackSpecCache.put(chatId, spec)
    }
    return spec
  }

  fun computeKeyFingerprint(chatId: String, keyBytes: ByteArray? = null): String {
    val material = keyBytes ?: deriveSharedRoomKey(chatId)
    val digest = MessageDigest.getInstance("SHA-256").digest(material + chatId.toByteArray())
    return digest.take(8)
      .joinToString("") { "%02X".format(it) }
      .chunked(4)
      .joinToString("-")
  }

  fun encryptMessage(plaintext: String, chatId: String, keyBytes: ByteArray? = null): EncryptedPayload {
    val keySpec = if (keyBytes != null) SecretKeySpec(keyBytes, "AES") else fallbackAesSpec(chatId)
    val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
    return EncryptedPayload(
      ciphertextBase64 = Base64.encodeToString(encrypted, Base64.NO_WRAP),
      ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
    )
  }

  fun decryptMessage(ciphertextBase64: String, ivBase64: String, chatId: String, keyBytes: ByteArray? = null): String {
    if (ivBase64.isBlank()) return ciphertextBase64
    return try {
      val keySpec = if (keyBytes != null) SecretKeySpec(keyBytes, "AES") else fallbackAesSpec(chatId)
      val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
      val encrypted = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
      val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
      val plain = cipher.doFinal(encrypted)
      String(plain, Charsets.UTF_8)
    } catch (_: Exception) {
      // If encrypted with a fallback key or legacy text, attempt alternate room key before showing placeholder
      try {
        val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
        val encrypted = Base64.decode(ciphertextBase64, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, fallbackAesSpec(chatId), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        String(cipher.doFinal(encrypted), Charsets.UTF_8)
      } catch (_: Exception) {
        "🔒 Зашифрованное сообщение"
      }
    }
  }

  fun encryptBytes(plainBytes: ByteArray, chatId: String, keyBytes: ByteArray? = null): EncryptedBytesPayload {
    val key = keyBytes ?: deriveSharedRoomKey(chatId)
    val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    val encrypted = cipher.doFinal(plainBytes)
    return EncryptedBytesPayload(
      ciphertextBytes = encrypted,
      ivBase64 = Base64.encodeToString(iv, Base64.NO_WRAP),
    )
  }

  fun decryptBytes(encryptedBytes: ByteArray, ivBase64: String, chatId: String, keyBytes: ByteArray? = null): ByteArray {
    val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
    return try {
      val key = keyBytes ?: deriveSharedRoomKey(chatId)
      val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
      cipher.doFinal(encryptedBytes)
    } catch (primaryEx: Exception) {
      val fallbackKey = deriveSharedRoomKey(chatId)
      val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(fallbackKey, "AES"), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
      cipher.doFinal(encryptedBytes)
    }
  }

  fun encryptFileStreaming(
    inputFile: java.io.File,
    outputFile: java.io.File,
    chatId: String,
    keyBytes: ByteArray? = null,
    onProgress: ((Long, Long) -> Unit)? = null,
  ): String {
    val key = keyBytes ?: deriveSharedRoomKey(chatId)
    val keySpec = SecretKeySpec(key, "AES")
    val baseNonce = ByteArray(STREAM_BASE_NONCE_BYTES).also { SecureRandom().nextBytes(it) }
    val totalInputBytes = inputFile.length().coerceAtLeast(0L)
    val plainBuf = ByteArray(STREAM_CHUNK_SIZE_BYTES)
    val cipherBuf = ByteArray(STREAM_CHUNK_SIZE_BYTES + 64)
    val chunkIv = ByteArray(GCM_IV_LENGTH_BYTES)
    System.arraycopy(baseNonce, 0, chunkIv, 0, STREAM_BASE_NONCE_BYTES)

    outputFile.parentFile?.mkdirs()
    val tmpOut = java.io.File(outputFile.parentFile, "${outputFile.name}.enc.tmp")
    var succeeded = false
    try {
      java.io.BufferedInputStream(inputFile.inputStream(), 64 * 1024).use { input ->
        java.io.DataOutputStream(java.io.BufferedOutputStream(tmpOut.outputStream(), 64 * 1024)).use { out ->
          out.write(STREAM_MAGIC)
          out.write(baseNonce)

          var nextFirstByte = input.read()
          var chunkIndex = 0
          var processedBytes = 0L

          do {
            var readLen = 0
            if (nextFirstByte != -1) {
              plainBuf[0] = nextFirstByte.toByte()
              readLen = 1
              while (readLen < STREAM_CHUNK_SIZE_BYTES) {
                val n = input.read(plainBuf, readLen, STREAM_CHUNK_SIZE_BYTES - readLen)
                if (n <= 0) break
                readLen += n
              }
              nextFirstByte = input.read()
            }
            val isLast = nextFirstByte == -1
            writeChunkIndexIv(chunkIv, chunkIndex)
            val aad = buildStreamChunkAad(chatId, chunkIndex, isLast)

            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_LENGTH_BITS, chunkIv))
            cipher.updateAAD(aad)
            val cipherLen = cipher.doFinal(plainBuf, 0, readLen, cipherBuf, 0)

            out.writeInt(cipherLen)
            out.writeByte(if (isLast) 1 else 0)
            out.write(cipherBuf, 0, cipherLen)

            processedBytes += readLen
            onProgress?.invoke(processedBytes, totalInputBytes)
            chunkIndex++
          } while (!isLast)
          out.flush()
        }
      }
      if (outputFile.exists()) outputFile.delete()
      if (!tmpOut.renameTo(outputFile)) {
        tmpOut.copyTo(outputFile, overwrite = true)
        tmpOut.delete()
      }
      succeeded = true
    } finally {
      if (!succeeded) {
        tmpOut.delete()
      }
    }
    return STREAM_IV_PREFIX + Base64.encodeToString(baseNonce, Base64.NO_WRAP)
  }

  fun decryptFileStreaming(
    inputFile: java.io.File,
    outputFile: java.io.File,
    ivBase64: String,
    chatId: String,
    keyBytes: ByteArray? = null,
    onProgress: ((Long, Long) -> Unit)? = null,
  ) {
    outputFile.parentFile?.mkdirs()
    if (ivBase64.isBlank()) {
      inputFile.inputStream().use { input ->
        outputFile.outputStream().use { out ->
          val buf = ByteArray(64 * 1024)
          while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            out.write(buf, 0, n)
          }
        }
      }
      return
    }

    val isStreamHeader = ivBase64.startsWith(STREAM_IV_PREFIX) || hasStreamMagicHeader(inputFile)
    if (!isStreamHeader) {
      val encryptedBytes = inputFile.readBytes()
      val plainBytes = decryptBytes(
        encryptedBytes = encryptedBytes,
        ivBase64 = ivBase64,
        chatId = chatId,
        keyBytes = keyBytes,
      )
      outputFile.writeBytes(plainBytes)
      onProgress?.invoke(plainBytes.size.toLong(), plainBytes.size.toLong())
      return
    }

    val primaryKey = keyBytes ?: deriveSharedRoomKey(chatId)
    decryptStreamWithKey(
      inputFile = inputFile,
      outputFile = outputFile,
      ivBase64 = ivBase64,
      chatId = chatId,
      keyBytes = primaryKey,
      onProgress = onProgress,
    )
  }

  private fun decryptStreamWithKey(
    inputFile: java.io.File,
    outputFile: java.io.File,
    ivBase64: String,
    chatId: String,
    keyBytes: ByteArray,
    onProgress: ((Long, Long) -> Unit)?,
  ) {
    val totalInputBytes = inputFile.length().coerceAtLeast(0L)
    val expectedNonce = if (ivBase64.startsWith(STREAM_IV_PREFIX)) {
      Base64.decode(ivBase64.removePrefix(STREAM_IV_PREFIX), Base64.NO_WRAP)
    } else {
      null
    }
    val keySpec = SecretKeySpec(keyBytes, "AES")
    val tmpOut = java.io.File(outputFile.parentFile, "${outputFile.name}.dec.tmp")
    var succeeded = false
    try {
      java.io.DataInputStream(java.io.BufferedInputStream(inputFile.inputStream(), 64 * 1024)).use { dataIn ->
        val magic = ByteArray(STREAM_MAGIC.size)
        dataIn.readFully(magic)
        if (!magic.contentEquals(STREAM_MAGIC)) {
          throw IllegalStateException("Неверный формат зашифрованного потока")
        }
        val fileNonce = ByteArray(STREAM_BASE_NONCE_BYTES)
        dataIn.readFully(fileNonce)
        if (expectedNonce != null && !expectedNonce.contentEquals(fileNonce)) {
          throw IllegalStateException("Несовпадение nonce зашифрованного потока")
        }

        val chunkIv = ByteArray(GCM_IV_LENGTH_BYTES)
        System.arraycopy(fileNonce, 0, chunkIv, 0, STREAM_BASE_NONCE_BYTES)
        var cipherBuf = ByteArray(STREAM_CHUNK_SIZE_BYTES + 64)
        var plainBuf = ByteArray(STREAM_CHUNK_SIZE_BYTES + 32)
        var chunkIndex = 0
        var sawLastChunk = false
        var bytesConsumed = (STREAM_MAGIC.size + STREAM_BASE_NONCE_BYTES).toLong()

        java.io.BufferedOutputStream(tmpOut.outputStream(), 64 * 1024).use { out ->
          while (true) {
            val lenOrEof = dataIn.read()
            if (lenOrEof == -1) break
            val b1 = dataIn.readUnsignedByte()
            val b2 = dataIn.readUnsignedByte()
            val b3 = dataIn.readUnsignedByte()
            val cipherLen = (lenOrEof shl 24) or (b1 shl 16) or (b2 shl 8) or b3
            if (cipherLen < 16 || cipherLen > STREAM_CHUNK_SIZE_BYTES + 1024) {
              throw IllegalStateException("Поврежденный размер блока шифра: $cipherLen")
            }
            val flags = dataIn.readUnsignedByte()
            val isLast = flags == 1
            if (sawLastChunk) {
              throw IllegalStateException("Обнаружены лишние данные после последнего блока")
            }
            if (cipherBuf.size < cipherLen) cipherBuf = ByteArray(cipherLen)
            dataIn.readFully(cipherBuf, 0, cipherLen)

            writeChunkIndexIv(chunkIv, chunkIndex)
            val aad = buildStreamChunkAad(chatId, chunkIndex, isLast)

            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_LENGTH_BITS, chunkIv))
            cipher.updateAAD(aad)
            val neededPlain = cipher.getOutputSize(cipherLen)
            if (plainBuf.size < neededPlain) plainBuf = ByteArray(neededPlain)
            val plainLen = cipher.doFinal(cipherBuf, 0, cipherLen, plainBuf, 0)
            if (plainLen > 0) {
              out.write(plainBuf, 0, plainLen)
            }

            bytesConsumed += 5L + cipherLen.toLong()
            onProgress?.invoke(bytesConsumed.coerceAtMost(totalInputBytes), totalInputBytes)
            if (isLast) sawLastChunk = true
            chunkIndex++
          }
          out.flush()
        }
        if (!sawLastChunk) {
          throw IllegalStateException("Зашифрованный файл обрезан")
        }
      }
      if (outputFile.exists()) outputFile.delete()
      if (!tmpOut.renameTo(outputFile)) {
        tmpOut.copyTo(outputFile, overwrite = true)
        tmpOut.delete()
      }
      succeeded = true
    } finally {
      if (!succeeded) {
        tmpOut.delete()
      }
    }
  }

  private fun hasStreamMagicHeader(file: java.io.File): Boolean {
    if (!file.exists() || file.length() < STREAM_MAGIC.size) return false
    return runCatching {
      file.inputStream().use { input ->
        val header = ByteArray(STREAM_MAGIC.size)
        val n = input.read(header)
        n == STREAM_MAGIC.size && header.contentEquals(STREAM_MAGIC)
      }
    }.getOrDefault(false)
  }

  private fun writeChunkIndexIv(iv: ByteArray, chunkIndex: Int) {
    iv[8] = ((chunkIndex ushr 24) and 0xFF).toByte()
    iv[9] = ((chunkIndex ushr 16) and 0xFF).toByte()
    iv[10] = ((chunkIndex ushr 8) and 0xFF).toByte()
    iv[11] = (chunkIndex and 0xFF).toByte()
  }

  private fun buildStreamChunkAad(chatId: String, chunkIndex: Int, isLast: Boolean): ByteArray {
    return "NVENC1|$chatId|$chunkIndex|${if (isLast) 1 else 0}".toByteArray(Charsets.UTF_8)
  }

  // ---- Password-Protected Local Encrypted Chat History Archive (ZIP + PBKDF2-HMAC-SHA256 + AES-256-GCM) ----

  fun exportEncryptedChatArchiveZip(
    chatId: String,
    chatTitle: String,
    historyJson: String,
    historyTxt: String,
    messageCount: Int,
    password: String,
    iterations: Int = ARCHIVE_PBKDF2_ITERATIONS,
  ): ByteArray {
    require(password.length >= 6) { "Пароль архива должен содержать минимум 6 символов" }
    val safeIterations = iterations.coerceAtLeast(10_000)
    val salt = ByteArray(ARCHIVE_SALT_BYTES).also { SecureRandom().nextBytes(it) }
    val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
    val derivedKey = pbkdf2HmacSha256(
      password = password.toByteArray(Charsets.UTF_8),
      salt = salt,
      iterations = safeIterations,
      keyLengthBytes = 32,
    )

    val bundleBytes = JSONObject().apply {
      put("format", ARCHIVE_FORMAT_ID)
      put("chatId", chatId)
      put("chatTitle", chatTitle)
      put("messageCount", messageCount)
      put("historyJson", historyJson)
      put("historyTxt", historyTxt)
    }.toString().toByteArray(Charsets.UTF_8)

    val aad = buildArchiveAad(chatId, safeIterations)
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(derivedKey, "AES"), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    cipher.updateAAD(aad)
    val encryptedPayload = cipher.doFinal(bundleBytes)

    val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
    val manifestJson = JSONObject().apply {
      put("format", ARCHIVE_FORMAT_ID)
      put("app", "Notechat")
      put("chatId", chatId)
      put("chatTitle", chatTitle)
      put("messageCount", messageCount)
      put("kdf", "PBKDF2WithHmacSHA256")
      put("iterations", safeIterations)
      put("cipher", "AES-256-GCM")
      put("saltBase64", Base64.encodeToString(salt, Base64.NO_WRAP))
      put("ivBase64", Base64.encodeToString(iv, Base64.NO_WRAP))
      put("exportedAtIso", isoFmt.format(Date()))
    }.toString(2)

    val readmeText = buildString {
      append("Notechat — Зашифрованный локальный архив чата\n")
      append("Чат: $chatTitle ($messageCount сообщ.)\n")
      append("Шифрование: AES-256-GCM (PBKDF2-HMAC-SHA256, $safeIterations итераций)\n")
      append("Файл chat_history.nvenc защищён вашим паролем.\n")
    }

    val baos = ByteArrayOutputStream()
    ZipOutputStream(baos).use { zos ->
      zos.putNextEntry(ZipEntry("README.txt"))
      zos.write(readmeText.toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      zos.putNextEntry(ZipEntry("manifest.json"))
      zos.write(manifestJson.toByteArray(Charsets.UTF_8))
      zos.closeEntry()

      zos.putNextEntry(ZipEntry("chat_history.nvenc"))
      zos.write(encryptedPayload)
      zos.closeEntry()
    }
    return baos.toByteArray()
  }

  fun decryptEncryptedChatArchiveZip(zipBytes: ByteArray, password: String): DecryptedArchivePayload {
    require(password.isNotEmpty()) { "Введите пароль от архива" }
    var manifestText: String? = null
    var encryptedPayload: ByteArray? = null

    ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
      var entry = zis.nextEntry
      while (entry != null) {
        when (entry.name) {
          "manifest.json" -> manifestText = zis.readBytes().toString(Charsets.UTF_8)
          "chat_history.nvenc" -> encryptedPayload = zis.readBytes()
        }
        zis.closeEntry()
        entry = zis.nextEntry
      }
    }

    val manifest = JSONObject(manifestText ?: error("Отсутствует manifest.json в архиве"))
    val cipherBytes = encryptedPayload ?: error("Отсутствует chat_history.nvenc в архиве")
    require(manifest.optString("format") == ARCHIVE_FORMAT_ID) { "Неподдерживаемый формат архива" }

    val chatId = manifest.getString("chatId")
    val iterations = manifest.getInt("iterations").coerceAtLeast(10_000)
    val salt = Base64.decode(manifest.getString("saltBase64"), Base64.NO_WRAP)
    val iv = Base64.decode(manifest.getString("ivBase64"), Base64.NO_WRAP)

    val derivedKey = pbkdf2HmacSha256(
      password = password.toByteArray(Charsets.UTF_8),
      salt = salt,
      iterations = iterations,
      keyLengthBytes = 32,
    )

    val aad = buildArchiveAad(chatId, iterations)
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(derivedKey, "AES"), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    cipher.updateAAD(aad)
    val plainJson = String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    val bundle = JSONObject(plainJson)
    return DecryptedArchivePayload(
      chatId = bundle.optString("chatId", chatId),
      chatTitle = bundle.optString("chatTitle", manifest.optString("chatTitle")),
      messageCount = bundle.optInt("messageCount", manifest.optInt("messageCount", 0)),
      historyJson = bundle.getString("historyJson"),
      historyTxt = bundle.optString("historyTxt"),
    )
  }

  private fun buildArchiveAad(chatId: String, iterations: Int): ByteArray =
    "$ARCHIVE_FORMAT_ID|$chatId|$iterations".toByteArray(Charsets.UTF_8)

  private const val CLOUD_BACKUP_FORMAT_ID = "NOTECHAT_CLOUD_BACKUP_V1"

  fun encryptCloudBackupBundle(
    bundleJson: String,
    passphrase: String,
    scopeUid: String,
    iterations: Int = 100_000,
  ): ByteArray {
    require(passphrase.length >= 4) { "Пароль резервной копии должен быть не короче 4 символов" }
    require(scopeUid.isNotBlank()) { "Не указан UID пользователя для резервной копии" }
    val safeIterations = iterations.coerceAtLeast(10_000)
    val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
    val iv = ByteArray(GCM_IV_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
    val derivedKey = pbkdf2HmacSha256(
      password = passphrase.toByteArray(Charsets.UTF_8),
      salt = salt,
      iterations = safeIterations,
      keyLengthBytes = 32,
    )
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(derivedKey, "AES"), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    cipher.updateAAD("$CLOUD_BACKUP_FORMAT_ID|$scopeUid|$safeIterations".toByteArray(Charsets.UTF_8))
    val ciphertext = cipher.doFinal(bundleJson.toByteArray(Charsets.UTF_8))
    val envelope = JSONObject().apply {
      put("format", CLOUD_BACKUP_FORMAT_ID)
      put("scopeUid", scopeUid)
      put("iterations", safeIterations)
      put("saltBase64", Base64.encodeToString(salt, Base64.NO_WRAP))
      put("ivBase64", Base64.encodeToString(iv, Base64.NO_WRAP))
      put("ciphertextBase64", Base64.encodeToString(ciphertext, Base64.NO_WRAP))
    }
    return envelope.toString().toByteArray(Charsets.UTF_8)
  }

  fun decryptCloudBackupBundle(
    archiveBytes: ByteArray,
    passphrase: String,
  ): String {
    require(passphrase.isNotEmpty()) { "Введите пароль расшифровки резервной копии" }
    val envelope = runCatching {
      JSONObject(String(archiveBytes, Charsets.UTF_8))
    }.getOrElse {
      throw IllegalArgumentException("Повреждённый файл резервной копии", it)
    }
    require(envelope.optString("format") == CLOUD_BACKUP_FORMAT_ID) {
      "Неподдерживаемый формат резервной копии"
    }
    val scopeUid = envelope.getString("scopeUid")
    val iterations = envelope.getInt("iterations").coerceAtLeast(10_000)
    val salt = Base64.decode(envelope.getString("saltBase64"), Base64.NO_WRAP)
    val iv = Base64.decode(envelope.getString("ivBase64"), Base64.NO_WRAP)
    val ciphertext = Base64.decode(envelope.getString("ciphertextBase64"), Base64.NO_WRAP)
    val derivedKey = pbkdf2HmacSha256(
      password = passphrase.toByteArray(Charsets.UTF_8),
      salt = salt,
      iterations = iterations,
      keyLengthBytes = 32,
    )
    val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(derivedKey, "AES"), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
    cipher.updateAAD("$CLOUD_BACKUP_FORMAT_ID|$scopeUid|$iterations".toByteArray(Charsets.UTF_8))
    val plainBytes = try {
      cipher.doFinal(ciphertext)
    } catch (e: Exception) {
      throw IllegalArgumentException("Неверный пароль или повреждённые E2EE-данные", e)
    }
    return String(plainBytes, Charsets.UTF_8)
  }

  fun pbkdf2HmacSha256(
    password: ByteArray,
    salt: ByteArray,
    iterations: Int,
    keyLengthBytes: Int = 32,
  ): ByteArray {
    val mac = Mac.getInstance("HmacSHA256")
    val keyMaterial = if (password.isEmpty()) byteArrayOf(0) else password
    mac.init(SecretKeySpec(keyMaterial, "HmacSHA256"))
    val hashLen = mac.macLength
    val blockCount = (keyLengthBytes + hashLen - 1) / hashLen
    val output = ByteArray(blockCount * hashLen)
    val intBuf = ByteArray(4)

    for (block in 1..blockCount) {
      intBuf[0] = ((block ushr 24) and 0xFF).toByte()
      intBuf[1] = ((block ushr 16) and 0xFF).toByte()
      intBuf[2] = ((block ushr 8) and 0xFF).toByte()
      intBuf[3] = (block and 0xFF).toByte()

      mac.reset()
      mac.update(salt)
      mac.update(intBuf)
      var u = mac.doFinal()
      val t = u.copyOf()

      for (iter in 2..iterations) {
        mac.reset()
        u = mac.doFinal(u)
        for (k in t.indices) {
          t[k] = (t[k].toInt() xor u[k].toInt()).toByte()
        }
      }
      System.arraycopy(t, 0, output, (block - 1) * hashLen, hashLen)
    }
    return output.copyOf(keyLengthBytes)
  }

  fun generateSaltHex(): String {
    val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun hashPasscode(pin: String, salt: String): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val bytes = digest.digest("$salt:$pin:NOVA_PIN_V1".toByteArray(Charsets.UTF_8))
    return bytes.joinToString("") { "%02x".format(it) }
  }

  fun verifyPasscode(pin: String, salt: String, expectedHash: String): Boolean {
    if (salt.isBlank() || expectedHash.isBlank()) return false
    val actual = hashPasscode(pin, salt).toByteArray(Charsets.UTF_8)
    val expected = expectedHash.toByteArray(Charsets.UTF_8)
    return MessageDigest.isEqual(actual, expected)
  }

  private fun hkdfSha256(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
    val prkMac = Mac.getInstance("HmacSHA256")
    prkMac.init(SecretKeySpec(salt, "HmacSHA256"))
    val prk = prkMac.doFinal(ikm)

    val okm = ByteArray(length)
    var t = ByteArray(0)
    var offset = 0
    var counter = 1
    while (offset < length) {
      val mac = Mac.getInstance("HmacSHA256")
      mac.init(SecretKeySpec(prk, "HmacSHA256"))
      mac.update(t)
      mac.update(info)
      mac.update(counter.toByte())
      t = mac.doFinal()
      val copyLen = minOf(t.size, length - offset)
      System.arraycopy(t, 0, okm, offset, copyLen)
      offset += copyLen
      counter++
    }
    return okm
  }
}
