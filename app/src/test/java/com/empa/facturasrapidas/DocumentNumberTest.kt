package com.empa.facturasrapidas

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.BigDecimal
import java.math.RoundingMode

class DocumentNumberTest {
    @Test fun decimalTotalsRoundHalfUpToCents() {
        val total = BigDecimal("3").multiply(BigDecimal("1.005")).setScale(2, RoundingMode.HALF_UP)
        assertEquals("3.02", total.toPlainString())
    }

    @Test fun invoiceNumberStartsWithExistingDefaultFormat() {
        assertEquals("FA-000001", com.empa.facturasrapidas.data.local.nextInvoiceNumber(emptyList()))
        assertEquals("FA-000002", com.empa.facturasrapidas.data.local.nextInvoiceNumber(listOf("FA-000001")))
    }

    @Test fun manuallyChosenNumericInvoiceNumberAdvancesNaturally() {
        assertEquals("35", com.empa.facturasrapidas.data.local.nextInvoiceNumber(listOf("FA-000001", "34")))
    }

    @Test fun manuallyChosenPrefixedInvoiceNumberKeepsItsFormat() {
        assertEquals("FAC-000035", com.empa.facturasrapidas.data.local.nextInvoiceNumber(listOf("FAC-000034")))
    }

    @Test fun offerNumberHasItsOwnPrefixAndIndependentSequence() {
        assertEquals("OF-000001", com.empa.facturasrapidas.data.local.nextOfferNumber(emptyList()))
        assertEquals("OF-000003", com.empa.facturasrapidas.data.local.nextOfferNumber(listOf("OF-000001", "OF-000002")))
        assertEquals("OF-000002", com.empa.facturasrapidas.data.local.nextOfferNumber(listOf("OF-000001")))
    }

    @Test fun c3NumberStartsAtOneAndIncrements() {
        assertEquals("C3-000001", com.empa.facturasrapidas.data.local.nextC3Number(emptyList()))
        assertEquals("C3-000002", com.empa.facturasrapidas.data.local.nextC3Number(listOf("C3-000001")))
    }

    @Test fun c3NumberUsesHighestExistingSequenceAfterDeletionGap() {
        assertEquals("C3-000003", com.empa.facturasrapidas.data.local.nextC3Number(listOf("C3-000002")))
        assertEquals("C3-000004", com.empa.facturasrapidas.data.local.nextC3Number(listOf("C3-000001", "C3-000003")))
    }

    @Test fun multipleLinesAreSummedWithoutFloatingPoint() {
        val total = listOf("12.35", "0.10", "8.99").map(::BigDecimal).fold(BigDecimal.ZERO, BigDecimal::add)
        assertEquals("21.44", total.setScale(2, RoundingMode.HALF_UP).toPlainString())
    }
}
