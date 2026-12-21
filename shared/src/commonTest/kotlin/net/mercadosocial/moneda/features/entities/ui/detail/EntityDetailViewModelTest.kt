package net.mercadosocial.moneda.features.entities.ui.detail

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import mes_mobile_app.shared.generated.resources.Res
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_ENTITY_JSON
import mes_mobile_app.shared.generated.resources.benefit_request_email_subject_no_member
import mes_mobile_app.shared.generated.resources.benefit_request_email_subject
import mes_mobile_app.shared.generated.resources.invalid_link
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.entities.domain.BenefitInfo
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.fixtures.PROVIDER_DETAILS_JSON
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.FakeMapLauncher
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

class EntityDetailViewModelTest : ViewModelTest() {

    private val crudo = "72cd9665-b000-4630-a07e-f2a4fba2cf3f"
    private val badge = "https://example.org/badge/aragon.png"

    private val graph = AppGraph().apply {
        nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad", balanceBadgeUrl = badge))
        env.handler = { request ->
            if (request.url.encodedPath.endsWith("/providers/")) respondJson(PROVIDER_DETAILS_JSON) else respondJson("[]")
        }
    }
    private val mapLauncher = FakeMapLauncher()

    /** 2026-11-21 at noon UTC: the same day in every European time zone. */
    private val clock = object : Clock {
        override fun now(): Instant = Instant.parse("2026-11-21T12:00:00Z")
    }

    private fun viewModel(id: String) = EntityDetailViewModel(id, graph.providersRepository, graph.nodesRepository, mapLauncher, clock, graph.authRepository)

    private suspend fun ReceiveTurbine<EntityDetailViewModel.UiState>.awaitLoaded(): EntityDetailViewModel.UiState {
        var state = awaitItem()
        while (state.loading) state = awaitItem()
        return state
    }

    private fun idOf(name: String): String =
        graph.providersDao.rows.value.first { it.name.startsWith(name) }.id

    @Test
    fun startsLoadingThenShowsTheStoredEntity() = runTest {
        graph.providersRepository.syncProviders()

        val viewModel = viewModel(crudo)
        assertTrue(viewModel.state.value.loading)                              // before the first read from storage
        assertTrue(!viewModel.state.value.notAvailable)

        viewModel.state.test {
            val state = awaitLoaded()
            assertEquals("Crudo", state.detail?.name)
            assertEquals(badge, state.balanceBadgeUrl)
        }
    }

    @Test
    fun entityNotStoredIsNotAvailable() = runTest {
        graph.providersRepository.syncProviders()

        viewModel("missing").state.test {
            val state = awaitLoaded()
            assertNull(state.detail)
            assertTrue(state.notAvailable)
        }
    }

    @Test
    fun entityRemovedBySyncWhileOpenIsNotAvailable() = runTest {
        graph.providersRepository.syncProviders()

        viewModel(crudo).state.test {
            awaitLoaded()
            graph.env.handler = { respondJson("[]") }
            graph.providersRepository.syncProviders()
            assertTrue(awaitItem().notAvailable)
        }
    }

    @Test
    fun detailFollowsASync() = runTest {
        graph.providersRepository.syncProviders()

        viewModel(crudo).state.test {
            assertIs<BenefitInfo.Active>(awaitLoaded().detail?.benefit)
            graph.env.handler = { respondJson(PROVIDER_DETAILS_JSON.replace("\"benefit\": {", "\"benefit_old\": {")) }
            graph.providersRepository.syncProviders()
            assertEquals(BenefitInfo.None, awaitItem().detail?.benefit)
        }
    }

    @Test
    fun onlyCurrentOffersAreShown() = runTest {
        graph.providersRepository.syncProviders()

        viewModel(crudo).state.test {
            // No end date and 2099-12-31 are current; 2024-07-31 ended and the 2099 inactive one is hidden.
            assertEquals(listOf("Ropa ecológica", "Oferta futura (editada)"), awaitLoaded().detail?.offers?.map { it.title })
        }
    }

    @Test
    fun withoutASessionTheBenefitHasNoLinksAndNoCode() = runTest {
        graph.providersRepository.syncProviders()

        viewModel(idOf("ASEGURADOS")).state.test {
            val benefit = assertIs<BenefitInfo.Active>(awaitLoaded().detail?.benefit)
            assertNull(benefit.membersLink)
            assertNull(benefit.entitiesLink)
            assertNull(benefit.discountCode)
            assertEquals("<p>10% descuento en seguros de viaje</p>", benefit.texts.forMembersHtml)
            assertTrue(benefit.online)
        }
    }

    @Test
    fun aLoggedInPersonSeesTheFullBenefit() = runTest {
        graph.providersRepository.syncProviders()
        graph.env.handler = { respondJson(LOGIN_PERSON_JSON) }
        graph.authRepository.login("persona@example.org", "secret")

        viewModel(idOf("ASEGURADOS")).state.test {
            assertFullAseguradosBenefit(awaitLoaded().detail?.benefit)
        }
    }

    @Test
    fun aLoggedInEntitySeesTheFullBenefit() = runTest {
        graph.providersRepository.syncProviders()
        graph.env.handler = { respondJson(LOGIN_ENTITY_JSON) }
        graph.authRepository.login("entidad@example.org", "secret")

        viewModel(idOf("ASEGURADOS")).state.test {
            assertFullAseguradosBenefit(awaitLoaded().detail?.benefit)
        }
    }

    @Test
    fun theBenefitFollowsTheSessionWhileOpen() = runTest {
        graph.providersRepository.syncProviders()
        graph.env.handler = { respondJson(LOGIN_PERSON_JSON) }

        viewModel(idOf("ASEGURADOS")).state.test {
            assertNull(assertIs<BenefitInfo.Active>(awaitLoaded().detail?.benefit).discountCode)

            graph.authRepository.login("persona@example.org", "secret")
            var state = awaitItem()
            while (assertIs<BenefitInfo.Active>(state.detail?.benefit).discountCode == null) state = awaitItem()
            assertFullAseguradosBenefit(state.detail?.benefit)

            graph.authRepository.logout()
            state = awaitItem()
            while (assertIs<BenefitInfo.Active>(state.detail?.benefit).discountCode != null) state = awaitItem()
            assertNull(assertIs<BenefitInfo.Active>(state.detail?.benefit).membersLink)
            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun assertFullAseguradosBenefit(benefit: BenefitInfo?) {
        val active = assertIs<BenefitInfo.Active>(benefit)
        assertEquals("https://www.aseguradossolidarios.com/seguros-viaje/", active.membersLink)
        assertEquals("seguros@example.org", active.entitiesLink)
        assertEquals("PROMOVIAJES", active.discountCode)
    }

    @Test
    fun mapOpensInAMapsApp() = runTest {
        graph.providersRepository.syncProviders()
        val viewModel = viewModel(crudo)

        viewModel.state.test {
            awaitLoaded()
            viewModel.onMapClick()
            assertEquals(FakeMapLauncher.Request(40.3915469207847, -3.73152134198353, "Crudo"), mapLauncher.requests.single())
            assertEquals(EntityDetailViewModel.UiAction.None, viewModel.action.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun withoutAMapsAppOpenStreetMapOpens() = runTest {
        graph.providersRepository.syncProviders()
        mapLauncher.opens = false
        val viewModel = viewModel(crudo)

        viewModel.state.test {
            awaitLoaded()
            viewModel.onMapClick()
            val action = assertIs<EntityDetailViewModel.UiAction.OpenLink>(viewModel.action.value)
            assertTrue(action.url.startsWith("https://www.openstreetmap.org/?mlat=40.3915469207847"))
            viewModel.onActionDone(action)
            assertEquals(EntityDetailViewModel.UiAction.None, viewModel.action.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun webBenefitLinkOpens() = runTest {
        graph.providersRepository.syncProviders()
        graph.env.handler = { respondJson(LOGIN_PERSON_JSON) }
        graph.authRepository.login("persona@example.org", "secret")              // the links need a session
        val viewModel = viewModel(idOf("ASEGURADOS"))

        viewModel.state.test {
            awaitLoaded()
            viewModel.onBenefitLinkClick("https://www.aseguradossolidarios.com/seguros-viaje/")
            assertEquals(
                EntityDetailViewModel.UiAction.OpenLink("https://www.aseguradossolidarios.com/seguros-viaje/"),
                viewModel.action.value,
            )
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun loggedInMemberNumberGoesIntoTheBenefitMail() = runTest {
        graph.providersRepository.syncProviders()
        graph.env.handler = { respondJson(LOGIN_PERSON_JSON) }
        graph.authRepository.login("persona@example.org", "secret")              // member id 1234
        val viewModel = viewModel(crudo)

        viewModel.state.test {
            awaitLoaded()
            viewModel.onBenefitLinkClick("crudosostenible@gmail.com")
            assertEquals(EntityDetailViewModel.UiAction.OpenBenefitMail("crudosostenible@gmail.com", memberId = "1234"), viewModel.action.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun emailBenefitLinkOpensAMailWithoutANumberForAnEntity() = runTest {
        graph.providersRepository.syncProviders()
        graph.env.handler = { respondJson(LOGIN_ENTITY_JSON) }
        graph.authRepository.login("entidad@example.org", "secret")              // member_id null
        val viewModel = viewModel(crudo)

        viewModel.state.test {
            awaitLoaded()
            viewModel.onBenefitLinkClick(" crudosostenible@gmail.com ")
            assertEquals(EntityDetailViewModel.UiAction.OpenBenefitMail("crudosostenible@gmail.com", memberId = null), viewModel.action.value)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun subjectWithAndWithoutTheMemberNumber() {
        assertEquals(Res.string.benefit_request_email_subject, benefitMailSubjectResource("1234"))
        assertEquals(Res.string.benefit_request_email_subject_no_member, benefitMailSubjectResource(null))
        assertEquals(Res.string.benefit_request_email_subject_no_member, benefitMailSubjectResource(" "))
    }

    @Test
    fun invalidBenefitLinkShowsAMessage() = runTest {
        graph.providersRepository.syncProviders()
        graph.env.handler = { respondJson(LOGIN_ENTITY_JSON) }
        graph.authRepository.login("entidad@example.org", "secret")
        val viewModel = viewModel(idOf("Biolibere"))

        viewModel.state.test {
            awaitLoaded()
            viewModel.onBenefitLinkClick("Pregunta en tienda")
            val message = awaitItem().messages.single()
            assertEquals(UiError.Resource(Res.string.invalid_link), message.text)
            assertEquals(EntityDetailViewModel.UiAction.None, viewModel.action.value)
            viewModel.onMessageShown(message.id)
            assertTrue(awaitItem().messages.isEmpty())
        }
    }

    @Test
    fun linkNotOpenedShowsAMessage() = runTest {
        graph.providersRepository.syncProviders()
        val viewModel = viewModel(crudo)

        viewModel.state.test {
            awaitLoaded()
            viewModel.onLinkNotOpened()
            assertEquals(UiError.Resource(Res.string.no_app_to_open_link), awaitItem().messages.single().text)
        }
    }

    @Test
    fun nodeWithoutBadgeHasNoBadgeUrl() = runTest {
        graph.nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))
        graph.providersRepository.syncProviders()

        viewModel(crudo).state.test {
            assertNull(awaitLoaded().balanceBadgeUrl)
        }
    }
}
