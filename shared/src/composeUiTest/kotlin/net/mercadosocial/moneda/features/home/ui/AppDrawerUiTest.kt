package net.mercadosocial.moneda.features.home.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.features.auth.domain.Account
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** The drawer's account header (spec `app-shell`, "Account header"; Spanish texts). */
@OptIn(ExperimentalTestApi::class)
class AppDrawerUiTest {

    private val person = Account(
        type = AccountType.Person, username = "persona@example.org", name = "Persona", surname = "De Prueba",
        memberId = "1234", avatarUrl = null, guestUntil = null, isGuestAccount = false,
    )

    private fun model(account: Account? = null, showAccountHeader: Boolean = true) = DrawerModel(
        nodeName = "Madrid", showAccountHeader = showAccountHeader, infoPageUrl = null, contactEmail = null,
        webpageLink = null, socialProfiles = emptyList(), appVersion = "5.0.0", account = account,
    )

    private fun ComposeUiTest.show(model: DrawerModel, actions: DrawerActions = DrawerActions()) =
        setContent { AppTheme { AppDrawer(model = model, actions = actions) } }

    @Test
    fun loggedOutOffersLoginAndRegister() = runComposeUiTest {
        val calls = mutableListOf<String>()
        show(model(), DrawerActions(onLoginClick = { calls += "login" }, onRegisterClick = { calls += "register" }))

        onNodeWithText("Ya tengo cuenta").assertExists()
        onNodeWithText("Entrar").performClick()
        onNodeWithText("Registrarse").performClick()

        assertEquals(listOf("login", "register"), calls)
    }

    @Test
    fun loggedInShowsTheAccountProfileAndLogout() = runComposeUiTest {
        val calls = mutableListOf<String>()
        show(model(person), DrawerActions(onProfileClick = { calls += "profile" }, onLogoutClick = { calls += "logout" }))

        onNodeWithText("Persona De Prueba").assertExists()
        onNodeWithText("persona@example.org").assertExists()
        onNodeWithText("Mercado: Madrid").assertExists()
        onAllNodesWithText("Entrar").assertCountEquals(0)
        onAllNodesWithText("Cuenta invitada", substring = true).assertCountEquals(0)
        onNodeWithText("Mi perfil").performClick()
        onNodeWithText("Cerrar sesión").performClick()

        assertEquals(listOf("profile", "logout"), calls)
    }

    @Test
    fun guestAccountShowsItsExpiry() = runComposeUiTest {
        show(model(person.copy(isGuestAccount = true, guestUntil = LocalDate(2027, 1, 31))))

        onNodeWithText("Cuenta invitada.\nVálida hasta: 31/01/2027").assertExists()
    }

    @Test
    fun nodeWithoutSelfRegistrationHasNoHeader() = runComposeUiTest {
        show(model(person, showAccountHeader = false))

        onAllNodesWithText("Persona De Prueba").assertCountEquals(0)
        onAllNodesWithText("Entrar").assertCountEquals(0)
    }
}
