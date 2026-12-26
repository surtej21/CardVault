package com.example.cardvault

import java.time.YearMonth
import org.junit.Assert.*
import org.junit.Test

class VaultCollectionTest {
    @Test fun expiryIncludesTheWholePrintedMonthAndCrossesYears() {
        val now = YearMonth.of(2026, 12)
        assertEquals(CardAlert.EXPIRED, cardAlert("11/26", now))
        assertEquals(CardAlert.CURRENT, cardAlert("12/2026", now))
        assertEquals(CardAlert.SOON, cardAlert("1 - 27", now))
        assertEquals(CardAlert.SOON, cardAlert("02/27", now))
        assertNull(cardAlert("03/27", now))
        for (invalid in listOf("", "00/27", "13/26", "1/2", "12/202")) {
            assertNull(cardAlert(invalid, now))
        }
    }

    @Test fun searchUsesOnlyIdentifiersAndLastFourDigits() {
        val entry = VaultStore.Entry(
            "id", "Bank", "Example Bank", "", "", "private", "", "", "", "hidden",
            mapOf("Account number" to "1234 5678", "MPIN" to "9999")
        )
        assertTrue(entry.matchesQuery("example"))
        assertTrue(entry.matchesQuery("5678"))
        for (secret in listOf("1234", "9999", "hidden", "private")) {
            assertFalse(entry.matchesQuery(secret))
        }
        val card = entry.copy(kind = "Card", cardholderName = "Alex", cardNumber = "1234 5678", cvv = "999")
        assertTrue(card.matchesQuery("alex"))
        assertTrue(card.matchesQuery("5678"))
        assertFalse(card.matchesQuery("1234"))
        assertFalse(card.matchesQuery("999"))
        val custom = entry.copy(kind = "Custom")
        assertTrue(custom.matchesQuery("mpin"))
        assertFalse(custom.matchesQuery("9999"))
    }

    @Test fun failedWriteDoesNotPublishChanges() {
        val original = VaultStore.Entry("id", "Bank", "Bank", "", "", "", "", "", "", "")
        val session = VaultStore.Session(ByteArray(32), mutableListOf(original))
        val updated = listOf(original.copy(title = "Edited"))
        assertThrows(java.io.IOException::class.java) {
            session.commitEntries(updated) { throw java.io.IOException("Disk full") }
        }
        assertEquals(listOf(original), session.entries)
        session.commitEntries(updated) { assertEquals(listOf(original), session.entries) }
        assertEquals(updated, session.entries)
    }

    @Test fun walletSuffixDoesNotRevealShortNumbers() {
        assertEquals("4286", visibleSuffix("0000 0000 0000 4286"))
        assertEquals("", visibleSuffix("12-34"))
        assertEquals("", visibleSuffix(""))
        assertEquals("0001", visibleSuffix("123-0001"))
    }

    @Test fun compactExpiryAndInvalidDates() {
        assertEquals(YearMonth.of(2029, 9), expiryMonth("0929"))
        assertEquals(YearMonth.of(2029, 9), expiryMonth("092029"))
        assertNull(expiryMonth("1329"))
        assertNull(expiryMonth("09/0000"))
        assertNull(expiryMonth("9/123"))
    }

    @Test fun nextReminderUsesEarliestUpcomingReviewAcrossYearBoundary() {
        val december = YearMonth.of(2026, 12)
        val march = YearMonth.of(2027, 3)
        assertEquals(december.plusMonths(1), nextReview(listOf(march.plusMonths(1), march), december))
        assertEquals(march, nextReview(listOf(march), march.minusMonths(1)))
        assertNull(nextReview(listOf(march, december), march))
        assertNull(nextReview(emptyList(), december))
    }
}
