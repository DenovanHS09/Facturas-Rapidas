package com.empa.facturasrapidas.data.local

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.util.Locale

/**
 * Reglas comerciales iniciales de EMPA. El porcentaje explícito del producto
 * tiene prioridad; -1 significa aplicar las reglas automáticas.
 */
object BillingRules {
    data class Amounts(
        val subtotal: BigDecimal,
        val surcharge: BigDecimal,
        val total: BigDecimal
    )

    fun surchargePercent(client: ClientEntity?, product: ProductEntity?): BigDecimal {
        val explicit = product?.surchargePercent?.replace(',', '.')?.toBigDecimalOrNull()
        if (explicit != null && explicit >= BigDecimal.ZERO) return explicit

        val clientText = normalize(listOfNotNull(client?.name, client?.category).joinToString(" "))
        val productText = normalize(product?.name.orEmpty())

        if (clientText.contains("DONACION") || clientText.contains("PMA")) return BigDecimal.ZERO
        if (productText.contains("DONACION") || productText.contains("PMA")) return BigDecimal.ZERO
        if (productText.contains("LECHE ENTERA") ||
            listOf("ARROZ", "FRIJOL", "FRIJOLES", "GRANO", "GRANOS").any(productText::contains)
        ) return BigDecimal("8")

        if (clientText.contains("COMERCIO") && clientText.contains("CANASTA BASICA")) {
            return BigDecimal("5.5")
        }
        return BigDecimal.ZERO
    }

    fun amounts(lines: List<DocumentLineEntity>): Amounts {
        val subtotal = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.lineTotal.toBigDecimal()) }
        val surcharge = lines.fold(BigDecimal.ZERO) { acc, line -> acc.add(line.surchargeAmount.toBigDecimal()) }
        return Amounts(money(subtotal), money(surcharge), money(subtotal.add(surcharge)))
    }

    fun money(value: BigDecimal): String = value.setScale(2, RoundingMode.HALF_UP).toPlainString()

    private fun normalize(value: String): String = Normalizer.normalize(value.uppercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
}
