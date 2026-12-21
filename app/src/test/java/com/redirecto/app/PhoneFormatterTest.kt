package com.redirecto.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Calendar

class PhoneFormatterTest {
    @Test
    fun assumesIndiaPrefixForLocal10DigitNumbers() {
        assertEquals("919876543210", PhoneFormatter.normalizeForWhatsApp("9876543210"))
        assertEquals("919876543210", PhoneFormatter.normalizeForWhatsApp("98765 43210"))
        assertEquals("919876543210", PhoneFormatter.normalizeForWhatsApp("98765-43210"))
    }

    @Test
    fun handlesLeadingTrunkZero() {
        assertEquals("919876543210", PhoneFormatter.normalizeForWhatsApp("098765 43210"))
        assertEquals("912226543210", PhoneFormatter.normalizeForWhatsApp("022-2654-3210"))
    }

    @Test
    fun doesNotDoublePrefixNumbersAlreadyContaining91() {
        assertEquals("919876543210", PhoneFormatter.normalizeForWhatsApp("+91 98765 43210"))
        assertEquals("919876543210", PhoneFormatter.normalizeForWhatsApp("919876543210"))
        assertEquals("919876543210", PhoneFormatter.normalizeForWhatsApp("+91 09876543210"))
        assertEquals("919876543210", PhoneFormatter.normalizeForWhatsApp("9109876543210"))
    }

    @Test
    fun leavesOtherCountriesIntact() {
        assertEquals("14155550199", PhoneFormatter.normalizeForWhatsApp("+1 (415) 555-0199"))
        assertEquals("442079460958", PhoneFormatter.normalizeForWhatsApp("+44 20 7946 0958"))
        assertEquals("442079460958", PhoneFormatter.normalizeForWhatsApp("0044 20 7946 0958"))
        assertEquals("14155550199", PhoneFormatter.normalizeForWhatsApp("14155550199"))
    }

    @Test
    fun returnsNullForPrivateUnknownShortOrNonDialableInputs() {
        assertNull(PhoneFormatter.normalizeForWhatsApp(null))
        assertNull(PhoneFormatter.normalizeForWhatsApp(""))
        assertNull(PhoneFormatter.normalizeForWhatsApp("   "))
        assertNull(PhoneFormatter.normalizeForWhatsApp("-1"))
        assertNull(PhoneFormatter.normalizeForWhatsApp("-2"))
        assertNull(PhoneFormatter.normalizeForWhatsApp("Private number"))
        assertNull(PhoneFormatter.normalizeForWhatsApp("Unknown"))
        assertNull(PhoneFormatter.normalizeForWhatsApp("Restricted"))
        assertNull(PhoneFormatter.normalizeForWhatsApp("*#06#"))
        assertNull(PhoneFormatter.normalizeForWhatsApp("112"))
    }

    @Test
    fun formatsDateHeadersAccurately() {
        val now = localMillis(2026, 12, 21, 18, 0)
        assertEquals("Today", Formatters.dateHeader(localMillis(2026, 12, 21, 9, 0), now))
        assertEquals("Yesterday", Formatters.dateHeader(localMillis(2026, 12, 20, 23, 59), now))
        assertEquals("18 Dec 2026", Formatters.dateHeader(localMillis(2026, 12, 18, 10, 30), now))
    }

    @Test
    fun formatsDurationsCleanly() {
        assertEquals("0s", Formatters.duration(0))
        assertEquals("42s", Formatters.duration(42))
        assertEquals("1m", Formatters.duration(60))
        assertEquals("3m 12s", Formatters.duration(192))
        assertEquals("1h", Formatters.duration(3600))
        assertEquals("1h 04m", Formatters.duration(3840))
    }

    private fun localMillis(year: Int, month1Based: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month1Based - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
