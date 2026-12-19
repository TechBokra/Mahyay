package com.mahyay.core.content

import org.junit.Assert.assertEquals
import org.junit.Test

class AyahMarksTest {
    @Test
    fun roundTripKeepsNotesAndOrder() {
        val marks = mapOf(AyahRef(2, 255) to "آية الكرسي", AyahRef(1, 1) to "")
        val raw = AyahMarks.encode(marks)
        assertEquals(marks, AyahMarks.decode(raw))
        assertEquals(raw.indexOf("\"s\":1") < raw.indexOf("\"s\":2"), true)
    }

    @Test
    fun brokenOrInvalidInputIsIgnored() {
        assertEquals(emptyMap<AyahRef, String>(), AyahMarks.decode("not json"))
        assertEquals(emptyMap<AyahRef, String>(), AyahMarks.decode(null))
        assertEquals(mapOf(AyahRef(1, 7) to ""), AyahMarks.decode("""[{"s":1,"a":7},{"s":1,"a":8},{"s":115,"a":1}]"""))
    }
}
