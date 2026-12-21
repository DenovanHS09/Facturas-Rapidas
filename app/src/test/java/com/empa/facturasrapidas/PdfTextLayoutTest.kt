package com.empa.facturasrapidas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfTextLayoutTest {
    @Test
    fun wrapsByMeasuredWidthWithoutDroppingText() {
        val input = "Observaciones extensas para una factura de prueba"
        val lines = wrapPdfText(input, 12f) { it.length.toFloat() }
        assertTrue(lines.all { it.length <= 12 })
        assertEquals(input, lines.joinToString(" "))
    }

    @Test
    fun splitsVeryLongWordsAndPreservesExplicitParagraphs() {
        val lines = wrapPdfText("ABCDEFGHIJKLMN\\nsegunda línea", 5f) { it.length.toFloat() }
        assertEquals(listOf("ABCDE", "FGHIJ", "KLMN", "segun", "da", "línea"), lines)
    }

    @Test
    fun preservesEmptyParagraphs() {
        assertEquals(listOf("uno", "", "dos"), wrapPdfText("uno\\n\\ndos", 10f) { it.length.toFloat() })
    }
}
