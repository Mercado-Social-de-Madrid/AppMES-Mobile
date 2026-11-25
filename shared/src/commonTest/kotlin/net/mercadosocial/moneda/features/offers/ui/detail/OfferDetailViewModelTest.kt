package net.mercadosocial.moneda.features.offers.ui.detail

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondJson
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

/** Spec `offers`, "Offer detail" (stored data, removal while open). */
class OfferDetailViewModelTest : ViewModelTest() {

    private val graph = AppGraph().apply {
        nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))
    }
    private val jabonesMami = "2b221c9c-0bf0-43f6-a257-f7df5f63b1b2"
    private val titeres = "21709e5d-a523-4315-9485-b11c020fa054"            // inactive

    private fun viewModel(id: String) = OfferDetailViewModel(id, graph.offersRepository)

    private suspend fun ReceiveTurbine<OfferDetailViewModel.UiState>.awaitLoaded(): OfferDetailViewModel.UiState {
        var state = awaitItem()
        while (state.loading) state = awaitItem()
        return state
    }

    @Test
    fun startsLoadingThenShowsTheStoredOffer() = runTest {
        graph.offersRepository.syncOffers()

        val viewModel = viewModel(jabonesMami)
        assertTrue(viewModel.state.value.loading)                              // before the first read from storage
        assertFalse(viewModel.state.value.notAvailable)

        viewModel.state.test {
            val state = awaitLoaded()
            assertEquals("Jabones Mami", state.offer?.providerName)
            assertEquals("10%", state.offer?.discountPercentText)
        }
    }

    @Test
    fun anOfferThatIsNotCurrentStillOpens() = runTest {
        graph.offersRepository.syncOffers()

        viewModel(titeres).state.test {
            assertEquals("Cuento para niñ@s a partir de 3 años", awaitLoaded().offer?.title)
        }
    }

    @Test
    fun offerNotStoredIsNotAvailable() = runTest {
        graph.offersRepository.syncOffers()

        viewModel("missing").state.test {
            val state = awaitLoaded()
            assertNull(state.offer)
            assertTrue(state.notAvailable)
        }
    }

    @Test
    fun offerRemovedByASyncWhileOpenBecomesNotAvailable() = runTest {
        graph.offersRepository.syncOffers()

        viewModel(jabonesMami).state.test {
            assertEquals(jabonesMami, awaitLoaded().offer?.id)
            graph.env.handler = { respondJson("[]") }
            graph.offersRepository.syncOffers()
            assertTrue(awaitItem().notAvailable)
        }
    }

    @Test
    fun linkNotOpenedShowsAMessageUntilShown() = runTest {
        graph.offersRepository.syncOffers()
        val viewModel = viewModel(jabonesMami)

        viewModel.state.test {
            awaitLoaded()
            viewModel.onLinkNotOpened()
            val message = awaitItem().messages.single()
            assertEquals(UiError.Resource(Res.string.no_app_to_open_link), message.text)
            viewModel.onMessageShown(message.id)
            assertTrue(awaitItem().messages.isEmpty())
        }
    }

    private fun offerRequests() = graph.env.requests.filter { it.url.encodedPath.matches(Regex(".*/offers/[^/]+/")) }

    @Test
    fun anOfferNotStoredIsFetchedWhileLoadingThenShown() = runTest {
        viewModel(jabonesMami).state.test {
            assertTrue(awaitItem().loading)
            assertEquals(jabonesMami, awaitLoaded().offer?.id)
        }
        assertEquals(listOf("/api/v2/nodes/2/offers/$jabonesMami/"), offerRequests().map { it.url.encodedPath })
        assertEquals(listOf(jabonesMami), graph.offersDao.rows.value.map { it.id }, "now stored on the device")
    }

    @Test
    fun anOfferNotStoredWhileOfflineIsNotAvailable() = runTest {
        graph.env.handler = { throw IOException("offline") }

        viewModel(jabonesMami).state.test {
            assertTrue(awaitLoaded().notAvailable)
        }
    }

    @Test
    fun aStoredOfferIsNotFetched() = runTest {
        graph.offersRepository.syncOffers()
        graph.env.requests.clear()

        viewModel(jabonesMami).state.test { awaitLoaded() }

        assertTrue(offerRequests().isEmpty())
    }

    @Test
    fun aFetchedOfferRemovedLaterBySyncIsNotFetchedAgain() = runTest {
        viewModel(jabonesMami).state.test {
            awaitLoaded()
            graph.offersRepository.deleteAll()
            assertTrue(awaitItem().notAvailable)
            expectNoEvents()
        }
        assertEquals(1, offerRequests().size)
    }

    @Test
    fun aFetchedOfferIsNeverShownAsNotAvailableWhileItIsStored() = runTest {
        graph.offersDao.byIdDelay = 50.milliseconds            // the stored row shows a moment after the write

        viewModel(jabonesMami).state.test {
            var state = awaitItem()
            while (state.offer == null) {
                assertFalse(state.notAvailable, "no \"not available\" between the fetch and the stored row")
                state = awaitItem()
            }
        }
    }
}
