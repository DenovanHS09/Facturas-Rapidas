package com.empa.facturasrapidas

import com.empa.facturasrapidas.data.local.BillingRules
import com.empa.facturasrapidas.data.local.DocumentLineEntity
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class BillingRulesTest {
    @Test fun zeroPercentMeansNoSurcharge() {
        assertEquals(BigDecimal("0.00"), BillingRules.surchargeAmount(BigDecimal("125.50"), BillingRules.parsePercent("0")))
    }

    @Test fun invoiceLinesCanUseDifferentPercentagesAndZeroTogether() {
        val lines = listOf(
            line("1000.00", "8", "80.00"),
            line("500.00", "5.5", "27.50"),
            line("200.00", "0", "0.00")
        )
        val amounts = BillingRules.amounts(lines)
        assertEquals("1700.00", amounts.subtotal.toPlainString())
        assertEquals("107.50", amounts.surcharge.toPlainString())
        assertEquals("1807.50", amounts.total.toPlainString())
    }

    @Test fun exactModePreservesConfiguredDecimalsAndSurchargePrecision() {
        val base = BillingRules.precise(BigDecimal("125.678"), false)
        assertEquals("125.678", base.toPlainString())
        assertEquals("6.91229", BillingRules.surchargeAmount(base, BigDecimal("5.5"), false).toPlainString())
    }

    @Test fun roundedModeUsesTwoDecimalsForPriceAndSurcharge() {
        val price = BillingRules.precise(BigDecimal("125.678"), true)
        assertEquals("125.68", price.toPlainString())
        assertEquals("6.91", BillingRules.surchargeAmount(price, BigDecimal("5.5"), true).toPlainString())
    }

    @Test fun exactModeTotalsKeepPrecision() {
        val amounts = BillingRules.amounts(listOf(line("125.678", "0", "0")), false)
        assertEquals("125.678", amounts.subtotal.toPlainString())
        assertEquals("125.678", amounts.total.toPlainString())
    }

    @Test fun exactModeIncludesUnroundedSurchargeInTheFinalTotal() {
        val amounts = BillingRules.amounts(listOf(line("125.678", "5.5", "6.91229")), false)
        assertEquals("125.678", amounts.subtotal.toPlainString())
        assertEquals("6.91229", amounts.surcharge.toPlainString())
        assertEquals("132.59029", amounts.total.toPlainString())
    }

    @Test fun commaDecimalSeparatorIsAcceptedForEachLine() {
        assertEquals(BigDecimal("5.50"), BillingRules.surchargeAmount(BigDecimal("100"), BillingRules.parsePercent("5,5")))
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativePercentIsRejected() {
        BillingRules.parsePercent("-1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidPercentIsRejected() {
        BillingRules.parsePercent("abc")
    }

    private fun line(base: String, percent: String, surcharge: String) = DocumentLineEntity(
        id = percent + base, documentId = "doc", documentType = "FACTURA", productId = null,
        description = "Producto", quantity = "1", unitPrice = base, lineTotal = base,
        surchargePercent = percent, surchargeAmount = surcharge
    )
}
