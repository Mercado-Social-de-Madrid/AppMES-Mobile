package net.mercadosocial.moneda.features.auth.data

import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.fixtures.ENTITY_PROFILE_JSON
import net.mercadosocial.moneda.fixtures.LEGACY_USER_DATA_ENTITY_JSON
import net.mercadosocial.moneda.fixtures.LEGACY_USER_DATA_PERSON_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_ENTITY_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_GUEST_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_INACTIVE_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_INTERCOOP_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_NO_ACTIVE_FLAGS_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.fixtures.PERSON_PROFILE_INACTIVE_JSON
import net.mercadosocial.moneda.fixtures.PERSON_PROFILE_JSON
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Characterization of the legacy `Data` / `Person` / `Entity` on the test server's answers. */
class AuthMappersTest {

    private val mediaUrl = testApiEndpoint.mediaUrl
    private fun login(json: String) = testJson.decodeFromString<LoginResponse>(json)
    private fun stored(json: String, username: String = "persona@example.org") =
        login(json).data!!.toStoredAccount(username)!!

    @Test
    fun personLogin() {
        val response = login(LOGIN_PERSON_JSON)
        assertTrue(response.success)
        assertEquals("TEST_API_KEY", response.data!!.apiKey)

        val account = stored(LOGIN_PERSON_JSON).toDomainAccount(mediaUrl)
        assertEquals(AccountType.Person, account.type)
        assertEquals("persona@example.org", account.username)                    // what the user typed
        assertEquals("Persona De Prueba", account.displayName)
        assertEquals("1234", account.memberId)
        assertNull(account.avatarUrl)                                             // "" in the API
        assertNull(account.guestUntil)
    }

    @Test
    fun entityLogin() {
        val account = stored(LOGIN_ENTITY_JSON, username = "entidad@example.org").toDomainAccount(mediaUrl)
        assertEquals(AccountType.Entity, account.type)
        assertEquals("Entidad de Prueba", account.displayName)
        assertNull(account.surname)
        assertNull(account.memberId)                                              // null in the API
        assertEquals(mediaUrl + "profiles/example.jpg", account.avatarUrl)        // relative path resolved
    }

    @Test
    fun guestAccountWithItsExpiry() {
        val account = stored(LOGIN_GUEST_JSON).toDomainAccount(mediaUrl)
        assertTrue(account.isGuestAccount)
        assertEquals(LocalDate(2027, 1, 31), account.guestUntil)
    }

    @Test
    fun guestAccountWithoutAnExpiryShowsNoDate() {
        val account = stored(LOGIN_GUEST_JSON).copy(guestExpirationDate = null).toDomainAccount(mediaUrl)
        assertTrue(account.isGuestAccount)
        assertNull(account.guestUntil)
    }

    @Test
    fun absoluteAvatarIsKept() {
        val account = stored(LOGIN_PERSON_JSON).copy(profileImage = "https://example.org/a.jpg").toDomainAccount(mediaUrl)
        assertEquals("https://example.org/a.jpg", account.avatarUrl)
    }

    @Test
    fun loginDataWithoutAnAccountGivesNothing() {
        assertNull(LoginData(apiKey = "k", type = "person").toStoredAccount("x"))
    }

    @Test
    fun personProfileRefreshKeepsTheGuestFields() {
        val profile = testJson.decodeFromString<AccountResponse>(PERSON_PROFILE_JSON).copy(name = "Persona Nueva")
        val refreshed = stored(LOGIN_GUEST_JSON).withProfile(profile)

        assertEquals("Persona Nueva", refreshed.name)
        assertEquals("De Prueba", refreshed.surname)
        assertEquals("1234", refreshed.memberId)
        assertTrue(refreshed.isGuestAccount)                                      // consumer/ has no guest fields
        assertEquals("2027-01-31", refreshed.guestExpirationDate)
        assertEquals("persona@example.org", refreshed.username)
    }

    @Test
    fun entityProfileRefresh() {
        val profile = testJson.decodeFromString<AccountResponse>(ENTITY_PROFILE_JSON).copy(profileImage = "profiles/new.jpg")
        val refreshed = stored(LOGIN_ENTITY_JSON).withProfile(profile)

        assertEquals("Entidad de Prueba", refreshed.name)
        assertNull(refreshed.surname)
        assertEquals("profiles/new.jpg", refreshed.profileImage)
    }

    @Test
    fun personalFieldsAreNotStored() {
        val json = testJson.encodeToString(StoredAccount.serializer(), stored(LOGIN_PERSON_JSON))
        listOf("nif", "cif", "email", "address", "city", "00000000T", "Calle Ejemplo", "TEST_API_KEY").forEach {
            assertFalse(it in json, it)
        }
    }

    @Test
    fun legacySessionsDecodeWithTheLoginShape() {
        val person = testJson.decodeFromString<LoginData>(LEGACY_USER_DATA_PERSON_JSON)
        assertEquals("LEGACY_API_KEY", person.apiKey)
        val personAccount = person.toStoredAccount(person.username!!)!!.toDomainAccount(mediaUrl)
        assertEquals(AccountType.Person, personAccount.type)                     // no `type`: from `person`
        assertEquals("1234", personAccount.memberId)
        assertEquals(LocalDate(2027, 1, 31), personAccount.guestUntil)

        val entity = testJson.decodeFromString<LoginData>(LEGACY_USER_DATA_ENTITY_JSON)
        val entityAccount = entity.toStoredAccount(entity.username!!)!!.toDomainAccount(mediaUrl)
        assertEquals(AccountType.Entity, entityAccount.type)
        assertEquals("entidad@example.org", entityAccount.username)
    }

    // --- Active state and intercoop (U11, design D2) ---

    @Test
    fun activeLogin() {
        assertTrue(stored(LOGIN_PERSON_JSON).toDomainAccount(mediaUrl).isActive)
        assertTrue(stored(LOGIN_ENTITY_JSON).toDomainAccount(mediaUrl).isActive)
    }

    @Test
    fun inactiveLogin() {
        assertFalse(stored(LOGIN_INACTIVE_JSON).toDomainAccount(mediaUrl).isActive)
    }

    @Test
    fun loginWithoutEitherFlagIsActive() {
        val person = login(LOGIN_NO_ACTIVE_FLAGS_JSON).data!!.person!!
        assertNull(person.isActive)                                               // the fixture really lacks both
        assertNull(person.inactive)
        assertTrue(stored(LOGIN_NO_ACTIVE_FLAGS_JSON).isActive)
    }

    @Test
    fun isActiveWinsOverInactive() {
        assertEquals(false, AccountResponse(isActive = false, inactive = false).activeOrNull())
        assertEquals(true, AccountResponse(isActive = true, inactive = true).activeOrNull())
        assertEquals(false, AccountResponse(inactive = true).activeOrNull())
        assertEquals(true, AccountResponse(inactive = false).activeOrNull())
        assertNull(AccountResponse().activeOrNull())
    }

    @Test
    fun refreshDeactivates() {
        val profile = testJson.decodeFromString<AccountResponse>(PERSON_PROFILE_INACTIVE_JSON)
        assertFalse(stored(LOGIN_PERSON_JSON).withProfile(profile).isActive)
    }

    @Test
    fun refreshReactivates() {
        val profile = testJson.decodeFromString<AccountResponse>(PERSON_PROFILE_JSON)
        assertTrue(stored(LOGIN_INACTIVE_JSON).withProfile(profile).isActive)
    }

    @Test
    fun refreshWithoutTheFlagsKeepsTheStoredState() {
        val profile = testJson.decodeFromString<AccountResponse>(PERSON_PROFILE_JSON).copy(isActive = null, inactive = null)
        assertFalse(stored(LOGIN_INACTIVE_JSON).withProfile(profile).isActive)
        assertTrue(stored(LOGIN_PERSON_JSON).withProfile(profile).isActive)
    }

    @Test
    fun recordWrittenBeforeU11ReadsAsActive() {
        val old = """{"type":"person","username":"persona@example.org","name":"Persona","memberId":"1234","isIntercoop":false}"""
        assertTrue(testJson.decodeFromString(StoredAccount.serializer(), old).isActive)
    }

    @Test
    fun legacySessionsMigrateAsActive() {
        listOf(LEGACY_USER_DATA_PERSON_JSON, LEGACY_USER_DATA_ENTITY_JSON).forEach { json ->
            val data = testJson.decodeFromString<LoginData>(json)
            assertTrue(data.toStoredAccount(data.username!!)!!.isActive)
        }
    }

    @Test
    fun intercoopReachesTheAccount() {
        assertTrue(stored(LOGIN_INTERCOOP_JSON).toDomainAccount(mediaUrl).isIntercoop)
        assertFalse(stored(LOGIN_PERSON_JSON).toDomainAccount(mediaUrl).isIntercoop)
    }
}
