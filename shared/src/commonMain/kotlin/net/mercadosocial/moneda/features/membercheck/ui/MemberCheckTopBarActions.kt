package net.mercadosocial.moneda.features.membercheck.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.enter_member_id
import mes_mobile_app.shared.generated.resources.ic_toolbar_check
import mes_mobile_app.shared.generated.resources.ic_toolbar_scan_qr
import mes_mobile_app.shared.generated.resources.mes_check_member
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/**
 * The member card tab's toolbar for an entity (legacy `menu/member_card.xml`): scan a member's QR code, type a member
 * id. Described as "Comprobar socia" and "Introduce número de socia" instead of the legacy "Buscar" / "Comprobar",
 * which did not say what they do (design D5, doc 09).
 */
@Composable
fun MemberCheckTopBarActions(onScanClick: () -> Unit, onMemberIdClick: () -> Unit) {
    IconButton(onClick = onScanClick) {
        // Legacy `mipmap-xhdpi/ic_scan_qr` (128 px = 64 dp), drawn at the action menu's 32 dp maximum.
        Icon(painterResource(Res.drawable.ic_toolbar_scan_qr), contentDescription = stringResource(Res.string.mes_check_member), modifier = Modifier.size(32.dp))
    }
    IconButton(onClick = onMemberIdClick) {
        Icon(painterResource(Res.drawable.ic_toolbar_check), contentDescription = stringResource(Res.string.enter_member_id), modifier = Modifier.size(24.dp))
    }
}
