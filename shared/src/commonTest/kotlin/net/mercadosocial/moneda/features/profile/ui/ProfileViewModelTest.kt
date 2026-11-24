package net.mercadosocial.moneda.features.profile.ui

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.error_image
import mes_mobile_app.shared.generated.resources.error_no_connection
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.auth.data.LoginResponse
import net.mercadosocial.moneda.features.auth.data.StoredAccount
import net.mercadosocial.moneda.features.auth.data.toStoredAccount
import net.mercadosocial.moneda.features.profile.data.ProfileRemoteDS
import net.mercadosocial.moneda.features.profile.data.ProfileRepository
import net.mercadosocial.moneda.features.profile.domain.ChangeProfileImageUseCase
import net.mercadosocial.moneda.features.profile.domain.ImageProcessor
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.Dialog
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.MemberType
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.UiAction
import net.mercadosocial.moneda.features.profile.ui.ProfileViewModel.UiState
import net.mercadosocial.moneda.fixtures.LOGIN_ENTITY_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.fixtures.PROFILE_IMAGE_JSON
import net.mercadosocial.moneda.fixtures.fixtureNode
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec `profile` (legacy `ProfileActivity` / `ProfilePresenter`), design D5 and D6. */
class ProfileViewModelTest : ViewModelTest() {

    private class FakeImageProcessor : ImageProcessor {
        var result: ByteArray? = byteArrayOf(1, 2, 3)
        /** Completed by a test that needs to see the upload in progress. */
        var gate: CompletableDeferred<Unit>? = null
        override suspend fun toUprightJpeg(bytes: ByteArray, maxWidth: Int): ByteArray? {
            gate?.await()
            return result
        }
    }

    private val graph = AppGraph().apply { env.handler = { respondJson(PROFILE_IMAGE_JSON) } }
    private val processor = FakeImageProcessor()

    private val person: StoredAccount =
        testJson.decodeFromString<LoginResponse>(LOGIN_PERSON_JSON).data!!.toStoredAccount("persona@example.org")!!
    private val entity: StoredAccount =
        testJson.decodeFromString<LoginResponse>(LOGIN_ENTITY_JSON).data!!.toStoredAccount("entidad@example.org")!!

    private fun viewModel() = ProfileViewModel(
        graph.authRepository,
        graph.nodesRepository,
        ChangeProfileImageUseCase(processor, ProfileRepository(ProfileRemoteDS(graph.env.client)), graph.authRepository),
    )

    private suspend fun logIn(account: StoredAccount = person, node: String = "mad") {
        graph.nodesRepository.selectNode(fixtureNode(node))
        graph.authRepository.storeSession("TEST_API_KEY", account)
    }

    private suspend fun ReceiveTurbine<UiState>.awaitUntil(predicate: (UiState) -> Boolean): UiState {
        var state = awaitItem()
        while (!predicate(state)) state = awaitItem()
        return state
    }

    private suspend fun ReceiveTurbine<UiState>.awaitProfile(): ProfileViewModel.Profile =
        awaitUntil { it.profile != null }.profile!!

    // --- Profile contents ---

    @Test
    fun person() = runTest {
        logIn(person.copy(isGuestAccount = false, guestExpirationDate = null))

        viewModel().state.test {
            val profile = awaitProfile()
            assertEquals("Persona De Prueba", profile.name)
            assertEquals(MemberType.Consumer, profile.type)
            assertEquals("Madrid", profile.nodeName)
            assertEquals(person.profileImage?.let { testApiEndpoint.mediaUrl + it }, profile.avatarUrl)
        }
    }

    @Test
    fun entity() = runTest {
        logIn(entity, node = "nav")

        viewModel().state.test {
            val profile = awaitProfile()
            assertEquals(entity.name, profile.name)
            assertEquals(MemberType.Entity, profile.type)
            assertEquals("Navarra", profile.nodeName)
        }
    }

    @Test
    fun guestWithAndWithoutADate() = runTest {
        logIn(person.copy(isGuestAccount = true, guestExpirationDate = "2027-01-31"))
        val viewModel = viewModel()

        viewModel.state.test {
            assertEquals(MemberType.Guest(LocalDate(2027, 1, 31)), awaitProfile().type)

            graph.authRepository.storeSession("TEST_API_KEY", person.copy(isGuestAccount = true, guestExpirationDate = null))
            assertEquals(MemberType.Consumer, awaitUntil { it.profile?.type == MemberType.Consumer }.profile?.type)
        }
    }

    @Test
    fun noImage() = runTest {
        logIn(person.copy(profileImage = null))

        viewModel().state.test { assertNull(awaitProfile().avatarUrl) }
    }

    @Test
    fun followsTheAccountAndTheLogout() = runTest {
        logIn(person.copy(profileImage = "profiles/a.jpg"))

        viewModel().state.test {
            assertEquals("${testApiEndpoint.mediaUrl}profiles/a.jpg", awaitProfile().avatarUrl)

            graph.sessionCacheDS.setAccount(person.copy(profileImage = "profiles/b.jpg"))
            awaitUntil { it.profile?.avatarUrl == "${testApiEndpoint.mediaUrl}profiles/b.jpg" }

            graph.authRepository.logout()
            awaitUntil { it.profile == null }
        }
    }

    // --- Camera permission (design D5) ---

    @Test
    fun grantedOpensTheSourceDialog() = runTest {
        val viewModel = viewModel()
        viewModel.onChangeImageClick(CameraPermission.Granted)
        viewModel.state.test { assertEquals(Dialog.ImageSource, awaitItem().dialog) }
        assertEquals(UiAction.None, viewModel.action.value)
    }

    @Test
    fun notDeterminedAsksThenFollowsTheAnswer() = runTest {
        val viewModel = viewModel()

        viewModel.onChangeImageClick(CameraPermission.NotDetermined)
        assertEquals(UiAction.RequestCameraPermission, viewModel.action.value)
        viewModel.onActionDone(UiAction.RequestCameraPermission)

        viewModel.onCameraPermissionResult(granted = true)
        viewModel.state.test { assertEquals(Dialog.ImageSource, awaitItem().dialog) }

        viewModel.onDialogDismissed()
        viewModel.onChangeImageClick(CameraPermission.NotDetermined)
        viewModel.onActionDone(UiAction.RequestCameraPermission)
        viewModel.onCameraPermissionResult(granted = false)
        assertEquals(UiAction.OpenGallery, viewModel.action.value)
        viewModel.state.test { assertEquals(Dialog.None, awaitItem().dialog) }
    }

    @Test
    fun deniedShowsTheExplanation() = runTest {
        val viewModel = viewModel()

        viewModel.onChangeImageClick(CameraPermission.Denied)
        viewModel.state.test { assertEquals(Dialog.CameraRationale, awaitItem().dialog) }
        assertEquals(UiAction.None, viewModel.action.value)

        viewModel.onRationaleAccepted()                                   // "Adelante"
        assertEquals(UiAction.RequestCameraPermission, viewModel.action.value)
        viewModel.state.test { assertEquals(Dialog.None, awaitItem().dialog) }
        viewModel.onActionDone(UiAction.RequestCameraPermission)

        viewModel.onChangeImageClick(CameraPermission.Denied)
        viewModel.onRationaleCancelled()                                  // "Cancelar"
        assertEquals(UiAction.OpenGallery, viewModel.action.value)
        viewModel.state.test { assertEquals(Dialog.None, awaitItem().dialog) }
    }

    @Test
    fun deniedAlwaysOpensTheGallery() = runTest {
        val viewModel = viewModel()
        viewModel.onChangeImageClick(CameraPermission.DeniedAlways)
        assertEquals(UiAction.OpenGallery, viewModel.action.value)
        viewModel.state.test { assertEquals(Dialog.None, awaitItem().dialog) }
    }

    @Test
    fun theSourceRows() = runTest {
        val viewModel = viewModel()

        viewModel.onChangeImageClick(CameraPermission.Granted)
        viewModel.onTakePhotoClick()
        assertEquals(UiAction.OpenCamera, viewModel.action.value)
        viewModel.state.test { assertEquals(Dialog.None, awaitItem().dialog) }

        viewModel.onChangeImageClick(CameraPermission.Granted)
        viewModel.onPickFromGalleryClick()
        assertEquals(UiAction.OpenGallery, viewModel.action.value)
    }

    @Test
    fun actionsAreClearedByCompareAndClear() = runTest {
        val viewModel = viewModel()
        viewModel.onChangeImageClick(CameraPermission.DeniedAlways)

        viewModel.onActionDone(UiAction.OpenCamera)                       // an older action: kept
        assertEquals(UiAction.OpenGallery, viewModel.action.value)
        viewModel.onActionDone(UiAction.OpenGallery)
        assertEquals(UiAction.None, viewModel.action.value)
    }

    // --- Upload (design D6) ---

    @Test
    fun uploadShowsProgressThenNothing() = runTest {
        logIn()
        processor.gate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.state.test {
            awaitProfile()
            viewModel.onImageChosen(byteArrayOf(1))
            assertTrue(awaitUntil { it.uploading }.uploading)

            processor.gate!!.complete(Unit)
            val done = awaitUntil { !it.uploading && it.profile?.avatarUrl?.endsWith("persona-nueva.jpg") == true }
            assertTrue(done.messages.isEmpty())
        }
    }

    @Test
    fun aSecondImageDuringTheUploadIsIgnored() = runTest {
        logIn()
        processor.gate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onImageChosen(byteArrayOf(1))
            awaitUntil { it.uploading }
            viewModel.onImageChosen(byteArrayOf(2))
            viewModel.onChangeImageClick(CameraPermission.DeniedAlways)
            processor.gate!!.complete(Unit)
            awaitUntil { !it.uploading && it.profile?.avatarUrl?.endsWith("persona-nueva.jpg") == true }
        }

        assertEquals(1, graph.env.requests.size)
        assertEquals(UiAction.None, viewModel.action.value)
    }

    @Test
    fun offlineShowsNoConnection() = runTest {
        logIn()
        graph.env.handler = { throw IllegalStateException("offline") }
        val viewModel = viewModel()

        viewModel.onImageChosen(byteArrayOf(1))

        viewModel.state.test {
            val state = awaitUntil { it.messages.isNotEmpty() }
            assertFalse(state.uploading)
            assertEquals(UiError.Resource(Res.string.error_no_connection), state.messages.single().text)
        }
    }

    @Test
    fun failureAndUndecodableImageShowTheImageError() = runTest {
        logIn()
        graph.env.handler = { respond("<html>Internal Server Error</html>", HttpStatusCode.InternalServerError) }
        val viewModel = viewModel()

        viewModel.state.test {
            viewModel.onImageChosen(byteArrayOf(1))
            awaitUntil { it.messages.size == 1 && !it.uploading }

            processor.result = null
            viewModel.onImageChosen(byteArrayOf(2))
            awaitUntil { it.messages.size == 2 && !it.uploading }

            viewModel.onImageNotRead()
            val state = awaitUntil { it.messages.size == 3 }
            assertTrue(state.messages.all { it.text == UiError.Resource(Res.string.error_image) })
            viewModel.onMessageShown(state.messages.first().id)
            assertEquals(2, awaitItem().messages.size)
        }
        assertEquals(1, graph.env.requests.size)                          // the undecodable image sent nothing
    }

    // --- Logout and deletion ---

    @Test
    fun logoutRemovesTheSessionAndCloses() = runTest {
        logIn()
        val viewModel = viewModel()

        viewModel.onLogoutClick()

        assertNull(graph.authRepository.currentAccount())
        assertNull(graph.sessionCacheDS.getAccount())
        assertEquals(UiAction.Close, viewModel.action.value)
    }

    @Test
    fun deleteAccountAsksThenOpensTheMail() = runTest {
        logIn()
        val viewModel = viewModel()

        viewModel.onDeleteAccountClick()
        viewModel.state.test { assertEquals(Dialog.DeleteAccount, awaitItem().dialog) }

        viewModel.onOpenEmailClick()
        assertEquals(UiAction.OpenDeletionMail(address = fixtureNode("mad").contactEmail, memberId = "1234"), viewModel.action.value)
        viewModel.state.test { assertEquals(Dialog.None, awaitItem().dialog) }
    }

    @Test
    fun deletionWithoutMemberNumberOrContactAddress() = runTest {
        logIn(person.copy(memberId = null), node = "hid")                 // "hid" has an empty contact address
        val viewModel = viewModel()

        viewModel.onDeleteAccountClick()
        viewModel.onOpenEmailClick()

        assertEquals(UiAction.OpenDeletionMail(address = null, memberId = null), viewModel.action.value)
    }

    @Test
    fun deletionCancelled() = runTest {
        val viewModel = viewModel()
        viewModel.onDeleteAccountClick()
        viewModel.onDialogDismissed()
        viewModel.state.test { assertEquals(Dialog.None, awaitItem().dialog) }
        assertEquals(UiAction.None, viewModel.action.value)
    }

    @Test
    fun aLinkThatCannotOpen() = runTest {
        val viewModel = viewModel()
        viewModel.onLinkNotOpened()
        viewModel.state.test {
            assertEquals(UiError.Resource(Res.string.no_app_to_open_link), awaitUntil { it.messages.isNotEmpty() }.messages.single().text)
        }
    }
}
