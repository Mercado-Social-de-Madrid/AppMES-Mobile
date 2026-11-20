package net.mercadosocial.moneda.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.league_gothic
import org.jetbrains.compose.resources.Font

/** League Gothic for titles, as the legacy app's toolbar and headers; system font for body text. */
@Composable
fun appTypography(): Typography {
    val leagueGothic = FontFamily(Font(Res.font.league_gothic))
    val base = Typography()
    return base.copy(
        headlineSmall = base.headlineSmall.copy(fontFamily = leagueGothic, fontSize = 28.sp),
        titleLarge = base.titleLarge.copy(fontFamily = leagueGothic, fontSize = 26.sp),
    )
}
