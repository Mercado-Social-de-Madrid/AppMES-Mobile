package net.mercadosocial.moneda.features.home.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.getUnclippedBoundsInRoot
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
    fun loggedInHeaderOpensTheProfile() = runComposeUiTest {
        val calls = mutableListOf<String>()
        show(model(person), DrawerActions(onProfileClick = { calls += "profile" }))

        onNodeWithText("Persona De Prueba").assertExists()
        onNodeWithText("Mercado: Madrid").assertExists()
        onAllNodesWithText("persona@example.org").assertCountEquals(0)          // legacy: no username
        onAllNodesWithText("Mi perfil").assertCountEquals(0)                    // legacy: no profile button
        onAllNodesWithText("Entrar").assertCountEquals(0)
        onAllNodesWithText("Cuenta invitada", substring = true).assertCountEquals(0)

        onAllNodesWithText("Cerrar sesión").assertCountEquals(0)               // logout is in the profile (U9)

        onNodeWithTag(ACCOUNT_HEADER_TAG).performClick()
        assertEquals(listOf("profile"), calls)
    }

    @Test
    fun loggedOutHeaderIsNotClickable() = runComposeUiTest {
        show(model())

        onNodeWithTag(ACCOUNT_HEADER_TAG).assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    }

    /** Spec `app-language`, "Item order" and "Open the language dialog". */
    @Test
    fun changeLanguageFollowsChangeSocialMarketAndFiresItsAction() = runComposeUiTest {
        val calls = mutableListOf<String>()
        show(model(), DrawerActions(onChangeLanguageClick = { calls += "language" }))

        val node = onNodeWithText("Cambiar Mercado Social").getUnclippedBoundsInRoot()
        val language = onNodeWithText("Cambiar idioma").getUnclippedBoundsInRoot()
        assertEquals(node.bottom, language.top)                                 // the next item, right below
        assertEquals(node.left, language.left)

        onNodeWithText("Cambiar idioma").performClick()
        assertEquals(listOf("language"), calls)
    }

    @Test
    fun theVersionIsShownAtTheBottom() = runComposeUiTest {
        show(model())

        onNodeWithText("5.0.0").assertExists()
        onNodeWithText("Novedades de la versión").assertExists()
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
