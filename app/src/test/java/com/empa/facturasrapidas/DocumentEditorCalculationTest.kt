package com.empa.facturasrapidas

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentEditorCalculationTest {
    @Test fun roundedModeRoundsUnitPriceBeforeCalculatingLineAmount() {
        assertEquals("3.53", lineTotal("1.5", "2.345"))
    }

    @Test fun exactModeCalculatesWithTheFullConfiguredUnitPrice() {
        assertEquals("3.52", lineTotal("1.5", "2.345", false))
    }

    @Test fun exactModeRoundsDerivedLineAmountsToTwoDecimals() {
        assertEquals("125.68", lineTotal("1", "125.678", false))
        assertEquals("251.36", lineTotal("2", "125.678", false))
    }

    @Test fun roundedModeRoundsPriceBeforeMultiplyingQuantity() {
        assertEquals("251.36", lineTotal("2", "125.678", true))
        assertEquals("377.04", lineTotal("3", "125.678", true))
    }

    @Test fun invalidLineInputDoesNotCrashTheEditor() {
        assertEquals("0.00", lineTotal("abc", "2.00"))
        assertEquals("0.00", lineTotal("1", ""))
    }
}
