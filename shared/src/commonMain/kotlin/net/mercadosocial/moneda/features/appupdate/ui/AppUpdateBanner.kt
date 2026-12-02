package net.mercadosocial.moneda.features.appupdate.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.close_new_version_notice
import mes_mobile_app.shared.generated.resources.new_version_available
import mes_mobile_app.shared.generated.resources.restart_app
import mes_mobile_app.shared.generated.resources.update_app
import mes_mobile_app.shared.generated.resources.update_downloaded
import net.mercadosocial.moneda.features.appupdate.domain.AppUpdateBanner
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.theme.MesColors
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** The home screen's update banner (spec `app-update`); nothing when no update is available. */
@Composable
fun AppUpdateBanner(viewModel: AppUpdateViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.onResumed()                     // an interrupted immediate update is shown again (Android)
        onPauseOrDispose { }
    }

    AppUpdateBannerContent(
        banner = state.banner,
        onUpdate = viewModel::onUpdate,
        onRestart = viewModel::onRestart,
        onClose = viewModel::onClose,
    )
}

/**
 * The legacy `SimpleAppUpdateView` (`view_update_app`; doc 09): the purple `TextBase` message on `GreenLight` taking
 * the free width, the bold caps action in black and the black close icon. Both actions are 48 dp targets; the row
 * keeps the legacy 50 dp height (1 dp around them, the message's 10 dp kept by its own padding) and is announced
 * politely when it appears.
 */
@Composable
fun AppUpdateBannerContent(
    banner: AppUpdateBanner,
    onUpdate: () -> Unit,
    onRestart: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (message: StringResource, action: StringResource, onAction: () -> Unit) = when (banner) {
        AppUpdateBanner.Hidden -> return
        is AppUpdateBanner.Available -> Triple(Res.string.new_version_available, Res.string.update_app, onUpdate)
        AppUpdateBanner.Downloaded -> Triple(Res.string.update_downloaded, Res.string.restart_app, onRestart)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(MesColors.GreenLight)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(start = 5.dp, top = 1.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(message),
            style = MaterialTheme.typography.bodyMedium,
            color = MesColors.Purple,
            modifier = Modifier.weight(1f).padding(vertical = 9.dp),
        )
        TextButton(
            onClick = onAction,
            contentPadding = PaddingValues(horizontal = 5.dp),
            colors = ButtonDefaults.textButtonColors(contentColor = Color.Black),
        ) {
            Text(
                text = stringResource(action).uppercase(),
                fontFamily = FontFamily.Default,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        // Legacy: 5 dp button padding + 15 dp margin + 3 dp icon padding from the text's end to the icon (23 dp).
        Spacer(Modifier.width(6.dp))
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(Res.string.close_new_version_notice),
                tint = Color.Black,
            )
        }
    }
}

@Preview
@Composable
private fun AppUpdateBannerPreview() {
    AppTheme { AppUpdateBannerContent(AppUpdateBanner.Available("1010"), onUpdate = {}, onRestart = {}, onClose = {}) }
}

@Preview
@Composable
private fun AppUpdateBannerDownloadedPreview() {
    AppTheme { AppUpdateBannerContent(AppUpdateBanner.Downloaded, onUpdate = {}, onRestart = {}, onClose = {}) }
}
