package net.mercadosocial.moneda.features.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.error_image
import mes_mobile_app.shared.generated.resources.error_no_connection
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.domain.Account
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.profile.domain.ChangeProfileImageUseCase
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage

/** The camera permission as the screen reads it (design D5); Android's "never asked or refused for good" is [NotDetermined]. */
enum class CameraPermission { Granted, NotDetermined, Denied, DeniedAlways }

/**
 * The member's own profile, "Cuenta" (spec `profile`; legacy `ProfileActivity` + `ProfilePresenter`). Built from the
 * stored account and the selected node, with no request; it follows both. The permission decisions live here so they
 * are tested (design D5); the screen only asks the system and reports back.
 */
class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val nodesRepository: NodesRepository,
    private val changeProfileImage: ChangeProfileImageUseCase,
) : ViewModel() {

    /** What "Tipo" shows (legacy `showPersonProfile` / `showEntityProfile`). */
    sealed interface MemberType {
        data object Consumer : MemberType
        data object Entity : MemberType
        /** A guest account with its expiry; a guest account without a date shows [Consumer]. */
        data class Guest(val until: LocalDate) : MemberType
    }

    data class Profile(
        val avatarUrl: String?,
        val name: String,
        val type: MemberType,
        val nodeName: String,
    )

    enum class Dialog {
        None,
        /** "Hacer una foto" / "Elegir de la galería" (design D4). */
        ImageSource,
        /** The legacy explanation before asking again for the camera permission. */
        CameraRationale,
        /** The legacy explanation before the deletion e-mail. */
        DeleteAccount,
    }

    data class UiState(
        /** Null while loading, and once logged out (the screen is then left). */
        val profile: Profile? = null,
        val dialog: Dialog = Dialog.None,
        /** "Subiendo imagen...": a modal dialog. */
        val uploading: Boolean = false,
        val messages: List<UserMessage> = emptyList(),
    )

    sealed interface UiAction {
        data object None : UiAction
        data object RequestCameraPermission : UiAction
        data object OpenCamera : UiAction
        data object OpenGallery : UiAction
        /** The account deletion e-mail: the screen adds the localized subject and body. */
        data class OpenDeletionMail(val address: String?, val memberId: String?) : UiAction
        /** After the logout: back to where the profile was opened from. */
        data object Close : UiAction
    }

    private val dialog = MutableStateFlow(Dialog.None)
    private val uploading = MutableStateFlow(false)
    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())

    val state: StateFlow<UiState> =
        combine(authRepository.account, nodesRepository.selectedNode, dialog, uploading, messages) { account, node, dialog, uploading, messages ->
            UiState(profile = account?.toProfile(node), dialog = dialog, uploading = uploading, messages = messages)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState())

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    /** "Cambiar imagen", with the camera permission as it is now (legacy Dexter `checkPermissionAndOpenChooser`). */
    fun onChangeImageClick(permission: CameraPermission) {
        if (uploading.value) return
        when (permission) {
            CameraPermission.Granted -> dialog.value = Dialog.ImageSource
            CameraPermission.NotDetermined -> _action.value = UiAction.RequestCameraPermission
            CameraPermission.Denied -> dialog.value = Dialog.CameraRationale
            CameraPermission.DeniedAlways -> _action.value = UiAction.OpenGallery
        }
    }

    /** The system's answer: without the camera, the gallery opens directly (legacy `onPermissionDenied`). */
    fun onCameraPermissionResult(granted: Boolean) {
        if (granted) dialog.value = Dialog.ImageSource else _action.value = UiAction.OpenGallery
    }

    /** "Adelante" in the explanation (legacy `continuePermissionRequest`). */
    fun onRationaleAccepted() {
        dialog.value = Dialog.None
        _action.value = UiAction.RequestCameraPermission
    }

    /** "Cancelar" in the explanation (legacy `cancelPermissionRequest` → `onPermissionDenied` → gallery). */
    fun onRationaleCancelled() {
        dialog.value = Dialog.None
        _action.value = UiAction.OpenGallery
    }

    fun onTakePhotoClick() {
        dialog.value = Dialog.None
        _action.value = UiAction.OpenCamera
    }

    fun onPickFromGalleryClick() {
        dialog.value = Dialog.None
        _action.value = UiAction.OpenGallery
    }

    /** A dialog closed by tapping outside it or with back: nothing else happens. */
    fun onDialogDismissed() {
        dialog.value = Dialog.None
    }

    /** The chosen photo or image, as read from the picker. */
    fun onImageChosen(bytes: ByteArray) {
        if (uploading.value) return
        uploading.value = true
        viewModelScope.launch {
            val result = try {
                changeProfileImage(bytes)
            } finally {
                uploading.value = false
            }
            when (result) {
                // Nothing is shown, as in the legacy app: the stored account changes and every screen follows it.
                is ApiResult.Success -> Unit
                is ApiResult.NetworkError -> addMessage(UiError.Resource(Res.string.error_no_connection))
                is ApiResult.Error, is ApiResult.UnexpectedError -> addMessage(UiError.Resource(Res.string.error_image))
            }
        }
    }

    /** The picker answered, but its image could not be read: the legacy error text, not the exception's message. */
    fun onImageNotRead() = addMessage(UiError.Resource(Res.string.error_image))

    /** "Cerrar sesión" (spec `session`, "Logout"). */
    fun onLogoutClick() {
        authRepository.logout()
        _action.value = UiAction.Close
    }

    fun onDeleteAccountClick() {
        dialog.value = Dialog.DeleteAccount
    }

    /** "Abrir email": the deletion request to the node's contact address (legacy `openDeleteAccountEmail`). */
    fun onOpenEmailClick() {
        dialog.value = Dialog.None
        _action.value = UiAction.OpenDeletionMail(
            address = nodesRepository.getSelectedNode()?.contactEmail?.takeIf { it.isNotBlank() },
            memberId = authRepository.currentAccount()?.memberId?.takeIf { it.isNotBlank() },
        )
    }

    fun onLinkNotOpened() = addMessage(UiError.Resource(Res.string.no_app_to_open_link))

    fun onMessageShown(id: Long) = messages.update { list -> list.filterNot { it.id == id } }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }

    private fun addMessage(text: UiError) = messages.update { it + UserMessage(text) }

    private fun Account.toProfile(node: Node?) = Profile(
        avatarUrl = avatarUrl,
        name = displayName,
        type = when {
            type == AccountType.Entity -> MemberType.Entity
            guestUntil != null -> MemberType.Guest(guestUntil)
            else -> MemberType.Consumer
        },
        nodeName = node?.name.orEmpty(),
    )
}
