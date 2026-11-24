package net.mercadosocial.moneda.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.need_access_camera_scan_qr
import mes_mobile_app.shared.generated.resources.open_settings
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import org.jetbrains.compose.resources.stringResource
import org.publicvalue.multiplatform.qrcode.CameraPosition
import org.publicvalue.multiplatform.qrcode.CodeType
import org.publicvalue.multiplatform.qrcode.ScannerWithPermissions

/**
 * A camera QR scanner (inventory 7.5). The only file that knows EasyQRScan, so the library can be swapped behind
 * this signature. It asks for the camera permission when it opens; while refused it shows the legacy text and a
 * button to the app's system settings.
 *
 * @param onCode called for every code read; return true to stop scanning, false to keep going.
 */
@Composable
fun QrScanner(onCode: (String) -> Boolean, modifier: Modifier = Modifier) {
    ScannerWithPermissions(
        modifier = modifier,
        onScanned = onCode,
        types = listOf(CodeType.QR),
        cameraPosition = CameraPosition.BACK,
        enableTorch = false,
        permissionDeniedContent = { permission ->
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    stringResource(Res.string.need_access_camera_scan_qr),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Black,
                    textAlign = TextAlign.Center,
                )
                MesButton(
                    text = stringResource(Res.string.open_settings),
                    onClick = permission::goToSettings,
                    modifier = Modifier.padding(top = 20.dp),
                )
            }
        },
    )
}
