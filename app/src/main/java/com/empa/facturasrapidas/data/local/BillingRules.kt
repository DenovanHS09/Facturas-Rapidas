package com.empa.facturasrapidas.data.local

import java.math.BigDecimal
import java.math.RoundingMode

/** Reglas monetarias comunes para facturas y ofertas. */
object BillingRules {
    data class Amounts(val subtotal: BigDecimal, val surcharge: BigDecimal, val total: BigDecimal)

    fun parsePercent(value: String): BigDecimal {
        val percent = value.trim().replace(',', '.').toBigDecimalOrNull()
            ?: throw IllegalArgumentException("Introduce un porcentaje de recargo válido.")
        require(percent >= BigDecimal.ZERO) { "El porcentaje no puede ser negativo." }
        return percent
    }

    fun precise(value: BigDecimal, roundToTwoDecimals: Boolean): BigDecimal =
        if (roundToTwoDecimals) value.setScale(2, RoundingMode.HALF_UP) else value

    fun surchargeAmount(base: BigDecimal, percent: BigDecimal, roundToTwoDecimals: Boolean = true): BigDecimal {
        val amount = base.multiply(percent).divide(BigDecimal("100"))
        return precise(amount, roundToTwoDecimals)
    }

    fun amounts(lines: List<DocumentLineEntity>, roundToTwoDecimals: Boolean = true): Amounts {
        val subtotal = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.lineTotal.toBigDecimal()) }
        val surcharge = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.surchargeAmount.toBigDecimal()) }
        return Amounts(precise(subtotal, roundToTwoDecimals), precise(surcharge, roundToTwoDecimals),
            precise(subtotal.add(surcharge), roundToTwoDecimals))
    }

    fun money(value: BigDecimal, roundToTwoDecimals: Boolean = true): String =
        precise(value, roundToTwoDecimals).toPlainString()
}
