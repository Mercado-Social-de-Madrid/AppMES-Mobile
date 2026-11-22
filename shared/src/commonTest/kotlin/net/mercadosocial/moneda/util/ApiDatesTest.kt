package net.mercadosocial.moneda.util

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ApiDatesTest {

    @Test
    fun datesAreShownAsDayMonthYear() {
        assertEquals("19/11/2026", formatDate(LocalDateTime(2026, 11, 19, 11, 55)))
        assertEquals("05/01/2024", formatDate(LocalDateTime(2024, 1, 5, 0, 0)))
    }

    @Test
    fun datesWithoutTimeAreShownAsDayMonthYear() {
        assertEquals("31/07/2024", formatDate(LocalDate(2024, 7, 31)))      // an offer's end date
    }

    @Test
    fun apiDatesAreParsed() {
        assertEquals(LocalDateTime(2024, 5, 21, 12, 27, 21, 757_258_000), parseApiDate("2024-05-21T12:27:21.757258"))
        assertEquals(LocalDateTime(2024, 5, 21, 12, 27, 21), parseApiDate("2024-05-21T12:27:21"))
    }

    @Test
    fun unreadableDatesAreNull() {
        assertNull(parseApiDate(""))
        assertNull(parseApiDate("21/05/2024"))
    }

    @Test
    fun apiDatesWithoutTimeAreParsed() {
        assertEquals(LocalDate(2027, 11, 20), parseApiLocalDate("2027-11-20"))
        assertNull(parseApiLocalDate("31/12/2099"))
        assertNull(parseApiLocalDate(""))
    }
}
