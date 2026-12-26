package com.example.cardvault

import com.example.cardvault.CardVisuals.CardBrand
import org.junit.Assert.assertEquals
import org.junit.Test

class CardBrandTest {
    private fun checkPrefixes(expected: CardBrand, vararg prefixes: String) {
        prefixes.forEach { prefix ->
            assertEquals(prefix, expected, CardVisuals.detectBrand(prefix))
        }
    }

    @Test fun mastercardStartsAndEndsAtExactBinBoundaries() {
        checkPrefixes(CardBrand.MASTERCARD, "510000", "559999", "222100", "272099", "2221-00", "2720 99")
        checkPrefixes(CardBrand.VAULT, "509999", "560000", "222099", "272100", "279999")
    }

    @Test fun specificDiscoverPrefixesTakePrecedenceOverBroadRupayRange() {
        checkPrefixes(CardBrand.DISCOVER, "601100", "601199", "644000", "649999")
        checkPrefixes(CardBrand.RUPAY, "508123", "606100", "607999", "652100", "652299", "810000", "829999")
    }

    @Test fun ambiguousIncompleteAndMalformedNumbersStayNeutral() {
        checkPrefixes(CardBrand.VAULT, "650000", "652099", "652300", "622126", "622925", "999999",
            "", "4", "6011", "41xx1111", "40000000000000000000")
    }

    @Test fun normalizesCommonSeparatorsForLocalEstimates() {
        checkPrefixes(CardBrand.VISA, "4111 11", "4111-1111-1111-1111")
        checkPrefixes(CardBrand.AMEX, "3412 34", "37 1234")
    }
}
