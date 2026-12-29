package com.mahyay.core.domain.tracking

import org.junit.Assert.assertEquals
import org.junit.Test

class PointsTest {
    @Test
    fun percentRoundsAndNeverClaimsCompletionEarly() {
        assertEquals(33, percent(1, 3))
        assertEquals(67, percent(2, 3))
        assertEquals(99, percent(603, 604))
        assertEquals(0, percent(1, 604))
        assertEquals(100, percent(5, 4))
        assertEquals(0, percent(0, 4))
    }
}
