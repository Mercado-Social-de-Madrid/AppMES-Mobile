package net.mercadosocial.moneda.features.home.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class VersionNotesTest {

    @Test
    fun notesAreNewestFirstWithUniqueVersionCodes() {
        val codes = versionNotes.map { it.versionCode }

        assertEquals(codes.sortedDescending(), codes)
        assertEquals(codes.distinct(), codes)
    }
}
