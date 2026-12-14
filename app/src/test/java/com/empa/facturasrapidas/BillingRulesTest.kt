package com.empa.facturasrapidas

import com.empa.facturasrapidas.data.local.BillingRules
import com.empa.facturasrapidas.data.local.ClientEntity
import com.empa.facturasrapidas.data.local.ProductEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class BillingRulesTest {
    private fun product(name: String, surcharge: String = "-1") =
        ProductEntity("p", "001", name, "KG", "10", surcharge)

    @Test fun donationAndPmaHaveNoSurcharge() {
        assertEquals("0", BillingRules.surchargePercent(ClientEntity("c", "Cliente PMA"), product("Leche entera")).stripTrailingZeros().toPlainString())
        assertEquals("0", BillingRules.surchargePercent(ClientEntity("c", "Comercio"), product("Producto DONACION")).stripTrailingZeros().toPlainString())
    }

    @Test fun wholeMilkRiceAndBeansUseEightPercent() {
        val client = ClientEntity("c", "Comercio Banes")
        listOf("LECHE ENTERA", "ARROZ", "FRIJOLES").forEach { name ->
            assertEquals("8", BillingRules.surchargePercent(client, product(name)).stripTrailingZeros().toPlainString())
        }
    }

    @Test fun basicBasketCommerceUsesFivePointFivePercent() {
        val client = ClientEntity("c", "Comercio Banes", category = "COMERCIO CANASTA BASICA")
        assertEquals("5.5", BillingRules.surchargePercent(client, product("Producto general")).stripTrailingZeros().toPlainString())
    }

    @Test fun explicitProductRateOverridesAutomaticRules() {
        val client = ClientEntity("c", "Comercio Banes")
        assertEquals("3", BillingRules.surchargePercent(client, product("LECHE ENTERA", "3")).stripTrailingZeros().toPlainString())
    }
}
