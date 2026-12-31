package com.eduresearchhub.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DraftIdGeneratorTest {
    @Test
    fun returnsTimestampWhenUnused() {
        val used = mutableSetOf(10L, 20L)
        assertEquals(100L, nextAvailableDraftId(used, 100L))
        assertTrue(100L in used)
    }

    @Test
    fun advancesUntilAnUnusedIdIsFound() {
        val used = mutableSetOf(100L, 101L, 102L)
        assertEquals(103L, nextAvailableDraftId(used, 100L))
        assertTrue(103L in used)
    }

    @Test
    fun neverReturnsZeroOrNegativeIds() {
        val used = mutableSetOf<Long>()
        assertEquals(1L, nextAvailableDraftId(used, 0L))
        assertEquals(2L, nextAvailableDraftId(used, -50L))
    }

    @Test
    fun wrapsSafelyAtLongMaximum() {
        val used = mutableSetOf(Long.MAX_VALUE)
        assertEquals(1L, nextAvailableDraftId(used, Long.MAX_VALUE))
    }
}
