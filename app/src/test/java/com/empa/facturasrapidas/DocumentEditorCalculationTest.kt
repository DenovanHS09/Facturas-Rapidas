package com.empa.facturasrapidas

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentEditorCalculationTest {
    @Test fun lineAmountUsesExactDecimalAndRoundsHalfUp() {
        assertEquals("3.52", lineTotal("1.5", "2.345"))
    }

    @Test fun invalidLineInputDoesNotCrashTheEditor() {
        assertEquals("0.00", lineTotal("abc", "2.00"))
        assertEquals("0.00", lineTotal("1", ""))
    }
}
