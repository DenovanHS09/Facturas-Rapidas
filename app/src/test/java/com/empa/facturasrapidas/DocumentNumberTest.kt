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

    @Test fun multipleLinesAreSummedWithoutFloatingPoint() {
        val total = listOf("12.35", "0.10", "8.99").map(::BigDecimal).fold(BigDecimal.ZERO, BigDecimal::add)
        assertEquals("21.44", total.setScale(2, RoundingMode.HALF_UP).toPlainString())
    }
}
