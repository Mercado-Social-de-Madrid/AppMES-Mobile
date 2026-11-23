package net.mercadosocial.moneda.features.membercard.domain

import net.mercadosocial.moneda.features.auth.data.LoginResponse
import net.mercadosocial.moneda.features.auth.data.toDomainAccount
import net.mercadosocial.moneda.features.auth.data.toStoredAccount
import net.mercadosocial.moneda.features.auth.domain.Account
import net.mercadosocial.moneda.fixtures.LOGIN_ENTITY_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_INACTIVE_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_INTERCOOP_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_NO_MEMBER_ID_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.fixtures.fixtureNode
import net.mercadosocial.moneda.testutil.TEST_PUBLIC_URL
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Characterization of the legacy `MemberCardPresenter.refreshData` and `MemberCheckHelper.createQrUrl`. */
class MemberCardRulesTest {

    private val madrid = fixtureNode("mad")

    private fun account(json: String): Account =
        testJson.decodeFromString<LoginResponse>(json).data!!.toStoredAccount("persona@example.org")!!
            .toDomainAccount(testApiEndpoint.mediaUrl)

    private fun card(account: Account) = memberCardFor(account, madrid, testApiEndpoint)

    @Test
    fun entityIsAProviderEvenWhenMarkedIntercoop() {
        assertEquals(MemberType.Provider, card(account(LOGIN_ENTITY_JSON)).type)
        assertEquals(MemberType.Provider, card(account(LOGIN_ENTITY_JSON).copy(isIntercoop = true)).type)
    }

    @Test
    fun intercoopPerson() {
        assertEquals(MemberType.Intercoop, card(account(LOGIN_INTERCOOP_JSON)).type)
    }

    @Test
    fun otherPersonIsAConsumer() {
        assertEquals(MemberType.Consumer, card(account(LOGIN_PERSON_JSON)).type)
    }

    @Test
    fun nameIsTheDisplayName() {
        assertEquals("Persona De Prueba", card(account(LOGIN_PERSON_JSON)).name)
        assertEquals("Entidad de Prueba", card(account(LOGIN_ENTITY_JSON)).name)
    }

    @Test
    fun qrTextForAMemberOfMadrid() {
        val card = card(account(LOGIN_PERSON_JSON))
        assertEquals("1234", card.memberId)
        assertEquals("${TEST_PUBLIC_URL}socia/?city=mad&member_id=1234", card.qrText)
    }

    @Test
    fun qrTextFollowsTheNode() {
        val card = memberCardFor(account(LOGIN_PERSON_JSON), fixtureNode("ara"), testApiEndpoint)
        assertEquals("${TEST_PUBLIC_URL}socia/?city=ara&member_id=1234", card.qrText)
    }

    @Test
    fun noMemberIdGivesNoQrText() {
        val missing = card(account(LOGIN_NO_MEMBER_ID_JSON))
        assertNull(missing.memberId)
        assertNull(missing.qrText)

        val blank = card(account(LOGIN_PERSON_JSON).copy(memberId = " "))
        assertNull(blank.memberId)
        assertNull(blank.qrText)
    }

    @Test
    fun activeStateAndAvatarArePassedThrough() {
        val person = card(account(LOGIN_PERSON_JSON))
        assertTrue(person.isActive)
        assertNull(person.avatarUrl)                                              // "" in the API

        assertFalse(card(account(LOGIN_INACTIVE_JSON)).isActive)
        assertEquals(testApiEndpoint.mediaUrl + "profiles/example.jpg", card(account(LOGIN_ENTITY_JSON)).avatarUrl)
    }
}
