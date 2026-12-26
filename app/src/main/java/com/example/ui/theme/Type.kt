package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.NovaAppFont

val SpaceGroteskFamily = FontFamily(
  Font(R.font.space_grotesk, FontWeight.Normal),
  Font(R.font.space_grotesk, FontWeight.Medium),
  Font(R.font.space_grotesk, FontWeight.SemiBold),
  Font(R.font.space_grotesk, FontWeight.Bold),
)

val PlusJakartaSansFamily = FontFamily(
  Font(R.font.plus_jakarta_sans, FontWeight.Normal),
  Font(R.font.plus_jakarta_sans, FontWeight.Medium),
  Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
  Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val JetBrainsMonoFamily = FontFamily(
  Font(R.font.jetbrains_mono, FontWeight.Normal),
  Font(R.font.jetbrains_mono, FontWeight.Medium),
)

val RubikFamily = FontFamily(
  Font(R.font.rubik, FontWeight.Normal),
  Font(R.font.rubik, FontWeight.Medium),
  Font(R.font.rubik, FontWeight.SemiBold),
  Font(R.font.rubik, FontWeight.Bold),
)

val MontserratFamily = FontFamily(
  Font(R.font.montserrat, FontWeight.Normal),
  Font(R.font.montserrat, FontWeight.Medium),
  Font(R.font.montserrat, FontWeight.SemiBold),
  Font(R.font.montserrat, FontWeight.Bold),
)

val ComfortaaFamily = FontFamily(
  Font(R.font.comfortaa, FontWeight.Normal),
  Font(R.font.comfortaa, FontWeight.Medium),
  Font(R.font.comfortaa, FontWeight.SemiBold),
  Font(R.font.comfortaa, FontWeight.Bold),
)

val PlayfairDisplayFamily = FontFamily(
  Font(R.font.playfair_display, FontWeight.Normal),
  Font(R.font.playfair_display, FontWeight.Medium),
  Font(R.font.playfair_display, FontWeight.SemiBold),
  Font(R.font.playfair_display, FontWeight.Bold),
)

val CaveatFamily = FontFamily(
  Font(R.font.caveat, FontWeight.Normal),
  Font(R.font.caveat, FontWeight.Medium),
  Font(R.font.caveat, FontWeight.SemiBold),
  Font(R.font.caveat, FontWeight.Bold),
)

val InterFamily = FontFamily(
  Font(R.font.inter, FontWeight.Normal),
  Font(R.font.inter, FontWeight.Medium),
  Font(R.font.inter, FontWeight.SemiBold),
  Font(R.font.inter, FontWeight.Bold),
)

val ManropeFamily = FontFamily(
  Font(R.font.manrope, FontWeight.Normal),
  Font(R.font.manrope, FontWeight.Medium),
  Font(R.font.manrope, FontWeight.SemiBold),
  Font(R.font.manrope, FontWeight.Bold),
)

val NunitoFamily = FontFamily(
  Font(R.font.nunito, FontWeight.Normal),
  Font(R.font.nunito, FontWeight.Medium),
  Font(R.font.nunito, FontWeight.SemiBold),
  Font(R.font.nunito, FontWeight.Bold),
)

val RobotoSlabFamily = FontFamily(
  Font(R.font.roboto_slab, FontWeight.Normal),
  Font(R.font.roboto_slab, FontWeight.Medium),
  Font(R.font.roboto_slab, FontWeight.SemiBold),
  Font(R.font.roboto_slab, FontWeight.Bold),
)

val LoraFamily = FontFamily(
  Font(R.font.lora, FontWeight.Normal),
  Font(R.font.lora, FontWeight.Medium),
  Font(R.font.lora, FontWeight.SemiBold),
  Font(R.font.lora, FontWeight.Bold),
)

val FiraCodeFamily = FontFamily(
  Font(R.font.fira_code, FontWeight.Normal),
  Font(R.font.fira_code, FontWeight.Medium),
  Font(R.font.fira_code, FontWeight.SemiBold),
  Font(R.font.fira_code, FontWeight.Bold),
)

val OswaldFamily = FontFamily(
  Font(R.font.oswald, FontWeight.Normal),
  Font(R.font.oswald, FontWeight.Medium),
  Font(R.font.oswald, FontWeight.SemiBold),
  Font(R.font.oswald, FontWeight.Bold),
)

val BadScriptFamily = FontFamily(
  Font(R.font.bad_script, FontWeight.Normal),
  Font(R.font.bad_script, FontWeight.Medium),
)

fun novaDisplayFontFamilyFor(appFont: NovaAppFont): FontFamily = when (appFont) {
  NovaAppFont.DEFAULT -> SpaceGroteskFamily
  NovaAppFont.SYSTEM -> FontFamily.Default
  NovaAppFont.MONO -> FontFamily.Monospace
  NovaAppFont.SERIF -> FontFamily.Serif
  NovaAppFont.INTER -> InterFamily
  NovaAppFont.MANROPE -> ManropeFamily
  NovaAppFont.NUNITO -> NunitoFamily
  NovaAppFont.RUBIK -> RubikFamily
  NovaAppFont.MONTSERRAT -> MontserratFamily
  NovaAppFont.COMFORTAA -> ComfortaaFamily
  NovaAppFont.ROBOTO_SLAB -> RobotoSlabFamily
  NovaAppFont.LORA -> LoraFamily
  NovaAppFont.PLAYFAIR -> PlayfairDisplayFamily
  NovaAppFont.FIRA_CODE -> FiraCodeFamily
  NovaAppFont.OSWALD -> OswaldFamily
  NovaAppFont.CAVEAT -> CaveatFamily
  NovaAppFont.BAD_SCRIPT -> BadScriptFamily
}

fun novaBodyFontFamilyFor(appFont: NovaAppFont): FontFamily = when (appFont) {
  NovaAppFont.DEFAULT -> PlusJakartaSansFamily
  NovaAppFont.SYSTEM -> FontFamily.Default
  NovaAppFont.MONO -> FontFamily.Monospace
  NovaAppFont.SERIF -> FontFamily.Serif
  NovaAppFont.INTER -> InterFamily
  NovaAppFont.MANROPE -> ManropeFamily
  NovaAppFont.NUNITO -> NunitoFamily
  NovaAppFont.RUBIK -> RubikFamily
  NovaAppFont.MONTSERRAT -> MontserratFamily
  NovaAppFont.COMFORTAA -> ComfortaaFamily
  NovaAppFont.ROBOTO_SLAB -> RobotoSlabFamily
  NovaAppFont.LORA -> LoraFamily
  NovaAppFont.PLAYFAIR -> PlayfairDisplayFamily
  NovaAppFont.FIRA_CODE -> FiraCodeFamily
  NovaAppFont.OSWALD -> OswaldFamily
  NovaAppFont.CAVEAT -> CaveatFamily
  NovaAppFont.BAD_SCRIPT -> BadScriptFamily
}

fun buildNovaTypography(appFont: NovaAppFont = NovaAppFont.DEFAULT): Typography {
  val displayFamily = novaDisplayFontFamilyFor(appFont)
  val bodyFamily = novaBodyFontFamilyFor(appFont)
  val boostFloat = when (appFont) {
    NovaAppFont.CAVEAT, NovaAppFont.BAD_SCRIPT -> 1.5f
    NovaAppFont.MONO, NovaAppFont.FIRA_CODE -> -0.5f
    else -> 0f
  }
  val smallBoostFloat = if (appFont == NovaAppFont.CAVEAT || appFont == NovaAppFont.BAD_SCRIPT) 1f else 0f
  return Typography(
    displaySmall = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (32f + boostFloat).sp,
      lineHeight = (38f + boostFloat).sp,
      letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.Bold,
      fontSize = (24f + boostFloat).sp,
      lineHeight = (30f + boostFloat).sp,
      letterSpacing = (-0.25).sp,
    ),
    headlineSmall = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (20f + boostFloat).sp,
      lineHeight = (26f + boostFloat).sp,
    ),
    titleLarge = TextStyle(
      fontFamily = displayFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (18f + boostFloat).sp,
      lineHeight = (24f + boostFloat).sp,
    ),
    titleMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = (16f + boostFloat).sp,
      lineHeight = (22f + boostFloat).sp,
    ),
    titleSmall = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Medium,
      fontSize = (14f + boostFloat).sp,
      lineHeight = (20f + boostFloat).sp,
    ),
    bodyLarge = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (15f + boostFloat).sp,
      lineHeight = (22f + boostFloat).sp,
    ),
    bodyMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (14f + boostFloat).sp,
      lineHeight = (20f + boostFloat).sp,
    ),
    bodySmall = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Normal,
      fontSize = (12f + smallBoostFloat).sp,
      lineHeight = (16f + smallBoostFloat).sp,
    ),
    labelLarge = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.SemiBold,
      fontSize = 14.sp,
      lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
      fontFamily = bodyFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 12.sp,
      lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
      fontFamily = if (appFont == NovaAppFont.DEFAULT) JetBrainsMonoFamily else bodyFamily,
      fontWeight = FontWeight.Medium,
      fontSize = 11.sp,
      lineHeight = 14.sp,
    ),
  )
}

val NovaTypography = buildNovaTypography(NovaAppFont.DEFAULT)

@Composable
fun rememberNovaTypography(appFont: NovaAppFont): Typography =
  remember(appFont) { buildNovaTypography(appFont) }
