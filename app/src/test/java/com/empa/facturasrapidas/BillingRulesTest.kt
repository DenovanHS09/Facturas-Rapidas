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

    @Test fun exactModePreservesOnlyUnitPricePrecisionWhileCurrencyAmountsStayAtTwoDecimals() {
        val price = BillingRules.precise(BigDecimal("125.678"), false)
        assertEquals("125.678", price.toPlainString())
        val surcharge = BillingRules.surchargeAmount(price, BigDecimal("5.5"))
        assertEquals("6.91", surcharge.toPlainString())
        val amounts = BillingRules.amounts(listOf(line("125.68", "5.5", surcharge.toPlainString())))
        assertEquals("125.68", amounts.subtotal.toPlainString())
        assertEquals("6.91", amounts.surcharge.toPlainString())
        assertEquals("132.59", amounts.total.toPlainString())
    }

    @Test fun roundedModeRoundsUnitPriceBeforeCalculatingCurrencyAmounts() {
        val price = BillingRules.precise(BigDecimal("125.678"), true)
        assertEquals("125.68", price.toPlainString())
        assertEquals("6.91", BillingRules.surchargeAmount(price, BigDecimal("5.5")).toPlainString())
    }

    @Test fun currencyFormattingAlwaysUsesTwoDecimals() {
        assertEquals("125.68", BillingRules.money(BigDecimal("125.678")))
        assertEquals("6.91", BillingRules.money(BigDecimal("6.91229")))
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
