package com.example.data.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import com.example.performance.NovaPerfConfig
import com.example.performance.NovaPerfMode
import com.example.performance.SocTier
import java.util.Locale

/**
 * Extended 18-language phrase & enum localization helper complementing [NovaUiLocalization].
 * Ensures every button, label, dialog, enum, and status in Notechat translates immediately
 * when the user switches [NovaAppLanguage] in Settings.
 */
object NovaExtendedL10n {
  private val entries = HashMap<String, Array<String>>(1024)

  @Volatile
  private var initialized = false

  private fun ensureInitialized() {
    if (!initialized) {
      synchronized(this) {
        if (!initialized) {
          initialized = true
        }
      }
    }
  }

  internal fun put(
    ru: String,
    en: String,
    ja: String,
    ko: String,
    fr: String,
    es: String,
    ar: String,
    pt: String,
    it: String,
    de: String,
    zh: String,
    tr: String,
    uk: String,
    pl: String,
    hi: String,
    kk: String,
    uz: String,
    id: String,
  ) {
    entries[ru] = arrayOf(
      ru, en, ja, ko, fr, es, ar, pt, it, de, zh, tr, uk, pl, hi, kk, uz, id,
    )
  }

  fun tr(language: NovaAppLanguage, ru: String): String {
    if (language == NovaAppLanguage.RUSSIAN || ru.isEmpty()) return ru
    ensureInitialized()
    val pack = entries[ru] ?: return ru
    val idx = language.ordinal
    return pack.getOrNull(idx)?.takeIf { it.isNotBlank() }
      ?: pack.getOrNull(NovaAppLanguage.ENGLISH.ordinal)?.takeIf { it.isNotBlank() }
      ?: ru
  }

  fun fmt(language: NovaAppLanguage, ruTemplate: String, vararg args: Any?): String {
    var out = tr(language, ruTemplate)
    for (i in args.indices) {
      out = out.replace("{$i}", args[i]?.toString().orEmpty())
    }
    return out
  }

  fun localeFor(language: NovaAppLanguage): Locale = when (language) {
    NovaAppLanguage.RUSSIAN -> Locale("ru")
    NovaAppLanguage.ENGLISH -> Locale.ENGLISH
    NovaAppLanguage.JAPANESE -> Locale.JAPANESE
    NovaAppLanguage.KOREAN -> Locale.KOREAN
    NovaAppLanguage.FRENCH -> Locale.FRENCH
    NovaAppLanguage.SPANISH -> Locale("es")
    NovaAppLanguage.ARABIC -> Locale("ar")
    NovaAppLanguage.PORTUGUESE -> Locale("pt")
    NovaAppLanguage.ITALIAN -> Locale.ITALIAN
    NovaAppLanguage.GERMAN -> Locale.GERMAN
    NovaAppLanguage.CHINESE -> Locale.SIMPLIFIED_CHINESE
    NovaAppLanguage.TURKISH -> Locale("tr")
    NovaAppLanguage.UKRAINIAN -> Locale("uk")
    NovaAppLanguage.POLISH -> Locale("pl")
    NovaAppLanguage.HINDI -> Locale("hi")
    NovaAppLanguage.KAZAKH -> Locale("kk")
    NovaAppLanguage.UZBEK -> Locale("uz")
    NovaAppLanguage.INDONESIAN -> Locale("id")
  }

  fun perfSummaryBadge(config: NovaPerfConfig, language: NovaAppLanguage): String {
    if (language == NovaAppLanguage.RUSSIAN) return config.summaryBadgeRu
    val modeName = when {
      config.isUltraLowEnd -> tr(language, "Ультра-Лайт")
      config.isEcoMode -> tr(language, "Эко")
      config.activeMode == NovaPerfMode.TURBO ||
        (config.activeMode == NovaPerfMode.AUTO && config.detectedTier == SocTier.PERFORMANCE) -> tr(language, "Турбо")
      else -> tr(language, "Баланс")
    }
    val threadsWord = tr(language, "поток.")
    return when {
      config.isUltraLowEnd || config.isEcoMode ->
        "${config.detectedChipLabel} • $modeName • RGB565 • ${config.cryptoParallelism} $threadsWord"
      config.activeMode == NovaPerfMode.TURBO ||
        (config.activeMode == NovaPerfMode.AUTO && config.detectedTier == SocTier.PERFORMANCE) ->
        "${config.detectedChipLabel} • $modeName • ${config.videoNoteFrameRate}fps • ${config.cryptoParallelism} $threadsWord"
      else -> "${config.detectedChipLabel} • $modeName • E2EE LruCache"
    }
  }
}

@Composable
@ReadOnlyComposable
fun novaStr(ru: String): String =
  NovaExtendedL10n.tr(LocalNovaAppLanguage.current, ru)

@Composable
@ReadOnlyComposable
fun novaFmt(ruTemplate: String, vararg args: Any?): String =
  NovaExtendedL10n.fmt(LocalNovaAppLanguage.current, ruTemplate, *args)
