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

fun novaDisplayFontFamilyFor(appFont: NovaAppFont): FontFamily = when (appFont) {
  NovaAppFont.DEFAULT -> SpaceGroteskFamily
  NovaAppFont.RUBIK -> RubikFamily
  NovaAppFont.MONTSERRAT -> MontserratFamily
  NovaAppFont.COMFORTAA -> ComfortaaFamily
  NovaAppFont.PLAYFAIR -> PlayfairDisplayFamily
  NovaAppFont.CAVEAT -> CaveatFamily
  NovaAppFont.MONO -> JetBrainsMonoFamily
}

fun novaBodyFontFamilyFor(appFont: NovaAppFont): FontFamily = when (appFont) {
  NovaAppFont.DEFAULT -> PlusJakartaSansFamily
  NovaAppFont.RUBIK -> RubikFamily
  NovaAppFont.MONTSERRAT -> MontserratFamily
  NovaAppFont.COMFORTAA -> ComfortaaFamily
  NovaAppFont.PLAYFAIR -> PlayfairDisplayFamily
  NovaAppFont.CAVEAT -> CaveatFamily
  NovaAppFont.MONO -> JetBrainsMonoFamily
}

fun buildNovaTypography(appFont: NovaAppFont = NovaAppFont.DEFAULT): Typography {
  val displayFamily = novaDisplayFontFamilyFor(appFont)
  val bodyFamily = novaBodyFontFamilyFor(appFont)
  val boostFloat = when (appFont) {
    NovaAppFont.CAVEAT -> 2f
    NovaAppFont.MONO -> -0.5f
    else -> 0f
  }
  val smallBoostFloat = if (appFont == NovaAppFont.CAVEAT) 1f else 0f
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
