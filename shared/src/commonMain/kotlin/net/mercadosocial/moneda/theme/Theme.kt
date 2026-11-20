package net.mercadosocial.moneda.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Purple,
    onPrimary = Color.White,
    primaryContainer = PurpleExtraLight,
    onPrimaryContainer = PurpleDark,
    secondary = Green,
    onSecondary = Color.White,
    secondaryContainer = GreenExtraLight,
    tertiary = OrangeMes,
)

private val DarkColors = darkColorScheme(
    primary = PurpleLight,
    onPrimary = PurpleDark,
    primaryContainer = PurpleDark,
    onPrimaryContainer = PurpleExtraLight,
    secondary = GreenLight,
    tertiary = OrangeMes,
)

@Composable
fun AppTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = appTypography(),
        content = content,
    )
}
