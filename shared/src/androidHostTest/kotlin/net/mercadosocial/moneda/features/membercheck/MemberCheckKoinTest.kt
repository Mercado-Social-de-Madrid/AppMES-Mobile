package net.mercadosocial.moneda.features.membercheck

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.auth.data.LoginResponse
import net.mercadosocial.moneda.features.auth.data.toStoredAccount
import net.mercadosocial.moneda.features.membercheck.data.MemberCheckRemoteDS
import net.mercadosocial.moneda.features.membercheck.data.MemberCheckRepository
import net.mercadosocial.moneda.features.membercheck.ui.MemberCheckViewModel
import net.mercadosocial.moneda.fixtures.LOGIN_ENTITY_JSON
import net.mercadosocial.moneda.fixtures.MEMBER_STATUS_ACTIVE_JSON
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testJson
import net.mercadosocial.moneda.viewModelsModule
import org.koin.core.parameter.parametersOf
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The real `viewModelsModule` definition of [MemberCheckViewModel] takes its two String parameters by position (city,
 * then member id); resolving them by type could swap them or fail on a null (crash seen on 2026-11-24).
 */
class MemberCheckKoinTest : ViewModelTest() {

    @Test
    fun parametersArePassedByPosition() = runTest {
        val graph = AppGraph()
        graph.env.handler = { respondJson(MEMBER_STATUS_ACTIVE_JSON) }
        val entity = testJson.decodeFromString<LoginResponse>(LOGIN_ENTITY_JSON).data!!.toStoredAccount("entidad@example.org")!!
        graph.authRepository.storeSession("TEST_API_KEY", entity)
        val koin = koinApplication {
            modules(
                module {
                    single { graph.authRepository }
                    single { MemberCheckRepository(MemberCheckRemoteDS(graph.env.client)) }
                },
                viewModelsModule,
            )
        }.koin

        val viewModel = koin.get<MemberCheckViewModel> { parametersOf("ara", "1234") }

        viewModel.state.test {
            var state = awaitItem()
            while (state !is MemberCheckViewModel.UiState.Result) state = awaitItem()
            assertEquals("1234", state.memberId)
        }
        val url = graph.env.requests.single { "member_status" in it.url.encodedPath }.url.toString()
        assertTrue(url.endsWith("member_status/?city=ara&member_id=1234"), url)
    }
}
