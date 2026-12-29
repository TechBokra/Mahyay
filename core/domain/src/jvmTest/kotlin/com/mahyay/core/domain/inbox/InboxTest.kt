package com.mahyay.core.domain.inbox

import com.mahyay.core.domain.inbox.Inbox.pruned
import org.junit.Assert.assertEquals
import org.junit.Test

class InboxTest {
    private val day = 24L * 3600 * 1000
    private fun item(id: String, at: Long) = InboxItem(id, "t$id", at = at)

    @Test
    fun newestFirstWithoutDeletedOrOld() {
        val now = 100 * day
        val seen = Inbox.visible(listOf(item("a", now - day), item("old", now - 31 * day), item("x", now)), listOf(item("r", now - 1)), InboxState(deleted = setOf("x")), now)
        assertEquals(listOf("r", "a"), seen.map { it.id })
    }

    @Test
    fun addKeepsOneCopyAndTheCap() {
        var raw: String? = null
        repeat(60) { raw = Inbox.add(raw, item("$it", it.toLong())) }
        raw = Inbox.add(raw, item("59", 59))
        assertEquals(Inbox.MAX, Inbox.decode(raw).size)
        assertEquals("59", Inbox.decode(raw).first().id)
    }

    @Test
    fun badInputIsEmptyAndStateIsPruned() {
        assertEquals(emptyList<InboxItem>(), Inbox.decode("{x"))
        assertEquals(emptyList<InboxItem>(), Inbox.decode("""[{"id":"","title":"a","at":1}]"""))
        assertEquals(null, Inbox.state(null))
        assertEquals(InboxState(setOf("a"), setOf("b")), InboxState(setOf("a", "z"), setOf("b", "y")).pruned(setOf("a", "b")))
    }

    @Test
    fun readsWhatTheSenderWrites() {
        val raw = """[{"id":"n1-1798550000000","title":"تذكير","body":"نص","at":1798550000000}]"""
        assertEquals(listOf(InboxItem("n1-1798550000000", "تذكير", "نص", 1798550000000)), Inbox.decode(raw))
    }
}
