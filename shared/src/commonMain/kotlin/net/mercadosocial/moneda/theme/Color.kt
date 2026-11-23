package net.mercadosocial.moneda.theme

import androidx.compose.ui.graphics.Color

/**
 * The legacy MES palette (`MES_Android/app/src/main/res/values/colors.xml`), by its legacy names. The `*Readable`
 * colours are the recorded contrast fixes (design D9 of `ui-legacy-parity`, `docs/architecture/09-legacy-ui.md`).
 */
object MesColors {
    val Purple = Color(0xFF5A366C)              // colorAccent, toolbar
    val PurpleDark = Color(0xFF4D2F5C)          // colorPrimaryDark, status bar
    val PurpleLight = Color(0xFFB7A0BF)
    val PurpleExtraLight = Color(0xFFE4DCE6)    // selected news row
    val PurpleLightDesign = Color(0xFF864EA3)   // legacy unselected bottom-bar label (3.69:1 on GreenLight)
    val Green = Color(0xFFB6B10A)               // colorPrimary, green pill button
    val GreenDark = Color(0xFF989409)
    val GreenLight = Color(0xFFDAD40C)          // bottom bar, gradient end
    val GreenExtraLight = Color(0xFFF7FFC7)     // gradient start
    val OrangeMes = Color(0xFFFF841D)           // drawer header, contact circles, logo ring
    val OrangeMesDark = Color(0xFFE8791E)
    val Grey = Color(0xFF807F7F)                // legacy secondary text (3.72:1 on GreyInfo)
    val GreyDisabled = Color(0x7DABABAB)
    val GreyUnselected = Color(0xFF999999)      // unselected node blob
    val GreyInfo = Color(0xFFF8F7F2)            // content background
    val GreyToast = Color(0xFF912991)           // legacy neutral message
    val TransBlackEntities = Color(0xCC000000)  // band over entity photos
    val BlackSemitransp = Color(0x60000000)     // gallery arrows
    val Yellow = Color(0xFFF7E32F)
    val Red = Color(0xFFFF0000)
    val RedDark = Color(0xFFD10000)
    val Separator = Color(0xFFCACACA)

    // Contrast fixes (design D9): the smallest change from the legacy colour that reaches 4.5:1.
    val TabUnselectedReadable = Color(0xFF74428E)   // was PurpleLightDesign: 4.60:1 on GreenLight
    val GreyReadable = Color(0xFF6F6E6E)            // was Grey: 4.74:1 on GreyInfo
    val OnOrangeReadable = PurpleDark               // header text, was white (2.45:1): 4.57:1 on OrangeMes

    // Legacy "Toasty" message backgrounds.
    val ToastSuccess = Color(0xFF2E7D32)       // Toasty's #388E3C gave white text 4.12:1 (design D9): 5.13:1
    val ToastError = Color(0xFFD32F2F)
}
