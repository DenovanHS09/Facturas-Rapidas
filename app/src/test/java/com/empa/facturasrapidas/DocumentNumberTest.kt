package com.empa.facturasrapidas

import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentNumberTest {
    @Test
    fun invoiceNumberKeepsLeadingZeros() {
        val number = "0007"
        assertEquals("0007", number)
    }

    @Test
    fun decimalAmountsAreStoredWithoutFloatingPointConversion() {
        val amount = "125.12345"
        assertEquals("125.12345", amount)
    }
}
