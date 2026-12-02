package net.mercadosocial.moneda.features.push.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.RequestCanceledException
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import dev.icerock.moko.permissions.notifications.REMOTE_NOTIFICATION
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.accept
import mes_mobile_app.shared.generated.resources.cancel
import mes_mobile_app.shared.generated.resources.notifications_permission
import mes_mobile_app.shared.generated.resources.notifications_permission_rationale_msg
import net.mercadosocial.moneda.shared.ui.legacy.MesAlertDialog
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Asks for the notification permission when the screen that hosts it opens (U17, design D8; the Entities tab):
 * the decision is [NotificationPermissionViewModel]'s. Draws nothing but the explanation dialog when needed.
 */
@Composable
fun NotificationPermissionPrompt(viewModel: NotificationPermissionViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()

    val permissionsFactory = rememberPermissionsControllerFactory()
    val permissions = remember(permissionsFactory) { permissionsFactory.createPermissionsController() }
    BindEffect(permissions)
    val scope = rememberCoroutineScope()
    LaunchedEffect(permissions) { viewModel.onPermissionState(permissions.notificationPermission()) }
    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            // Outside this effect, which restarts when the action is cleared. The answer changes nothing here.
            NotificationPermissionViewModel.UiAction.RequestNotificationPermission ->
                scope.launch { permissions.requestNotifications() }
            NotificationPermissionViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone(handled)
    }

    if (state.rationale) {
        NotificationRationaleDialog(onAccept = viewModel::onRationaleAccepted, onCancel = viewModel::onRationaleCancelled)
    }
}

/** The legacy explanation before asking again (`NoveltiesFragment`'s Dexter rationale). */
@Composable
fun NotificationRationaleDialog(onAccept: () -> Unit, onCancel: () -> Unit) {
    MesAlertDialog(
        onDismissRequest = onCancel,
        title = stringResource(Res.string.notifications_permission),
        confirmText = stringResource(Res.string.accept),
        onConfirm = onAccept,
        dismissText = stringResource(Res.string.cancel),
    ) {
        Text(stringResource(Res.string.notifications_permission_rationale_msg), style = MaterialTheme.typography.bodyMedium)
    }
}

/** Android's `NotGranted` (never asked, or refused for good) is "ask": a refusal for good then fails at once (doc 05). */
private suspend fun PermissionsController.notificationPermission(): NotificationPermission =
    when (getPermissionState(Permission.REMOTE_NOTIFICATION)) {
        PermissionState.Granted -> NotificationPermission.Granted
        PermissionState.NotDetermined, PermissionState.NotGranted -> NotificationPermission.NotDetermined
        PermissionState.Denied -> NotificationPermission.Denied
        PermissionState.DeniedAlways -> NotificationPermission.DeniedAlways
    }

private suspend fun PermissionsController.requestNotifications() {
    try {
        providePermission(Permission.REMOTE_NOTIFICATION)
    } catch (e: DeniedException) {                 // also DeniedAlwaysException
    } catch (e: RequestCanceledException) {
    }
}
