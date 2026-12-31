package com.eduresearchhub.app

import org.junit.Assert.assertEquals
import org.junit.Test

class PdfTextLayoutTest {
    @Test
    fun wrapsAtLastWhitespaceBeforeMeasuredBoundary() {
        assertEquals(6, pdfLineBreakIndex("Hello world again", 8))
    }

    @Test
    fun splitsLongWordsWhenNoWhitespaceExists() {
        assertEquals(5, pdfLineBreakIndex("abcdefghij", 5))
    }

    @Test
    fun returnsFullLengthWhenTextFits() {
        assertEquals(5, pdfLineBreakIndex("Hello", 10))
    }

    @Test
    fun handlesSmallAndEmptyInputs() {
        assertEquals(0, pdfLineBreakIndex("", 0))
        assertEquals(1, pdfLineBreakIndex("x", 0))
    }
}
