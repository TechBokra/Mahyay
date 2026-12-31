package com.mahyay.app.adhan

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdhanLevelTest {
    @Test fun `each press lowers it and five presses silence it`() {
        val l = AdhanLevel()
        var last = l.gain
        assertEquals(1f, last)
        repeat(4) { l.step(-1); assertTrue(l.gain < last && l.gain > 0f); last = l.gain }
        l.step(-1)
        assertEquals(0, l.level)
        l.step(-1)
        assertEquals(0, l.level)
    }

    @Test fun `never louder than the phone's alarm volume`() {
        val l = AdhanLevel(); l.step(1)
        assertEquals(1f, l.gain)
    }
}
