package com.mahyay.core.domain.sync

import com.mahyay.core.domain.hifz.AyahRef
import com.mahyay.core.domain.hifz.CatchUp
import com.mahyay.core.domain.hifz.DoseUnit
import com.mahyay.core.domain.hifz.HifzPlan
import com.mahyay.core.domain.hifz.HifzScope
import com.mahyay.core.domain.hifz.HifzState
import com.mahyay.core.domain.hifz.HifzStore
import com.mahyay.core.domain.hifz.Memory
import com.mahyay.core.domain.khatma.KhatmaState
import com.mahyay.core.domain.khatma.KhatmaStore
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceSyncTest {
    private val d = LocalDate(2026, 12, 29)
    private val fav = SyncSection.FAVORITES

    @Test
    fun oneSidedChangesMoveAcross() {
        assertEquals(SyncStep.Push("a"), fav.step("a", null, null))
        assertEquals(SyncStep.Nothing, fav.step("", null, null))
        assertEquals(SyncStep.Pull("a,b", 5), fav.step("", SyncPart("a,b", 5), null))
        assertEquals(SyncStep.Pull("a,b", 9), fav.step("a", SyncPart("a,b", 9), SyncMemo("a", 5)))
        assertEquals(SyncStep.Push("a"), fav.step("a", SyncPart("a,b", 5), SyncMemo("a,b", 5))) // حذف محلي ينتقل
        assertEquals(SyncStep.Nothing, fav.step("a", SyncPart("a", 5), SyncMemo("a", 5)))
    }

    @Test
    fun anotherPersonsDeviceDataIsNotPushed() {
        // حساب جديد على جهاز فيه بيانات غيره: تُعرف كما هي ولا تُرفع حتى تتغيّر.
        assertEquals(SyncStep.Nothing, fav.step("a", null, SyncMemo("a", 0)))
        assertEquals(SyncStep.Pull("z", 3), fav.step("a", SyncPart("z", 3), SyncMemo("a", 0)))
    }

    @Test
    fun favoritesAndMarksAreJoinedWhenBothChanged() {
        assertEquals(SyncStep.Both("a,b,c", null), fav.step("a,c", SyncPart("a,b", 9), SyncMemo("a", 5)))
        val l = """[{"s":2,"a":255,"n":""},{"s":18,"a":10,"n":"محلي"}]"""
        val r = """[{"s":2,"a":255,"n":"ملاحظة"},{"s":36,"a":1,"n":""}]"""
        val out = (SyncSection.MARKS.step(l, SyncPart(r, 9), SyncMemo("[]", 5)) as SyncStep.Both).data
        assertTrue("ملاحظة" in out && "محلي" in out && "\"s\":36" in out)
    }

    private fun khatma(vararg pages: Int) = KhatmaStore.encode(KhatmaState(d, 30, log = mapOf(d to pages.toList())))

    @Test
    fun theFurtherPlanWinsAndTheOtherIsBackedUp() {
        val less = khatma(1, 2)
        val more = khatma(1, 2, 3, 4)
        assertEquals(SyncStep.Both(more, less), SyncSection.KHATMA.step(less, SyncPart(more, 9), SyncMemo("x", 5)))
        assertEquals(SyncStep.Both(more, null), SyncSection.KHATMA.step(more, SyncPart(less, 9), SyncMemo("x", 5)))
        assertEquals(SyncStep.Both(more, "{bad"), SyncSection.KHATMA.step("{bad", SyncPart(more, 9), SyncMemo("x", 5)))
    }

    @Test
    fun aWholeMushafOfMemoriesFitsAndComesBackExactly() {
        val counts = com.mahyay.core.domain.hifz.MadinahIndex
        var n = 0
        val memories = (1..114).flatMap { s -> (1..counts.ayahCount(s)).map { a -> n++; Memory(AyahRef(s, a), d.plus(n / 5, DateTimeUnit.DAY), d.plus(n / 20, DateTimeUnit.DAY), n % 97 == 0) } }
        val state = HifzState(HifzPlan(HifzScope.Amma, DoseUnit.AYAH, 5, setOf(1, 2, 3), CatchUp.EXTEND), d, memories, listOf(AyahRef(78, 6), AyahRef(78, 7)), 2)
        val packed = HifzCompact.pack(HifzStore.encode(state))!!
        assertTrue("${packed.length}", packed.length < SyncSection.MAX_CHARS)
        assertEquals(state, HifzCompact.unpack(packed))
        assertNull(HifzCompact.unpack(packed.replaceFirst("|", "?")))
        assertNull(HifzCompact.pack("{bad"))
    }
}
