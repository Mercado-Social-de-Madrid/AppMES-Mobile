package net.mercadosocial.moneda.features.profile.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.Dialog
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.MemberType
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.Profile
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.UiState
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `profile` (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class ProfileContentUiTest {

    private val person = Profile(avatarUrl = null, name = "Ana Pérez", type = MemberType.Consumer, nodeName = "Madrid")
    private val isButton = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button)

    @Test
    fun personContentsAndTheThreeButtons() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            AppTheme {
                ProfileContent(
                    UiState(profile = person),
                    ProfileActions(
                        onChangeImageClick = { calls += "image" },
                        onLogoutClick = { calls += "logout" },
                        onDeleteAccountClick = { calls += "delete" },
                    ),
                )
            }
        }

        onNodeWithTag(PROFILE_IMAGE_TAG).assertIsDisplayed()
        onNodeWithContentDescription("Imagen de perfil").assertDoesNotExist()        // decorative: the name is below
        onNodeWithText("Ana Pérez").assertIsDisplayed()
        onNodeWithText("Tipo").assertIsDisplayed()
        onNodeWithText("Consumidora").assertIsDisplayed()
        onNodeWithText("Mercado").assertIsDisplayed()
        onNodeWithText("Madrid").assertIsDisplayed()

        onNodeWithText("Cambiar imagen").assert(isButton).performClick()
        onNodeWithText("Cerrar sesión").assert(isButton).performScrollTo().performClick()
        onNodeWithText("Eliminar cuenta").assert(isButton).performScrollTo().performClick()
        assertEquals(listOf("image", "logout", "delete"), calls)
    }

    @Test
    fun entity() = runComposeUiTest {
        setContent { AppTheme { ProfileContent(UiState(profile = person.copy(name = "La Colmena", type = MemberType.Entity)), ProfileActions()) } }

        onNodeWithText("La Colmena").assertIsDisplayed()
        onNodeWithText("Entidad").assertIsDisplayed()
        onAllNodesWithText("Consumidora").assertCountEquals(0)
    }

    @Test
    fun guestWithItsExpiry() = runComposeUiTest {
        setContent { AppTheme { ProfileContent(UiState(profile = person.copy(type = MemberType.Guest(LocalDate(2027, 1, 31)))), ProfileActions()) } }

        onNodeWithText("Cuenta invitada.", substring = true).assertIsDisplayed()
        onNodeWithText("Válida hasta: 31/01/2027", substring = true).assertIsDisplayed()
        onAllNodesWithText("Consumidora").assertCountEquals(0)
    }

    @Test
    fun deletionDialog() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            AppTheme {
                ProfileContent(
                    UiState(profile = person, dialog = Dialog.DeleteAccount),
                    ProfileActions(onOpenEmailClick = { calls += "email" }, onDialogDismissed = { calls += "dismissed" }),
                )
            }
        }

        onNodeWithText("Si quieres eliminar tu cuenta", substring = true).assertIsDisplayed()
        onNodeWithText("ABRIR EMAIL").performClick()
        onNodeWithText("CANCELAR").performClick()
        assertEquals(listOf("email", "dismissed"), calls)
    }

    @Test
    fun cameraRationale() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            AppTheme {
                ProfileContent(
                    UiState(profile = person, dialog = Dialog.CameraRationale),
                    ProfileActions(onRationaleAccepted = { calls += "ahead" }, onRationaleCancelled = { calls += "cancel" }),
                )
            }
        }

        onNodeWithText("Se necesita acceder a la cámara de tu móvil", substring = true).assertIsDisplayed()
        onNodeWithText("ADELANTE").performClick()
        onNodeWithText("CANCELAR").performClick()
        assertEquals(listOf("ahead", "cancel"), calls)
    }

    @Test
    fun imageSourceRows() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent {
            AppTheme {
                ProfileContent(
                    UiState(profile = person, dialog = Dialog.ImageSource),
                    ProfileActions(
                        onTakePhotoClick = { calls += "camera" },
                        onPickFromGalleryClick = { calls += "gallery" },
                        onDialogDismissed = { calls += "dismissed" },
                    ),
                )
            }
        }

        // The dialog's title, and the header's button below it.
        onAllNodesWithText("Cambiar imagen").assertCountEquals(2)
        onNodeWithText("Hacer una foto").assert(isButton).performClick()
        onNodeWithText("Elegir de la galería").assert(isButton).performClick()
        onNodeWithText("CANCELAR").performClick()
        assertEquals(listOf("camera", "gallery", "dismissed"), calls)
    }

    @Test
    fun uploadingDialog() = runComposeUiTest {
        setContent { AppTheme { ProfileContent(UiState(profile = person, uploading = true), ProfileActions()) } }

        onNodeWithTag(PROFILE_UPLOADING_TAG).assertIsDisplayed()
        onNodeWithText("Subiendo imagen...").assertIsDisplayed()
    }

    @Test
    fun noDialogAndNoUploadByDefault() = runComposeUiTest {
        setContent { AppTheme { ProfileContent(UiState(profile = person), ProfileActions()) } }

        onAllNodesWithTag(PROFILE_UPLOADING_TAG).assertCountEquals(0)
        onAllNodesWithText("Hacer una foto").assertCountEquals(0)
        onAllNodes(hasText("Si quieres eliminar", substring = true)).assertCountEquals(0)
    }

    @Test
    fun nothingWithoutAnAccount() = runComposeUiTest {
        setContent { AppTheme { ProfileContent(UiState(profile = null), ProfileActions()) } }

        onAllNodesWithText("Cerrar sesión").assertCountEquals(0)
        onAllNodesWithText("Eliminar cuenta").assertCountEquals(0)
        onAllNodesWithText("Cambiar imagen").assertCountEquals(0)
    }
}
