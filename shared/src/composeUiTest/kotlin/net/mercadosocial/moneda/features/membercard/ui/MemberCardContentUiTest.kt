package net.mercadosocial.moneda.features.membercard.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.features.membercard.domain.MemberCard
import net.mercadosocial.moneda.features.membercard.domain.MemberType
import net.mercadosocial.moneda.features.membercard.ui.MemberCardViewModel.Content
import net.mercadosocial.moneda.features.membercard.ui.MemberCardViewModel.UiState
import net.mercadosocial.moneda.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `member-card` (Spanish texts: the default resources). */
@OptIn(ExperimentalTestApi::class)
class MemberCardContentUiTest {

    private val qrMadrid = "https://mercadosocial.app/socia/?city=mad&member_id=1234"
    private val consumer = MemberCard(
        name = "Persona De Prueba",
        type = MemberType.Consumer,
        memberId = "1234",
        qrText = qrMadrid,
        avatarUrl = null,
        isActive = true,
    )

    @Test
    fun loggedOutViewAndItsButtons() = runComposeUiTest {
        val clicks = mutableListOf<String>()
        setContent {
            AppTheme {
                MemberCardContent(
                    UiState(content = Content.LoggedOut),
                    MemberCardActions(onLoginClick = { clicks += "login" }, onRegisterClick = { clicks += "register" }),
                )
            }
        }

        onNodeWithText("Para ver tu carné de socia tienes que entrar", substring = true).assertIsDisplayed()
        onNodeWithText("Ya tengo cuenta").assertIsDisplayed()
        onNodeWithText("No tengo cuenta").assertIsDisplayed()
        onNodeWithText("Entrar").performClick()
        onNodeWithText("Registrarse").performClick()
        assertEquals(listOf("login", "register"), clicks)
    }

    @Test
    fun consumerCard() = runComposeUiTest {
        setContent { AppTheme { MemberCardContent(UiState(content = Content.Card(consumer)), MemberCardActions()) } }

        onNodeWithText("Persona De Prueba").assertIsDisplayed()
        onNodeWithText("socia consumidora").assertIsDisplayed()                  // lowercase, as the legacy app
        onNodeWithText("Número de socia: 1234").assertIsDisplayed()
        onNodeWithContentDescription("Código QR de carné de socia")
            .assertIsDisplayed()
            .assert(SemanticsMatcher.expectValue(MemberCardQrTextKey, qrMadrid))
        onAllNodesWithText("Socia INACTIVA").assertCountEquals(0)
    }

    @Test
    fun memberTypes() = runComposeUiTest {
        var card by mutableStateOf(consumer.copy(type = MemberType.Intercoop))
        setContent { AppTheme { MemberCardContent(UiState(content = Content.Card(card)), MemberCardActions()) } }

        onNodeWithText("socia intercooperación").assertIsDisplayed()
        card = consumer.copy(type = MemberType.Provider)
        onNodeWithText("socia proveedora").assertIsDisplayed()
    }

    @Test
    fun inactiveMemberSeesTheBannerAndTheQrCode() = runComposeUiTest {
        setContent { AppTheme { MemberCardContent(UiState(content = Content.Card(consumer.copy(isActive = false))), MemberCardActions()) } }

        onNodeWithText("Socia INACTIVA").assertIsDisplayed()
        onNodeWithTag(MEMBER_CARD_QR_TAG).assertIsDisplayed()
    }

    @Test
    fun withoutAMemberNumberTheErrorReplacesNumberAndQrCode() = runComposeUiTest {
        val card = consumer.copy(memberId = null, qrText = null)
        setContent { AppTheme { MemberCardContent(UiState(content = Content.Card(card)), MemberCardActions()) } }

        onNodeWithText("Error. No se ha encontrado información de soci@").assertIsDisplayed()
        onAllNodesWithTag(MEMBER_CARD_QR_TAG).assertCountEquals(0)
        onAllNodesWithText("Número de socia", substring = true).assertCountEquals(0)
        onNodeWithText("Persona De Prueba").assertIsDisplayed()
        onNodeWithText("socia consumidora").assertIsDisplayed()
    }

    @Test
    fun avatarIsAButtonThatOpensTheProfile() = runComposeUiTest {
        var profileClicks = 0
        setContent {
            AppTheme { MemberCardContent(UiState(content = Content.Card(consumer)), MemberCardActions(onProfileClick = { profileClicks++ })) }
        }

        onNodeWithTag(MEMBER_CARD_AVATAR_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Imagen de perfil")))
            .assertHasClickAction()
            .performClick()
        assertEquals(1, profileClicks)
    }

    @Test
    fun introDialogAccept() = runComposeUiTest {
        var dismissed = 0
        setContent {
            AppTheme {
                MemberCardContent(UiState(content = Content.LoggedOut, showIntro = true), MemberCardActions(onIntroDismissed = { dismissed++ }))
            }
        }

        onNodeWithText("Este carnet certifica tu pertenencia", substring = true).assertIsDisplayed()
        onNodeWithText("ACEPTAR").performClick()
        assertEquals(1, dismissed)
    }
}
