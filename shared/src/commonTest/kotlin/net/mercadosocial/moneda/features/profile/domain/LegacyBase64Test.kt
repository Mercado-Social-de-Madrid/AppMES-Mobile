package net.mercadosocial.moneda.features.profile.domain

import net.mercadosocial.moneda.fixtures.BYTES_0_TO_99_LEGACY_BASE64
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Design D3: the profile image goes as the legacy app sent it (Android `Base64.DEFAULT`). */
class LegacyBase64Test {

    @Test
    fun linesOf76CharactersEachEndingInANewline() {
        val text = legacyBase64(ByteArray(1000) { (it * 7).toByte() })

        assertTrue(text.endsWith("\n"))
        val lines = text.removeSuffix("\n").split("\n")
        assertTrue(lines.dropLast(1).all { it.length == 76 })
        assertTrue(lines.last().length in 1..76)
        assertEquals(1336, lines.joinToString("").length)        // 4 × ceil(1000 / 3)
    }

    @Test
    fun anExactLineStillEndsInANewline() {
        // 57 bytes are exactly 76 characters.
        assertEquals(76 + 1, legacyBase64(ByteArray(57)).length)
    }

    @OptIn(ExperimentalEncodingApi::class)
    @Test
    fun decodesBackToTheBytes() {
        val bytes = ByteArray(1000) { (it * 31).toByte() }
        assertContentEquals(bytes, Base64.Mime.decode(legacyBase64(bytes)))
    }

    @Test
    fun emptyInputIsEmpty() {
        assertEquals("", legacyBase64(ByteArray(0)))
    }

    @Test
    fun sameAsAndroidBase64Default() {
        assertEquals(BYTES_0_TO_99_LEGACY_BASE64, legacyBase64(ByteArray(100) { it.toByte() }))
    }
}
