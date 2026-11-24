package net.mercadosocial.moneda.features.entities.ui

import androidx.lifecycle.SavedStateHandle
import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.entities.data.ProviderEntity
import net.mercadosocial.moneda.features.entities.domain.EntitiesFilter
import net.mercadosocial.moneda.features.entities.domain.MapStyle
import net.mercadosocial.moneda.features.entities.domain.SearchMatch
import net.mercadosocial.moneda.features.entities.domain.SimilarityLevel
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondFixture
import net.mercadosocial.moneda.testutil.respondJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EntitiesViewModelTest : ViewModelTest() {

    private val madrid = Node(id = 2, name = "Madrid", shortname = "mad")
    private val navarra = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu"))

    private val graph = AppGraph().apply { nodesRepository.selectNode(madrid) }
    private var savedState = SavedStateHandle()

    private fun newViewModel() = EntitiesViewModel(
        providersRepository = graph.providersRepository,
        categoriesRepository = graph.categoriesRepository,
        nodesRepository = graph.nodesRepository,
        refreshAllData = graph.refreshAllData,
        mapStyle = mapStyle,
        savedState = savedState,
    )

    private val mapStyle = MapStyle("https://tiles.example.org/styles/test.json")

    private suspend fun ReceiveTurbine<EntitiesViewModel.UiState>.awaitUntil(
        predicate: (EntitiesViewModel.UiState) -> Boolean,
    ): EntitiesViewModel.UiState {
        var state = awaitItem()
        while (!predicate(state)) state = awaitItem()
        return state
    }

    private fun searchRequests() = graph.env.requests.filter {
        it.url.encodedPath.endsWith("/providers/") && !it.url.parameters.isEmpty()
    }

    @Test
    fun loadingWhileTheFirstSyncRunsWithNothingStored() = runTest {
        val started = CompletableDeferred<Unit>()
        graph.env.handler = { started.complete(Unit); awaitCancellation() }
        val viewModel = newViewModel()

        viewModel.state.test {
            val sync = launch { graph.refreshAllData() }
            started.await()
            val state = awaitUntil { it.loading }
            assertTrue(state.entities.isEmpty())
            assertNull(state.error)
            sync.cancelAndJoin()
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun errorWithRetryWhenNothingIsStoredAndTheEntitiesSyncFailed() = runTest {
        graph.env.handler = { request ->
            if (request.url.encodedPath.endsWith("/providers/")) respondJson("{}", HttpStatusCode.NotFound) else respondFixture(request)
        }
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            assertNotNull(awaitUntil { it.error != null }.error)
            graph.env.handler = { request -> respondFixture(request) }
            viewModel.onRetry()
            val state = awaitUntil { it.entities.isNotEmpty() }
            assertNull(state.error)
        }
    }

    @Test
    fun storedEntitiesAreListedInTheSessionOrderWithCategories() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            val state = awaitUntil { it.entities.isNotEmpty() }
            assertEquals(7, state.entities.size)
            assertEquals(24, state.categories.size)
            assertEquals("Alimentación / Bebidas", state.entities.first { it.name == "3 Letras PAN" }.categoriesText)
            assertTrue(state.entities.all { it.searchMatch == null })
            assertFalse(state.isEmpty)
        }
        val order = viewModel.state.value.entities.map { it.id }
        val again = newViewModel()                                         // same saved state: same order
        again.state.test { assertEquals(order, awaitUntil { it.entities.isNotEmpty() }.entities.map { it.id }) }
    }

    @Test
    fun aNewSessionDrawsANewOrder() = runTest {
        graph.refreshAllData()
        val orders = (1..8).map {
            savedState = SavedStateHandle()                                // a cold start: nothing saved
            val viewModel = newViewModel()
            var order = emptyList<String>()
            viewModel.state.test { order = awaitUntil { it.entities.isNotEmpty() }.entities.map { it.id } }
            order
        }.toSet()
        assertTrue(orders.size > 1, "8 sessions all drew the same order")
    }

    @Test
    fun aLocalFilterNeedsNoRequestAndWorksOffline() = runTest {
        graph.refreshAllData()
        graph.env.handler = { throw IllegalStateException("offline") }
        val requests = graph.env.requests.size
        val viewModel = newViewModel()

        viewModel.state.test {
            awaitUntil { it.entities.isNotEmpty() }
            viewModel.onApplyFilter(EntitiesFilter(withBenefits = true))
            val state = awaitUntil { it.filter.withBenefits && it.entities.size < 7 }
            assertEquals(setOf("3 Letras PAN", "Biolibere Supermercado Cooperativo", "12coop"), state.entities.map { it.name }.toSet())
            assertTrue(state.filter.isActive)
            viewModel.onApplyFilter(EntitiesFilter(withBadge = true))
            assertEquals(listOf("Biolibere Supermercado Cooperativo"), awaitUntil { it.filter.withBadge }.entities.map { it.name })
        }
        assertEquals(requests, graph.env.requests.size)
    }

    @Test
    fun aLocalFilterKeepsTheSessionOrder() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            val all = awaitUntil { it.entities.isNotEmpty() }.entities
            viewModel.onApplyFilter(EntitiesFilter(withBenefits = true))
            val filtered = awaitUntil { it.filter.withBenefits }.entities
            assertEquals(all.filter { it.hasActiveBenefit }, filtered)
        }
    }

    @Test
    fun aServerFilterShowsLoadingAndThenTheServerOrderWithMarkers() = runTest {
        graph.refreshAllData()
        val release = CompletableDeferred<Unit>()
        graph.env.handler = { request -> if (!request.url.parameters.isEmpty()) release.await(); respondFixture(request) }
        val viewModel = newViewModel()

        viewModel.state.test {
            awaitUntil { it.entities.isNotEmpty() }
            viewModel.onApplyFilter(EntitiesFilter(text = " pan "))
            assertTrue(awaitUntil { it.loading }.entities.isEmpty())
            release.complete(Unit)
            val state = awaitUntil { !it.loading }
            assertEquals(listOf("Librecoop", "Sirem Wild", "Hola Por Qué", "Agresta"), state.entities.map { it.name })
            assertEquals(SearchMatch(exact = true, level = SimilarityLevel.Low), state.entities.first().searchMatch)
            assertEquals("pan", state.filter.text)
        }
        assertEquals("pan", searchRequests().single().url.parameters["search"])
        assertEquals(7, graph.providersDao.rows.value.size)                  // results are not stored
    }

    @Test
    fun aServerFilterAppliesTheLocalCriteriaToTheResults() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            awaitUntil { it.entities.isNotEmpty() }
            viewModel.onApplyFilter(EntitiesFilter(text = "pan", withBadge = true))
            val state = awaitUntil { it.filter.withBadge && !it.loading }
            assertTrue(state.entities.isEmpty())                            // none of the "pan" results has a badge
            assertTrue(state.isEmpty)
        }
    }

    @Test
    fun aFailedSearchShowsAnErrorAndRetryRepeatsTheSameRequest() = runTest {
        graph.refreshAllData()
        graph.env.handler = { request ->
            if (!request.url.parameters.isEmpty()) respondJson("{}", HttpStatusCode.NotFound) else respondFixture(request)
        }
        val viewModel = newViewModel()
        val categoryId = graph.categoriesRepository.getCategories().first().id

        viewModel.state.test {
            awaitUntil { it.entities.isNotEmpty() }
            viewModel.onApplyFilter(EntitiesFilter(categoryIds = setOf(categoryId)))
            val failed = awaitUntil { it.error != null }
            assertEquals(setOf(categoryId), failed.filter.categoryIds)    // the filter is kept
            graph.env.handler = { request -> respondFixture(request) }
            viewModel.onRetry()
            assertNull(awaitUntil { it.entities.isNotEmpty() }.error)
        }
        assertEquals(2, searchRequests().size)
        assertEquals(searchRequests()[0].url, searchRequests()[1].url)
        assertEquals(categoryId, searchRequests()[1].url.parameters["categories__in"])
    }

    @Test
    fun allCategoriesCheckedIsTheUnfilteredList() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()
        val all = graph.categoriesRepository.getCategories().map { it.id }.toSet()

        viewModel.state.test {
            val unfiltered = awaitUntil { it.entities.isNotEmpty() }.entities
            viewModel.onApplyFilter(EntitiesFilter(categoryIds = all))
            expectNoEvents()
            assertEquals(unfiltered, viewModel.state.value.entities)
            assertFalse(viewModel.state.value.filter.isActive)
        }
        assertTrue(searchRequests().isEmpty())
    }

    @Test
    fun removingTheFilterShowsTheSessionOrderAgain() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            val unfiltered = awaitUntil { it.entities.isNotEmpty() }.entities
            viewModel.onApplyFilter(EntitiesFilter(text = "pan"))
            awaitUntil { it.filter.isActive && !it.loading }
            viewModel.onRemoveFilter()
            val state = awaitUntil { !it.filter.isActive && it.entities.isNotEmpty() }
            assertEquals(unfiltered, state.entities)
        }
    }

    @Test
    fun comingBackToTheTabDoesNotRepeatTheSearch() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            viewModel.onApplyFilter(EntitiesFilter(text = "pan"))
            awaitUntil { it.filter.isActive && it.entities.isNotEmpty() }
            cancelAndIgnoreRemainingEvents()
        }
        viewModel.state.test { awaitUntil { it.entities.isNotEmpty() } }     // collected again
        assertEquals(1, searchRequests().size)
    }

    @Test
    fun aNodeChangeClearsTheFilterAndDrawsANewOrder() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()
        val seedBefore = savedState.get<Long>("seed")

        viewModel.state.test {
            awaitUntil { it.entities.isNotEmpty() }
            viewModel.onApplyFilter(EntitiesFilter(withBadge = true))
            awaitUntil { it.filter.isActive }
            graph.changeNode(navarra)
            val state = awaitUntil { !it.filter.isActive && it.entities.size == 7 }   // Navarra's (same fixture) unfiltered list
            assertFalse(state.loading)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals("/api/v2/nodes/3/providers/", graph.env.requests.last { it.url.encodedPath.endsWith("/providers/") }.url.encodedPath)
        assertNotEquals(seedBefore, savedState.get<Long>("seed"))
    }

    @Test
    fun filterAndSeedAreRestoredFromTheSavedState() = runTest {
        graph.refreshAllData()
        val first = newViewModel()
        first.state.test {
            awaitUntil { it.entities.isNotEmpty() }
            first.onApplyFilter(EntitiesFilter(withBenefits = true))
            awaitUntil { it.filter.withBenefits }
            cancelAndIgnoreRemainingEvents()
        }
        val expected = first.state.value.entities

        val restored = newViewModel()                                        // e.g. after process death
        restored.state.test {
            val state = awaitUntil { it.filter.withBenefits && it.entities.isNotEmpty() }
            assertEquals(expected, state.entities)
        }
    }

    @Test
    fun unreadableSavedFilterIsNoFilter() = runTest {
        savedState["filter"] = "{not json"
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            val state = awaitUntil { it.entities.isNotEmpty() }
            assertFalse(state.filter.isActive)
        }
    }

    @Test
    fun aSyncAddsAnEntityWithoutReorderingTheOthers() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            val before = awaitUntil { it.entities.isNotEmpty() }.entities.map { it.id }
            graph.providersDao.upsert(
                ProviderEntity(
                    id = "new-entity",
                    name = "New",
                    categoryIds = emptyList(),
                    coverImage = null,
                    hasActiveBenefit = false,
                    balanceUrl = null,
                    latitude = null,
                    longitude = null,
                ),
            )
            val after = awaitUntil { it.entities.size == 8 }.entities.map { it.id }
            assertEquals(before, after - "new-entity")
        }
    }

    // --- Map view (U5, design D3) ---

    @Test
    fun startsOnTheList() = runTest {
        val viewModel = newViewModel()
        assertEquals(EntitiesViewModel.EntitiesView.List, viewModel.state.value.view)   // already in the initial state
        graph.refreshAllData()
        viewModel.state.test {
            assertEquals(EntitiesViewModel.EntitiesView.List, awaitUntil { it.entities.isNotEmpty() }.view)
        }
    }

    @Test
    fun theToggleGoesToTheMapAndBack() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            awaitUntil { it.entities.isNotEmpty() }
            viewModel.onToggleView()
            val map = awaitUntil { it.view == EntitiesViewModel.EntitiesView.Map }
            assertEquals(7, map.entities.size)                                // the same entities, on the map
            viewModel.onToggleView()
            awaitUntil { it.view == EntitiesViewModel.EntitiesView.List }
        }
    }

    @Test
    fun theViewIsRestoredFromTheSavedState() = runTest {
        graph.refreshAllData()
        val first = newViewModel()
        first.state.test {
            awaitUntil { it.entities.isNotEmpty() }
            first.onToggleView()
            awaitUntil { it.view == EntitiesViewModel.EntitiesView.Map }
            cancelAndIgnoreRemainingEvents()
        }

        val restored = newViewModel()                                        // e.g. after process death
        assertEquals(EntitiesViewModel.EntitiesView.Map, restored.state.value.view)
        restored.state.test { assertEquals(EntitiesViewModel.EntitiesView.Map, awaitUntil { it.entities.isNotEmpty() }.view) }
    }

    @Test
    fun theMapIsKeptAcrossFiltersAndANodeChange() = runTest {
        graph.refreshAllData()
        val viewModel = newViewModel()

        viewModel.state.test {
            awaitUntil { it.entities.isNotEmpty() }
            viewModel.onToggleView()
            awaitUntil { it.view == EntitiesViewModel.EntitiesView.Map }
            viewModel.onApplyFilter(EntitiesFilter(withBadge = true))
            assertEquals(EntitiesViewModel.EntitiesView.Map, awaitUntil { it.filter.withBadge }.view)
            viewModel.onRemoveFilter()
            assertEquals(EntitiesViewModel.EntitiesView.Map, awaitUntil { !it.filter.isActive && it.entities.size == 7 }.view)
            graph.changeNode(navarra)
            cancelAndIgnoreRemainingEvents()
        }
        assertEquals("/api/v2/nodes/3/providers/", graph.env.requests.last { it.url.encodedPath.endsWith("/providers/") }.url.encodedPath)
        viewModel.state.test {
            assertEquals(EntitiesViewModel.EntitiesView.Map, awaitUntil { it.entities.size == 7 }.view)
        }
    }

    @Test
    fun theMapStyleUrlComesFromTheInstance() = runTest {
        val viewModel = newViewModel()
        assertEquals("https://tiles.example.org/styles/test.json", viewModel.state.value.mapStyleUrl)
        graph.refreshAllData()
        viewModel.state.test {
            assertEquals("https://tiles.example.org/styles/test.json", awaitUntil { it.entities.isNotEmpty() }.mapStyleUrl)
        }
    }
}
