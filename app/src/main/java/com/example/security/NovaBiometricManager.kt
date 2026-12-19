package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

enum class BiometricCapability(
  val isAvailable: Boolean,
  val labelRu: String,
  val descriptionRu: String,
) {
  AVAILABLE(
    isAvailable = true,
    labelRu = "Биометрия готова (отпечаток / лицо)",
    descriptionRu = "Быстрая разблокировка чатов и приватных ключей Notechat по отпечатку пальца или распознаванию лица",
  ),
  NONE_ENROLLED(
    isAvailable = false,
    labelRu = "Биометрия не настроена",
    descriptionRu = "Добавьте отпечаток пальца или лицо (Face Unlock) в настройках безопасности Android",
  ),
  HW_UNAVAILABLE(
    isAvailable = false,
    labelRu = "Датчик временно недоступен",
    descriptionRu = "Биометрический сенсор сейчас занят или недоступен",
  ),
  NO_HARDWARE(
    isAvailable = false,
    labelRu = "Биометрия не поддерживается",
    descriptionRu = "На этом устройстве отсутствует сканер отпечатков пальцев и распознавание лица",
  ),
}

data class BiometricHardwareProfile(
  val hasFingerprint: Boolean,
  val hasFace: Boolean,
  val hasIris: Boolean,
  val strongAvailable: Boolean,
  val weakOrStrongAvailable: Boolean,
) {
  val summaryRu: String
    get() = when {
      hasFingerprint && hasFace -> "Отпечаток пальца или лицо"
      hasFace -> "Распознавание лица (Face Unlock)"
      hasFingerprint -> "Отпечаток пальца"
      else -> "Отпечаток пальца или лицо"
    }
}

object NovaBiometricManager {
  private const val BIOMETRIC_ONLY_AUTHENTICATORS = BIOMETRIC_STRONG or BIOMETRIC_WEAK
  private const val BIOMETRIC_KEY_ALIAS = "notechat_biometric_gate_v1"

  fun checkCapability(context: Context): BiometricCapability {
    val manager = BiometricManager.from(context)
    return mapBiometricResult(manager.canAuthenticate(BIOMETRIC_ONLY_AUTHENTICATORS))
  }

  fun detectHardware(context: Context): BiometricHardwareProfile {
    val pm = context.packageManager
    val hasFp = pm.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
    val hasFace = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      pm.hasSystemFeature(PackageManager.FEATURE_FACE)
    } else {
      false
    }
    val hasIris = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      pm.hasSystemFeature(PackageManager.FEATURE_IRIS)
    } else {
      false
    }
    val manager = BiometricManager.from(context)
    val strong = manager.canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    val weakOrStrong = manager.canAuthenticate(BIOMETRIC_ONLY_AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS
    return BiometricHardwareProfile(
      hasFingerprint = hasFp,
      hasFace = hasFace,
      hasIris = hasIris,
      strongAvailable = strong,
      weakOrStrongAvailable = weakOrStrong,
    )
  }

  internal fun mapBiometricResult(code: Int): BiometricCapability =
    when (code) {
      BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapability.AVAILABLE
      BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricCapability.NONE_ENROLLED
      BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE,
      BiometricManager.BIOMETRIC_ERROR_SECURITY_UPDATE_REQUIRED, -> BiometricCapability.HW_UNAVAILABLE
      else -> BiometricCapability.NO_HARDWARE
    }

  fun isDeviceCredentialFallbackAvailable(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      BiometricManager.from(context)
        .canAuthenticate(BIOMETRIC_STRONG or DEVICE_CREDENTIAL) == BiometricManager.BIOMETRIC_SUCCESS
    } else {
      val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
      km?.isDeviceSecure == true
    }
  }

  fun buildBiometricEnrollIntent(): Intent {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
        putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, BIOMETRIC_ONLY_AUTHENTICATORS)
      }
    } else {
      Intent(Settings.ACTION_SECURITY_SETTINGS)
    }
  }

  /**
   * Creates a Keystore-backed AES-GCM CryptoObject bound to BIOMETRIC_STRONG when available.
   * Returns null on BIOMETRIC_WEAK (e.g. Class-2 Face Unlock) or when Keystore cannot bind,
   * so both Fingerprint and Face Unlock work seamlessly.
   */
  private fun createStrongCryptoObjectOrNull(): BiometricPrompt.CryptoObject? {
    return runCatching {
      val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
      val key = (ks.getKey(BIOMETRIC_KEY_ALIAS, null) as? SecretKey) ?: run {
        val kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val builder = KeyGenParameterSpec.Builder(
          BIOMETRIC_KEY_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
          .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
          .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
          .setUserAuthenticationRequired(true)
          .setInvalidatedByBiometricEnrollment(true)
        kg.init(builder.build())
        kg.generateKey()
      }
      val cipher = Cipher.getInstance("AES/GCM/NoPadding")
      cipher.init(Cipher.ENCRYPT_MODE, key)
      BiometricPrompt.CryptoObject(cipher)
    }.getOrNull()
  }

  fun authenticate(
    context: Context,
    title: String = "Разблокировка Notechat",
    subtitle: String = "Подтвердите отпечаток пальца или лицо для доступа к чатам и ключам",
    negativeButtonText: String = "Использовать PIN-код",
    allowDeviceCredentialFallback: Boolean = false,
    onSuccess: () -> Unit,
    onError: (errorCode: Int, message: String) -> Unit,
    onFailedAttempt: () -> Unit = {},
  ) {
    val activity = context.findFragmentActivity()
    if (activity == null || activity.isFinishing || activity.isDestroyed) {
      onError(BiometricPrompt.ERROR_CANCELED, "Экран не готов для биометрической проверки")
      return
    }

    val capability = checkCapability(context)
    val hw = detectHardware(context)
    val useDeviceCredentialOnly =
      !capability.isAvailable &&
        allowDeviceCredentialFallback &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R &&
        isDeviceCredentialFallbackAvailable(context)

    if (!capability.isAvailable && !useDeviceCredentialOnly) {
      onError(BiometricPrompt.ERROR_HW_NOT_PRESENT, capability.descriptionRu)
      return
    }

    val executor = ContextCompat.getMainExecutor(activity)
    val prompt = BiometricPrompt(
      activity,
      executor,
      object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
          super.onAuthenticationSucceeded(result)
          E2eeCryptoManager.unlockSessionCryptoCaches()
          onSuccess()
        }

        override fun onAuthenticationFailed() {
          super.onAuthenticationFailed()
          onFailedAttempt()
        }

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
          super.onAuthenticationError(errorCode, errString)
          onError(errorCode, errString.toString())
        }
      },
    )

    val builder = BiometricPrompt.PromptInfo.Builder()
      .setTitle(title)
      .setSubtitle(subtitle)
      .setConfirmationRequired(false)

    // Prefer BIOMETRIC_STRONG | BIOMETRIC_WEAK so both fingerprint and face unlock are offered.
    // Bind Keystore CryptoObject only if strong biometrics are solely required (no Class-2 face sensor).
    val useStrongCrypto = !useDeviceCredentialOnly && hw.strongAvailable && !hw.hasFace
    if (useDeviceCredentialOnly && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      builder.setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
    } else if (useStrongCrypto) {
      val crypto = createStrongCryptoObjectOrNull()
      if (crypto != null) {
        builder.setAllowedAuthenticators(BIOMETRIC_STRONG)
        builder.setNegativeButtonText(negativeButtonText)
        try {
          prompt.authenticate(builder.build(), crypto)
          return
        } catch (_: Exception) {
          // Fall back to standard biometric prompt below
        }
      }
      builder.setAllowedAuthenticators(BIOMETRIC_ONLY_AUTHENTICATORS)
      builder.setNegativeButtonText(negativeButtonText)
    } else {
      builder.setAllowedAuthenticators(BIOMETRIC_ONLY_AUTHENTICATORS)
      builder.setNegativeButtonText(negativeButtonText)
    }

    try {
      prompt.authenticate(builder.build())
    } catch (e: Exception) {
      onError(BiometricPrompt.ERROR_HW_UNAVAILABLE, e.localizedMessage ?: "Биометрия недоступна")
    }
  }
}

tailrec fun Context.findFragmentActivity(): FragmentActivity? =
  when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
  }
