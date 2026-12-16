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

    /** Los importes derivados siempre se expresan como moneda con dos decimales. */
    fun surchargeAmount(base: BigDecimal, percent: BigDecimal): BigDecimal =
        base.multiply(percent).divide(BigDecimal("100")).setScale(2, RoundingMode.HALF_UP)

    fun amounts(lines: List<DocumentLineEntity>): Amounts {
        val subtotal = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.lineTotal.toBigDecimal()) }
            .setScale(2, RoundingMode.HALF_UP)
        val surcharge = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.surchargeAmount.toBigDecimal()) }
            .setScale(2, RoundingMode.HALF_UP)
        return Amounts(subtotal, surcharge, subtotal.add(surcharge).setScale(2, RoundingMode.HALF_UP))
    }

    fun money(value: BigDecimal): String = value.setScale(2, RoundingMode.HALF_UP).toPlainString()
}
