package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.model.LocalNovaAppLanguage
import com.example.data.model.LocalNovaStrings
import com.example.data.model.MessengerAccentPalette
import com.example.data.model.NovaAppFont
import com.example.data.model.NovaAppLanguage
import com.example.data.model.NovaUiLocalization
import com.example.data.model.ThemeMode

private val NovaDarkColorScheme = darkColorScheme(
  primary = TelegramSkyLight,
  onPrimary = Color.White,
  primaryContainer = DarkPrimaryContainer,
  onPrimaryContainer = Color(0xFFDCEEFF),
  secondary = TelegramSky,
  onSecondary = Color(0xFF042235),
  secondaryContainer = DarkSecondaryContainer,
  onSecondaryContainer = Color(0xFFCFEFFF),
  tertiary = LuminousViolet,
  background = DarkBackground,
  onBackground = DarkOnSurface,
  surface = DarkSurface,
  onSurface = DarkOnSurface,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkOnSurfaceMuted,
  surfaceContainerLow = DarkSurface,
  surfaceContainer = DarkSurfaceVariant,
  surfaceContainerHigh = DarkSurfaceElevated,
  surfaceContainerHighest = DarkSurfaceHighest,
  outline = DarkOutline,
  error = StatusDndColor,
  onError = Color.White,
)

private val NovaLightColorScheme = lightColorScheme(
  primary = VkBlue,
  onPrimary = Color.White,
  primaryContainer = LightPrimaryContainer,
  onPrimaryContainer = LightPrimaryContainerText,
  secondary = TelegramSky,
  onSecondary = Color.White,
  secondaryContainer = LightSecondaryContainer,
  onSecondaryContainer = LightSecondaryContainerText,
  tertiary = LuminousViolet,
  background = LightBackground,
  onBackground = LightOnSurface,
  surface = LightSurface,
  onSurface = LightOnSurface,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightOnSurfaceMuted,
  surfaceContainerLow = LightSurfaceLow,
  surfaceContainer = LightSurfaceVariant,
  surfaceContainerHigh = LightSurfaceHigh,
  surfaceContainerHighest = LightSurfaceHighest,
  outline = LightOutline,
  error = StatusDndColor,
  onError = Color.White,
)

val NovaShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp),
)

@Composable
private fun animateThemeColor(target: Color): Color {
  val animated by animateColorAsState(
    targetValue = target,
    animationSpec = tween(durationMillis = 260),
    label = "theme_color",
  )
  return animated
}

@Composable
private fun rememberAnimatedColorScheme(target: ColorScheme): ColorScheme =
  target.copy(
    primary = animateThemeColor(target.primary),
    onPrimary = animateThemeColor(target.onPrimary),
    primaryContainer = animateThemeColor(target.primaryContainer),
    onPrimaryContainer = animateThemeColor(target.onPrimaryContainer),
    secondary = animateThemeColor(target.secondary),
    onSecondary = animateThemeColor(target.onSecondary),
    secondaryContainer = animateThemeColor(target.secondaryContainer),
    onSecondaryContainer = animateThemeColor(target.onSecondaryContainer),
    background = animateThemeColor(target.background),
    onBackground = animateThemeColor(target.onBackground),
    surface = animateThemeColor(target.surface),
    onSurface = animateThemeColor(target.onSurface),
    surfaceVariant = animateThemeColor(target.surfaceVariant),
    onSurfaceVariant = animateThemeColor(target.onSurfaceVariant),
    surfaceContainerLow = animateThemeColor(target.surfaceContainerLow),
    surfaceContainer = animateThemeColor(target.surfaceContainer),
    surfaceContainerHigh = animateThemeColor(target.surfaceContainerHigh),
    surfaceContainerHighest = animateThemeColor(target.surfaceContainerHighest),
    outline = animateThemeColor(target.outline),
  )

@Composable
fun NovaTheme(
  themeMode: ThemeMode = ThemeMode.SYSTEM,
  messengerAccent: MessengerAccentPalette = MessengerAccentPalette.CYBER_CYAN,
  appFont: NovaAppFont = NovaAppFont.DEFAULT,
  appLanguage: NovaAppLanguage = NovaAppLanguage.RUSSIAN,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val isDark = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }

  val baseScheme = when {
    dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
      val context = LocalContext.current
      if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    isDark -> NovaDarkColorScheme
    else -> NovaLightColorScheme
  }

  val targetScheme = if (dynamicColor || messengerAccent == MessengerAccentPalette.CYBER_CYAN) {
    baseScheme
  } else {
    val accentPrimary = Color(if (isDark) messengerAccent.primaryDarkHex else messengerAccent.primaryLightHex)
    val accentSecondary = Color(if (isDark) messengerAccent.secondaryDarkHex else messengerAccent.secondaryLightHex)
    val accentContainer = Color(if (isDark) messengerAccent.containerDarkHex else messengerAccent.containerLightHex)
    baseScheme.copy(
      primary = accentPrimary,
      onPrimary = if (isDark && messengerAccent == MessengerAccentPalette.AMBER_SOLAR) Color(0xFF1F1300) else Color.White,
      primaryContainer = accentContainer,
      onPrimaryContainer = if (isDark) Color(0xFFF8FAFC) else accentPrimary,
      secondary = accentSecondary,
      secondaryContainer = accentContainer.copy(alpha = 0.85f),
      onSecondaryContainer = if (isDark) Color(0xFFF1F5F9) else accentSecondary,
    )
  }

  val localizedStrings = remember(appLanguage) { NovaUiLocalization.forLanguage(appLanguage) }

  CompositionLocalProvider(
    LocalNovaAppLanguage provides appLanguage,
    LocalNovaStrings provides localizedStrings,
  ) {
    MaterialTheme(
      colorScheme = rememberAnimatedColorScheme(targetScheme),
      typography = rememberNovaTypography(appFont),
      shapes = NovaShapes,
      content = content,
    )
  }
}

