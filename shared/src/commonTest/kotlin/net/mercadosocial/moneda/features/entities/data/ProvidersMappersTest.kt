package net.mercadosocial.moneda.features.entities.data

import net.mercadosocial.moneda.features.categories.data.CategoryResponse
import net.mercadosocial.moneda.features.categories.data.toDbCategory
import net.mercadosocial.moneda.features.categories.data.toDomainCategory
import net.mercadosocial.moneda.features.entities.domain.SearchMatch
import net.mercadosocial.moneda.features.entities.domain.SimilarityLevel
import net.mercadosocial.moneda.fixtures.CATEGORIES_JSON
import net.mercadosocial.moneda.fixtures.PROVIDERS_JSON
import net.mercadosocial.moneda.fixtures.PROVIDERS_SEARCH_JSON
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Characterization of the legacy list rules (`EntitiesAdapter`, `Entity.isSearchResult`) on live data. */
class ProvidersMappersTest {

    private val response = testJson.decodeFromString<List<ProviderResponse>>(PROVIDERS_JSON)
    private val categories = testJson.decodeFromString<List<CategoryResponse>>(CATEGORIES_JSON)
        .mapIndexed { index, item -> item.toDbCategory(position = index).toDomainCategory() }
    private val rows = response.toDbProviders()
    private fun row(name: String) = rows.first { it.name.startsWith(name) }
    private val mediaUrl = testApiEndpoint.mediaUrl

    @Test
    fun inactiveEntitiesAreDropped() {
        assertEquals(8, response.size)
        assertEquals(7, rows.size)
        assertTrue(rows.none { it.name.startsWith("Barainca") })
    }

    @Test
    fun missingIsActiveCountsAsActive() {
        assertEquals(1, listOf(ProviderResponse(id = "x", name = "X", isActive = null)).toDbProviders().size)
    }

    @Test
    fun coverIsTheFirstGalleryPhotoInApiOrder() {
        assertEquals("photos/2ca4e731-97e6-4766-9a43-80c20037ae11.jpeg", row("3 Letras PAN").coverImage)
    }

    @Test
    fun withoutGalleryPhotosTheCoverIsTheProfileImage() {
        assertTrue(row("A3CALLES").coverImage!!.startsWith("entities/"))     // gallery with `photos: []`
    }

    @Test
    fun withoutImagesThereIsNoCover() {
        assertNull(row("ASOCIACIÓN EMPATIA").coverImage)                      // gallery null, blank profile image
        assertNull(row("12coop").coverImage)                                  // empty gallery, blank profile image
    }

    @Test
    fun blankGalleryPhotoIsSkipped() {
        val entity = ProviderResponse(
            id = "x",
            name = "X",
            gallery = GalleryResponse(photos = listOf(PhotoResponse(photo = " "), PhotoResponse(photo = "photos/b.jpg"))),
            profileImage = "entities/p.jpg",
        )
        assertEquals("photos/b.jpg", entity.toDbProvider().coverImage)
    }

    @Test
    fun relativeImagePathsGetTheMediaUrlAndAbsoluteOnesAreKept() {
        val relative = row("3 Letras PAN").toDomainProvider(categories, mediaUrl).coverImageUrl
        assertEquals("${TEST_BASE_URL}media/photos/2ca4e731-97e6-4766-9a43-80c20037ae11.jpeg", relative)
        val absolute = row("3 Letras PAN").copy(coverImage = "https://cdn.example.org/x.jpg").toDomainProvider(categories, mediaUrl)
        assertEquals("https://cdn.example.org/x.jpg", absolute.coverImageUrl)
    }

    @Test
    fun activeBenefit() {
        assertTrue(row("3 Letras PAN").hasActiveBenefit)
        assertFalse(row("Altekio").hasActiveBenefit)                         // no benefit
        assertFalse(row("Anarres").hasActiveBenefit)                         // benefit with active: false
        assertTrue(ProviderResponse(id = "x", name = "X", benefit = BenefitResponse(active = null)).toDbProvider().hasActiveBenefit)
    }

    @Test
    fun badge() {
        assertEquals("${TEST_BASE_URL}2/balance/00042", row("Biolibere").balanceUrl)
        assertNull(row("Altekio").balanceUrl)
        assertNull(ProviderResponse(id = "x", name = "X", balanceUrl = "").toDbProvider().balanceUrl)
    }

    @Test
    fun categoriesAreJoinedInTheEntitysOrderAndUnknownIdsAreDropped() {
        val biolibere = row("Biolibere")
        assertEquals(3, biolibere.categoryIds.size)                         // the unknown id is stored…
        assertEquals(
            "Alimentación / Bebidas, Desarrollo Comunitario",              // …but not shown
            biolibere.toDomainProvider(categories, mediaUrl).categoriesText,
        )
        assertEquals(
            "Consultoría, Desarrollo Comunitario, Educación / Empleo",
            row("Altekio").toDomainProvider(categories, mediaUrl).categoriesText,
        )
    }

    @Test
    fun noKnownCategoryMeansAnEmptyLine() {
        assertEquals("", row("12coop").toDomainProvider(categories, mediaUrl).categoriesText)
        assertEquals("", row("Altekio").toDomainProvider(emptyList(), mediaUrl).categoriesText)
    }

    @Test
    fun coordinatesAreKept() {
        val entity = response.first()
        assertEquals(entity.latitude, row("3 Letras PAN").latitude)
        assertEquals(entity.longitude, row("3 Letras PAN").longitude)
    }

    @Test
    fun storedEntitiesHaveNoSearchMatch() {
        assertNull(row("3 Letras PAN").toDomainProvider(categories, mediaUrl).searchMatch)
    }

    @Test
    fun searchMatchNeedsBothExactMatchAndSimilarity() {
        val results = testJson.decodeFromString<List<ProviderResponse>>(PROVIDERS_SEARCH_JSON)
            .filter { it.isListed }
            .map { it.toDomainProvider(categories, mediaUrl) }

        assertEquals(listOf("Librecoop", "Sirem Wild", "Hola Por Qué", "Agresta"), results.map { it.name })
        assertEquals(
            listOf(
                SearchMatch(exact = true, level = SimilarityLevel.Low),
                SearchMatch(exact = false, level = SimilarityLevel.Medium),
                SearchMatch(exact = false, level = SimilarityLevel.Low),
                null,                                                        // similarity: null
            ),
            results.map { it.searchMatch },
        )
        assertNull(ProviderResponse(id = "x", name = "X", exactMatch = true).toSearchMatch())
        assertEquals(
            SearchMatch(exact = false, level = SimilarityLevel.Unknown),
            ProviderResponse(id = "x", name = "X", exactMatch = false, similarity = 0.4).toSearchMatch(),
        )
    }

    @Test
    fun similarityLevels() {
        assertEquals(
            listOf(SimilarityLevel.Low, SimilarityLevel.Medium, SimilarityLevel.High, SimilarityLevel.Unknown, SimilarityLevel.Unknown),
            listOf("low", "medium", "high", "other", null).map(SimilarityLevel::fromApi),
        )
    }
}
