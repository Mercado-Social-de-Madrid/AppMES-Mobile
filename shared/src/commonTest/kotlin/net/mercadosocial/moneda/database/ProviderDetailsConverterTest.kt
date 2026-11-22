package net.mercadosocial.moneda.database

import net.mercadosocial.moneda.features.entities.data.ProviderDetails
import net.mercadosocial.moneda.features.entities.data.ProviderResponse
import net.mercadosocial.moneda.features.entities.data.toProviderDetails
import net.mercadosocial.moneda.fixtures.PROVIDER_DETAILS_JSON
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ProviderDetailsConverterTest {

    private val converter = ProviderDetailsConverter()

    @Test
    fun roundTrip() {
        testJson.decodeFromString<List<ProviderResponse>>(PROVIDER_DETAILS_JSON).map { it.toProviderDetails() }.forEach { details ->
            assertEquals(details, converter.toDetails(converter.fromDetails(details)))
        }
        assertEquals(ProviderDetails(), converter.toDetails(converter.fromDetails(ProviderDetails())))
    }

    @Test
    fun nullStaysNull() {
        assertNull(converter.fromDetails(null))
        assertNull(converter.toDetails(null))
    }

    @Test
    fun unknownAndMissingFieldsDecode() {
        assertEquals(ProviderDetails(email = "a@b.org"), converter.toDetails("""{"email":"a@b.org","addedLater":1}"""))
    }

    @Test
    fun unreadableJsonIsNull() {
        assertNull(converter.toDetails("not json"))
        assertNull(converter.toDetails("""{"photos":"not a list"}"""))
    }
}
