package com.mahyay.core.domain

import com.mahyay.core.model.Prayer
import com.mahyay.core.model.SourcedText
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class PrayerContentTest {
    @Test
    fun noTextUntilM03() {
        Prayer.entries.forEach {
            assertNull(NoPrayerContent.entryText(it))
            assertNull(NoPrayerContent.rawatib(it))
        }
    }

    @Test
    fun textWithoutSourceIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { SourcedText("نص", "", "1") }
        assertThrows(IllegalArgumentException::class.java) { SourcedText("نص", "src", " ") }
    }
}
