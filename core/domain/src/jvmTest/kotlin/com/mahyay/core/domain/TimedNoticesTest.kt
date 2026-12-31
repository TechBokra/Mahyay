package com.mahyay.core.domain

import com.mahyay.core.domain.inbox.TimedNotice
import com.mahyay.core.domain.inbox.TimedNotices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimedNoticesTest {
    private val t = 1_800_000_000_000L
    private val min = 60_000L
    private fun n(at: Long, rev: Long = t, id: String = "a") = TimedNotice(id, at, rev, "ع", "ن")

    @Test fun parses_what_the_admin_page_sends() {
        val d = mapOf("notice.id" to "a", "notice.at" to "$t", "notice.rev" to "5", "notice.title" to "ع", "notice.body" to "ن")
        assertEquals(TimedNotice("a", t, 5, "ع", "ن"), TimedNotices.parse(d))
        assertEquals(0L, TimedNotices.parse(mapOf("notice.id" to "a", "notice.at" to "0", "notice.rev" to "6"))!!.at)
        assertNull(TimedNotices.parse(mapOf("nav.open" to "inbox")))
        assertNull(TimedNotices.parse(d - "notice.title"))
        assertNull(TimedNotices.parse(d + ("notice.at" to "x")))
    }

    @Test fun waits_then_shows_once() {
        val raw = TimedNotices.apply(null, n(t + 5 * min))
        assertEquals(1, TimedNotices.split(raw, t).waiting.size)
        val s = TimedNotices.split(raw, t + 5 * min)
        assertEquals(1, s.due.size)
        assertTrue(TimedNotices.split(s.rest, t + 6 * min).due.isEmpty())
        // الرسالة نفسها مرة ثانية لا تعرضه من جديد.
        assertTrue(TimedNotices.split(TimedNotices.apply(s.rest, n(t + 5 * min)), t + 6 * min).due.isEmpty())
    }

    @Test fun too_late_is_dropped() {
        assertTrue(TimedNotices.split(TimedNotices.apply(null, n(t)), t + TimedNotices.MAX_LATE_MS + 1).due.isEmpty())
    }

    @Test fun edit_replaces_and_cancel_wins_over_an_older_message() {
        val edited = TimedNotices.apply(TimedNotices.apply(null, n(t + min, 1)), n(t + 9 * min, 2))
        assertEquals(listOf(t + 9 * min), TimedNotices.split(edited, t).waiting.map { it.at })
        val cancelled = TimedNotices.apply(edited, TimedNotice("a", 0, t))
        val s = TimedNotices.split(TimedNotices.apply(cancelled, n(t + 9 * min, 2)), t)
        assertTrue(s.waiting.isEmpty() && s.due.isEmpty())
        // لكن تفعيله من جديد بعد الإلغاء يعمل.
        assertEquals(1, TimedNotices.split(TimedNotices.apply(s.rest, n(t + 9 * min, t + 1)), t).waiting.size)
    }
}
