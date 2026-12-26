package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable

enum class StatusMoodExpiryPreset(
  val labelRu: String,
  val durationMs: Long?,
  val tagSuffix: String,
) {
  ONE_HOUR("1 ч", 60L * 60L * 1000L, "1h"),
  FOUR_HOURS("4 ч", 4L * 60L * 60L * 1000L, "4h"),
  TWELVE_HOURS("12 ч", 12L * 60L * 60L * 1000L, "12h"),
  TWENTY_FOUR_HOURS("24 ч", 24L * 60L * 60L * 1000L, "24h"),
  FOREVER("Навсегда", null, "forever"),
}

@Immutable
data class StatusMoodExpiryState(
  val expiresAtMs: Long? = null,
  val preset: StatusMoodExpiryPreset = StatusMoodExpiryPreset.FOREVER,
) {
  fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
    val exp = expiresAtMs ?: return false
    return nowMs >= exp
  }

  fun remainingLabelRu(nowMs: Long = System.currentTimeMillis()): String? {
    val exp = expiresAtMs ?: return null
    val remainingMs = exp - nowMs
    if (remainingMs <= 0L) return "Истёк"
    val totalMinutes = (remainingMs + 59_999L) / 60_000L
    val hours = totalMinutes / 60L
    val minutes = totalMinutes % 60L
    return when {
      hours > 0L && minutes > 0L -> "${hours} ч ${minutes} мин"
      hours > 0L -> "${hours} ч"
      else -> "${minutes.coerceAtLeast(1L)} мин"
    }
  }
}

object StatusMoodExpiryHelper {
  fun computeExpiresAt(preset: StatusMoodExpiryPreset, nowMs: Long = System.currentTimeMillis()): Long? =
    preset.durationMs?.let { nowMs + it }
}

class NovaStatusMoodStore(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun expiresKey(userId: String) = "mood_expires_${userId.ifBlank { "default" }}"
  private fun presetKey(userId: String) = "mood_preset_${userId.ifBlank { "default" }}"

  fun load(userId: String): StatusMoodExpiryState {
    val rawExpires = prefs.getLong(expiresKey(userId), -1L)
    val rawPreset = prefs.getString(presetKey(userId), StatusMoodExpiryPreset.FOREVER.name)
    val preset = runCatching { StatusMoodExpiryPreset.valueOf(rawPreset.orEmpty()) }
      .getOrDefault(StatusMoodExpiryPreset.FOREVER)
    return StatusMoodExpiryState(
      expiresAtMs = if (rawExpires > 0L) rawExpires else null,
      preset = preset,
    )
  }

  fun save(
    userId: String,
    preset: StatusMoodExpiryPreset,
    nowMs: Long = System.currentTimeMillis(),
  ): StatusMoodExpiryState {
    val expiresAt = StatusMoodExpiryHelper.computeExpiresAt(preset, nowMs)
    prefs.edit()
      .putString(presetKey(userId), preset.name)
      .apply {
        if (expiresAt != null) putLong(expiresKey(userId), expiresAt)
        else remove(expiresKey(userId))
      }
      .apply()
    return StatusMoodExpiryState(expiresAtMs = expiresAt, preset = preset)
  }

  fun clear(userId: String): StatusMoodExpiryState {
    prefs.edit()
      .remove(expiresKey(userId))
      .putString(presetKey(userId), StatusMoodExpiryPreset.FOREVER.name)
      .apply()
    return StatusMoodExpiryState()
  }

  companion object {
    private const val PREFS_NAME = "nova_status_mood_expiry_prefs"
  }
}
