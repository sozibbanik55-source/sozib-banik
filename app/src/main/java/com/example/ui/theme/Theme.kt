package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val VibrantColorScheme = lightColorScheme(
    primary = IndigoPrimary,
    primaryContainer = IndigoLight,
    onPrimary = White,
    secondary = EmeraldSecondary,
    secondaryContainer = EmeraldLight,
    onSecondary = White,
    tertiary = AmberTertiary,
    tertiaryContainer = AmberLight,
    onTertiary = Zinc900,
    background = ZincBackground,
    onBackground = Zinc900,
    surface = WhiteSurface,
    onSurface = Zinc900,
    surfaceVariant = ZincSurfaceVariant,
    onSurfaceVariant = Zinc500
)

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = false,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val colorScheme = VibrantColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
