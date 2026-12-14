package com.empa.facturasrapidas

import com.empa.facturasrapidas.data.local.BillingRules
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class BillingRulesTest {
    @Test fun zeroPercentMeansNoSurcharge() {
        assertEquals(BigDecimal("0.00"), BillingRules.surchargeAmount(BigDecimal("125.50"), BillingRules.parsePercent("0")))
    }

    @Test fun invoiceCanChooseFivePointFivePercent() {
        assertEquals(BigDecimal("5.50"), BillingRules.surchargeAmount(BigDecimal("100"), BillingRules.parsePercent("5.5")))
    }

    @Test fun invoiceCanChooseEightPercent() {
        assertEquals(BigDecimal("8.00"), BillingRules.surchargeAmount(BigDecimal("100"), BillingRules.parsePercent("8")))
    }

    @Test fun commaDecimalSeparatorIsAccepted() {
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
}
