package com.empa.facturasrapidas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import java.math.BigDecimal
import org.junit.Test

class PdfTextLayoutTest {
    @Test
    fun resolvesMissingPdfTotalFromStoredSubtotalAndSurcharge() {
        assertEquals(BigDecimal("127.55"), PdfExporter.resolvePdfAmount("", BigDecimal("125.40").add(BigDecimal("2.15"))))
        assertEquals(BigDecimal("125.40"), PdfExporter.resolvePdfAmount("125.40", BigDecimal("125.39")))
    }

    @Test
    fun wrapsByMeasuredWidthWithoutDroppingText() {
        val input = "Observaciones extensas para una factura de prueba"
        val lines = wrapPdfText(input, 14f) { it.length.toFloat() }
        assertTrue(lines.all { it.length <= 14 })
        assertEquals(input, lines.joinToString(" "))
    }

    @Test
    fun splitsVeryLongWordsAndPreservesExplicitParagraphs() {
        val lines = wrapPdfText("ABCDEFGHIJKLMN\nsegunda línea", 5f) { it.length.toFloat() }
        assertEquals(listOf("ABCDE", "FGHIJ", "KLMN", "segun", "da", "línea"), lines)
    }

    @Test
    fun preservesEmptyParagraphs() {
        assertEquals(listOf("uno", "", "dos"), wrapPdfText("uno\n\ndos", 10f) { it.length.toFloat() })
    }
}
