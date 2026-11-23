package net.mercadosocial.moneda.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.comfortaa_bold
import mes_mobile_app.shared.generated.resources.league_gothic
import mes_mobile_app.shared.generated.resources.sinkinsans_regular
import org.jetbrains.compose.resources.Font

/** The legacy fonts (`res/font`): SinkinSans for text, Comfortaa Bold for names and titles, League Gothic for the toolbar and buttons. */
object MesFonts {
    val sinkinSans: FontFamily @Composable get() = FontFamily(Font(Res.font.sinkinsans_regular))
    val comfortaa: FontFamily @Composable get() = FontFamily(Font(Res.font.comfortaa_bold, FontWeight.Bold))
    val leagueGothic: FontFamily @Composable get() = FontFamily(Font(Res.font.league_gothic))
}

/**
 * The legacy text styles (`styles_text.xml`, `dimens.xml`) as Material roles: `TextBase` is SinkinSans 13 sp with +5 dp
 * line spacing; `text_medium` 15 sp, `text_large` 17 sp, `text_extra_large` 20 sp; `TextTitle` League Gothic 32 sp;
 * `ButtonMes` League Gothic 24 sp.
 */
@Composable
fun appTypography(): Typography {
    val body = MesFonts.sinkinSans
    val gothic = MesFonts.leagueGothic
    // SinkinSans' natural line height is 1.0 em (hhea 810 / -190), so a legacy `TextBase` line is the font size plus
    // its 5 dp `lineSpacingExtra`. Android also pads the first and last lines to the glyph box (`includeFontPadding`),
    // so a legacy text block is never shorter than that: Compose's default trim would make each one about 5 dp
    // shorter, `Trim.None` keeps it within 3 dp (measured on Android 8.1, `ui-legacy-parity` task 6.3).
    val fullLine = LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.None)
    fun sinkin(size: Int, lineExtra: Int = 5) =
        TextStyle(fontFamily = body, fontSize = size.sp, lineHeight = (size + lineExtra).sp, lineHeightStyle = fullLine)
    return Typography(
        displaySmall = TextStyle(fontFamily = gothic, fontSize = 32.sp, lineHeight = 30.sp),
        headlineSmall = TextStyle(fontFamily = gothic, fontSize = 32.sp, lineHeight = 30.sp),     // TextTitle
        titleLarge = TextStyle(fontFamily = gothic, fontSize = 32.sp, lineHeight = 34.sp),        // toolbar title (TextTitle)
        titleMedium = sinkin(17),                                                                 // text_large
        titleSmall = sinkin(15).copy(fontWeight = FontWeight.Bold),                               // bold section titles
        bodyLarge = sinkin(15),                                                                   // text_medium
        bodyMedium = sinkin(13),                                                                  // TextBase
        bodySmall = sinkin(11),                                                                   // text_small
        // ButtonMes: 24 sp in a 32 dp line, as the legacy `TextView` with its font padding (52 dp pills).
        labelLarge = TextStyle(fontFamily = gothic, fontSize = 24.sp, lineHeight = 32.sp, lineHeightStyle = fullLine),
        labelMedium = sinkin(13, lineExtra = 0),
        labelSmall = sinkin(11, lineExtra = 0),
    )
}
