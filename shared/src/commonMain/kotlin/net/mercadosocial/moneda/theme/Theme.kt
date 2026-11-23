package net.mercadosocial.moneda.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * The legacy app's colours as a Material scheme. **Light only** (spec `visual-style`, "Light theme only"): the legacy
 * app had no dark theme, so the system's dark mode is ignored; a dark version is a later decision.
 */
internal val MesLightColors = lightColorScheme(
    primary = MesColors.Purple,
    onPrimary = Color.White,
    primaryContainer = MesColors.PurpleExtraLight,
    onPrimaryContainer = MesColors.PurpleDark,
    secondary = MesColors.Green,
    onSecondary = Color.Black,
    secondaryContainer = MesColors.GreenExtraLight,
    onSecondaryContainer = Color.Black,
    tertiary = MesColors.OrangeMes,
    onTertiary = Color.Black,
    background = MesColors.GreyInfo,
    onBackground = Color.Black,
    surface = MesColors.GreyInfo,
    onSurface = Color.Black,
    surfaceVariant = MesColors.PurpleExtraLight,
    onSurfaceVariant = MesColors.GreyReadable,
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color.White,
    outline = MesColors.Grey,
    outlineVariant = MesColors.Separator,
    error = MesColors.RedDark,
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MesLightColors,
        typography = appTypography(),
        content = content,
    )
}
