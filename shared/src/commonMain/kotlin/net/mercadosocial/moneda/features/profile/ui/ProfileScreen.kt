package net.mercadosocial.moneda.features.profile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import co.touchlab.kermit.Logger
import coil3.compose.AsyncImage
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.PermissionState
import dev.icerock.moko.permissions.PermissionsController
import dev.icerock.moko.permissions.RequestCanceledException
import dev.icerock.moko.permissions.camera.CAMERA
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.cacheDir
import io.github.vinceglb.filekit.div
import io.github.vinceglb.filekit.delete
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberCameraPickerLauncher
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.readBytes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.account
import mes_mobile_app.shared.generated.resources.cancel
import mes_mobile_app.shared.generated.resources.change_image
import mes_mobile_app.shared.generated.resources.choose_from_gallery
import mes_mobile_app.shared.generated.resources.consumer
import mes_mobile_app.shared.generated.resources.delete_account
import mes_mobile_app.shared.generated.resources.delete_account_info
import mes_mobile_app.shared.generated.resources.entity
import mes_mobile_app.shared.generated.resources.go_ahead
import mes_mobile_app.shared.generated.resources.guest_account_info_format
import mes_mobile_app.shared.generated.resources.img_drawer_avatar
import mes_mobile_app.shared.generated.resources.leave_request
import mes_mobile_app.shared.generated.resources.logout
import mes_mobile_app.shared.generated.resources.market
import mes_mobile_app.shared.generated.resources.member_id_x
import mes_mobile_app.shared.generated.resources.need_access_camera_profile_photo
import mes_mobile_app.shared.generated.resources.open_email
import mes_mobile_app.shared.generated.resources.profile_image
import mes_mobile_app.shared.generated.resources.take_photo
import mes_mobile_app.shared.generated.resources.type
import mes_mobile_app.shared.generated.resources.uploading_image
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.Dialog
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.MemberType
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.Profile
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.UiAction
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.UiState
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.shared.ui.legacy.MesAlertDialog
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import net.mercadosocial.moneda.shared.ui.legacy.MesOutlinedButton
import net.mercadosocial.moneda.shared.ui.legacy.MesProgress
import net.mercadosocial.moneda.shared.ui.legacy.greenGradientBackground
import net.mercadosocial.moneda.shared.ui.legacy.showMesSnackbar
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.theme.MesColors
import net.mercadosocial.moneda.util.formatDate
import net.mercadosocial.moneda.util.mailtoUri
import net.mercadosocial.moneda.util.tryOpenUri
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

const val PROFILE_IMAGE_TAG = "profile_image"
const val PROFILE_UPLOADING_TAG = "profile_uploading"

/** The camera's photo in the app's cache, until it is read. */
private const val CAMERA_PHOTO_FILE = "profile-camera-photo.jpg"

/** What the user can do on the profile; the permission is read by the screen and passed in (design D5). */
data class ProfileActions(
    val onChangeImageClick: () -> Unit = {},
    val onTakePhotoClick: () -> Unit = {},
    val onPickFromGalleryClick: () -> Unit = {},
    val onRationaleAccepted: () -> Unit = {},
    val onRationaleCancelled: () -> Unit = {},
    val onLogoutClick: () -> Unit = {},
    val onDeleteAccountClick: () -> Unit = {},
    val onOpenEmailClick: () -> Unit = {},
    val onDialogDismissed: () -> Unit = {},
)

/**
 * "Cuenta" (spec `profile`; legacy `ProfileActivity`). Runs the ViewModel's actions: the camera permission
 * (moko-permissions), the camera and gallery pickers (FileKit), the deletion e-mail and the close after a logout.
 */
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel = koinViewModel(),
    onBack: () -> Unit,
    onClose: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current

    val permissionsFactory = rememberPermissionsControllerFactory()
    val permissions = remember(permissionsFactory) { permissionsFactory.createPermissionsController() }
    BindEffect(permissions)

    // The camera writes into this cache file of ours (always the same, so photos never pile up), deleted once read:
    // FileKit hands the photo back as a FileProvider URI, which its `delete()` cannot remove.
    val cameraPhoto = remember { FileKit.cacheDir / CAMERA_PHOTO_FILE }

    // The picked file is read here (FileKit reads on IO).
    fun readImage(file: PlatformFile, deleteAfterwards: PlatformFile?) = scope.launch {
        try {
            viewModel.onImageChosen(file.readBytes())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.w(e) { "The chosen image could not be read" }
            viewModel.onImageNotRead()
        } finally {
            deleteAfterwards?.let { photo ->
                try {
                    photo.delete(mustExist = false)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Logger.w(e) { "The camera photo could not be deleted" }
                }
            }
        }
    }

    val camera = rememberCameraPickerLauncher(
        onError = { Logger.w(it) { "Camera failed" }; viewModel.onImageNotRead() },
        onResult = { file -> file?.let { readImage(it, deleteAfterwards = cameraPhoto) } },
    )
    val gallery = rememberFilePickerLauncher(
        type = FileKitType.Image,
        onError = { Logger.w(it) { "Photo picker failed" }; viewModel.onImageNotRead() },
        onResult = { file -> file?.let { readImage(it, deleteAfterwards = null) } },
    )

    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            UiAction.None -> return@LaunchedEffect
            UiAction.RequestCameraPermission -> scope.launch { viewModel.onCameraPermissionResult(permissions.requestCamera()) }
            UiAction.OpenCamera -> camera.launch(destinationFile = cameraPhoto)
            UiAction.OpenGallery -> gallery.launch()
            is UiAction.OpenDeletionMail -> {
                val uri = mailtoUri(
                    address = handled.address,
                    subject = getString(Res.string.leave_request),
                    body = handled.memberId?.let { getString(Res.string.member_id_x, it) },
                )
                if (!uriHandler.tryOpenUri(uri)) viewModel.onLinkNotOpened()
            }
            UiAction.Close -> onClose()
        }
        viewModel.onActionDone(handled)
    }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showMesSnackbar(text, message.kind)
            viewModel.onMessageShown(message.id)
        }
    }

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.account)) },
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { padding ->
        ProfileContent(
            state = state,
            actions = ProfileActions(
                onChangeImageClick = { scope.launch { viewModel.onChangeImageClick(permissions.cameraPermission()) } },
                onTakePhotoClick = viewModel::onTakePhotoClick,
                onPickFromGalleryClick = viewModel::onPickFromGalleryClick,
                onRationaleAccepted = viewModel::onRationaleAccepted,
                onRationaleCancelled = viewModel::onRationaleCancelled,
                onLogoutClick = viewModel::onLogoutClick,
                onDeleteAccountClick = viewModel::onDeleteAccountClick,
                onOpenEmailClick = viewModel::onOpenEmailClick,
                onDialogDismissed = viewModel::onDialogDismissed,
            ),
            modifier = Modifier.fillMaxSize().padding(padding),
        )
    }
}

/** moko's state as the ViewModel needs it: Android's `NotGranted` ("never asked" or "refused for good") is asked. */
private suspend fun PermissionsController.cameraPermission(): CameraPermission =
    when (getPermissionState(Permission.CAMERA)) {
        PermissionState.Granted -> CameraPermission.Granted
        PermissionState.NotDetermined, PermissionState.NotGranted -> CameraPermission.NotDetermined
        PermissionState.Denied -> CameraPermission.Denied
        PermissionState.DeniedAlways -> CameraPermission.DeniedAlways
    }

/** Asks for the camera; any refusal (now, for good, or the prompt cancelled) is "not granted". */
private suspend fun PermissionsController.requestCamera(): Boolean = try {
    providePermission(Permission.CAMERA)
    true
} catch (e: DeniedException) {                 // also DeniedAlwaysException
    false
} catch (e: RequestCanceledException) {
    false
}

/** Stateless: legacy `activity_profile.xml` (design D9) and the profile's dialogs. */
@Composable
fun ProfileContent(state: UiState, actions: ProfileActions, modifier: Modifier = Modifier) {
    // Nothing but the background until the account is read, and once it is gone (the screen is then left): no
    // buttons without their account (design D6).
    val profile = state.profile ?: return Box(modifier.greenGradientBackground())
    Column(
        modifier = modifier.greenGradientBackground().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ProfileHeader(profile, actions.onChangeImageClick)
        // The legacy empty row of two `XpansorHoriz` (20 dp margin), then each button's own margins.
        Spacer(Modifier.height(20.dp))
        MesOutlinedButton(
            text = stringResource(Res.string.logout),
            onClick = actions.onLogoutClick,
            minWidth = 70.dp,
            modifier = Modifier.padding(top = 20.dp, bottom = 15.dp),
        )
        MesButton(
            text = stringResource(Res.string.delete_account),
            onClick = actions.onDeleteAccountClick,
            minWidth = 70.dp,
            containerColor = MesColors.RedDark,
            modifier = Modifier.padding(top = 20.dp, bottom = 15.dp),
        )
    }
    ProfileDialogs(state, actions)
}

/** The grey band: the image and "Cambiar imagen" on the left, the name, type and market on the right, centred. */
@Composable
private fun ProfileHeader(profile: Profile, onChangeImageClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(MesColors.GreyInfo).padding(15.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val avatar = painterResource(Res.drawable.img_drawer_avatar)
            // Legacy `img_profile`: 110 dp, `CircleTransform`, `ic_avatar_2` (untinted) as placeholder and error.
            AsyncImage(
                model = profile.avatarUrl,
                contentDescription = stringResource(Res.string.profile_image),
                placeholder = avatar,
                error = avatar,
                fallback = avatar,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(110.dp).clip(CircleShape).testTag(PROFILE_IMAGE_TAG),
            )
            MesButton(
                text = stringResource(Res.string.change_image),
                onClick = onChangeImageClick,
                minWidth = 0.dp,
                modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
            )
        }
        // Each text is centred in the column (legacy `gravity="center"`), its lines start-aligned (a wrap_content view).
        Column(
            modifier = Modifier.padding(start = 15.dp).weight(1f, fill = false),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                profile.name,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.Black,
                modifier = Modifier.padding(bottom = 20.dp),
            )
            Label(stringResource(Res.string.type))
            Value(profile.type.text())
            Label(stringResource(Res.string.market), Modifier.padding(top = 10.dp))
            Value(profile.nodeName)
        }
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = Color.Black, modifier = modifier)
}

/** Legacy `TextBase.Purple`, bold, 3 dp below its label. */
@Composable
private fun Value(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Bold,
        color = MesColors.Purple,
        modifier = Modifier.padding(top = 3.dp),
    )
}

@Composable
private fun MemberType.text(): String = when (this) {
    MemberType.Consumer -> stringResource(Res.string.consumer)
    MemberType.Entity -> stringResource(Res.string.entity)
    is MemberType.Guest -> stringResource(Res.string.guest_account_info_format, formatDate(until))
}

@Composable
private fun ProfileDialogs(state: UiState, actions: ProfileActions) {
    when (state.dialog) {
        Dialog.None -> Unit
        // Instead of the legacy system chooser ("Cámara", "Fotos"): there is no common chooser across platforms (D4).
        Dialog.ImageSource -> MesAlertDialog(
            onDismissRequest = actions.onDialogDismissed,
            title = stringResource(Res.string.change_image),
            dismissText = stringResource(Res.string.cancel),
        ) {
            Column {
                SourceRow(stringResource(Res.string.take_photo), actions.onTakePhotoClick)
                SourceRow(stringResource(Res.string.choose_from_gallery), actions.onPickFromGalleryClick)
            }
        }
        Dialog.CameraRationale -> MesAlertDialog(
            onDismissRequest = actions.onDialogDismissed,
            confirmText = stringResource(Res.string.go_ahead),
            onConfirm = actions.onRationaleAccepted,
            dismissText = stringResource(Res.string.cancel),
            onDismiss = actions.onRationaleCancelled,
        ) {
            Text(stringResource(Res.string.need_access_camera_profile_photo), style = MaterialTheme.typography.bodyMedium)
        }
        Dialog.DeleteAccount -> MesAlertDialog(
            onDismissRequest = actions.onDialogDismissed,
            confirmText = stringResource(Res.string.open_email),
            onConfirm = actions.onOpenEmailClick,
            dismissText = stringResource(Res.string.cancel),
        ) {
            Text(stringResource(Res.string.delete_account_info), style = MaterialTheme.typography.bodyMedium)
        }
    }
    // Legacy `ProgressDialog` "Subiendo imagen...", here modal: neither back nor a tap outside closes it (D6).
    if (state.uploading) {
        MesAlertDialog(onDismissRequest = {}) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag(PROFILE_UPLOADING_TAG)) {
                MesProgress(size = 40.dp)
                Spacer(Modifier.width(20.dp))
                Text(stringResource(Res.string.uploading_image), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun SourceRow(text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = Color.Black)
    }
}

private val previewPerson = Profile(avatarUrl = null, name = "Ana Pérez García", type = MemberType.Consumer, nodeName = "Madrid")

@Preview
@Composable
private fun ProfilePersonPreview() {
    AppTheme { ProfileContent(UiState(profile = previewPerson), ProfileActions()) }
}

@Preview
@Composable
private fun ProfileEntityPreview() {
    AppTheme { ProfileContent(UiState(profile = previewPerson.copy(name = "La Colmena, S.Coop.", type = MemberType.Entity)), ProfileActions()) }
}

@Preview
@Composable
private fun ProfileGuestPreview() {
    AppTheme { ProfileContent(UiState(profile = previewPerson.copy(type = MemberType.Guest(LocalDate(2027, 1, 31)))), ProfileActions()) }
}

@Preview
@Composable
private fun ProfileUploadingPreview() {
    AppTheme { ProfileContent(UiState(profile = previewPerson, uploading = true), ProfileActions()) }
}

@Preview
@Composable
private fun ProfileImageSourcePreview() {
    AppTheme { ProfileContent(UiState(profile = previewPerson, dialog = Dialog.ImageSource), ProfileActions()) }
}

@Preview
@Composable
private fun ProfileRationalePreview() {
    AppTheme { ProfileContent(UiState(profile = previewPerson, dialog = Dialog.CameraRationale), ProfileActions()) }
}

@Preview
@Composable
private fun ProfileDeleteAccountPreview() {
    AppTheme { ProfileContent(UiState(profile = previewPerson, dialog = Dialog.DeleteAccount), ProfileActions()) }
}
