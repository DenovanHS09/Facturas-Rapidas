package com.empa.facturasrapidas.data.local

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * El recargo se decide en cada factura/oferta, nunca por producto ni por cliente.
 * Un porcentaje de cero significa que el documento no lleva recargo.
 */
object BillingRules {
    data class Amounts(
        val subtotal: BigDecimal,
        val surcharge: BigDecimal,
        val total: BigDecimal
    )

    fun parsePercent(value: String): BigDecimal {
        val percent = value.trim().replace(',', '.').toBigDecimalOrNull()
            ?: throw IllegalArgumentException("Introduce un porcentaje de recargo válido.")
        require(percent >= BigDecimal.ZERO) { "El porcentaje no puede ser negativo." }
        return percent
    }

    fun surchargeAmount(base: BigDecimal, percent: BigDecimal): BigDecimal =
        base.multiply(percent).divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)

    fun amounts(lines: List<DocumentLineEntity>): Amounts {
        val subtotal = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.lineTotal.toBigDecimal()) }
        val surcharge = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.surchargeAmount.toBigDecimal()) }
        return Amounts(subtotal.setScale(2, RoundingMode.HALF_UP), surcharge.setScale(2, RoundingMode.HALF_UP), subtotal.add(surcharge).setScale(2, RoundingMode.HALF_UP))
    }

    fun money(value: BigDecimal): String = value.setScale(2, RoundingMode.HALF_UP).toPlainString()
}
