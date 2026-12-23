package com.mahyay.core.domain.tracking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreRestTest {
    private fun str(s: String) = """{"stringValue":"$s"}"""
    private fun int(n: Int) = """{"integerValue":"$n"}"""

    @Test fun nawafilListBecomesBundleShape() {
        val raw = """{"documents":[{"name":"projects/p/databases/(default)/documents/nawafil_items/AbC",
          "fields":{"type":${str("prayer")},"title":${str("الوتر")},"points":${int(5)},"isActive":{"booleanValue":true},
          "order":${int(0)},"evidence":${str("د")},"prayerTime":${str("\uF0B7بعد العشاء")}}}]}"""
        val c = NawafilContent.parse(FirestoreRest.nawafilFromRest(raw))
        val item = c.items.single()
        assertEquals("AbC", item.id)
        assertEquals("nawafil_AbC", item.rewardId)
        assertEquals("بعد العشاء", item.prayerTime)
    }

    private fun sunnahDoc(desc: String, rakats: Int, updatedAt: String) = """{"fields":{"prayerTracking":{"mapValue":{"fields":{
        "sunan":{"mapValue":{"fields":{"dhuhr":{"mapValue":{"fields":{"post":{"mapValue":{"fields":{
          "rakats":${int(rakats)},"rewardPoints":${int(5)},"description":${str(desc)},"updatedAt":{"timestampValue":"$updatedAt"}}}}}}},
          "asr":{"mapValue":{"fields":{"pre":{"mapValue":{"fields":{"rakats":${int(4)},"rewardPoints":${int(5)},"description":${str("عصر2")},"updatedAt":{"timestampValue":"2027-01-05T00:00:00Z"}}}}}}}}}},
        "fadlAlSalah":{"mapValue":{"fields":{"fajr":{"mapValue":{"fields":{"text":${str("ف")}}}}}}}}}}}}"""

    private val bundled = """{"sunan":{"dhuhr":{"post":{"rakats":2,"rewardPoints":5,"description":"مراجَع","snapshotAt":"2026-08-28T14:12:38.923Z"}},
        "asr":{"pre":{"rakats":4,"rewardPoints":5,"description":"عصر","recommendedOnly":true,"snapshotAt":"2026-06-18T10:53:31.503Z"}}},"fadl":{}}"""

    @Test fun olderRemoteDoesNotUndoReview() {
        val merged = SunanContent.parse(FirestoreRest.mergeSunan(bundled, sunnahDoc("قديم", 4, "2026-08-28T14:12:38.923Z")))
        val post = merged.forPrayer("dhuhr").single()
        assertEquals(2, post.rakats)
        assertEquals("مراجَع", post.description)
        assertEquals("ف", merged.fadl("fajr"))
    }

    @Test fun newerRemoteWinsAndKeepsLocalTags() {
        val merged = SunanContent.parse(FirestoreRest.mergeSunan(bundled, sunnahDoc("جديد", 2, "2027-01-02T00:00:00Z")))
        assertEquals("جديد", merged.forPrayer("dhuhr").single().description)
        val asr = merged.forPrayer("asr").single()
        assertEquals("عصر2", asr.description)
        assertTrue(asr.recommendedOnly)
    }

    @Test fun removedRemotelyIsDropped() {
        val doc = """{"fields":{"prayerTracking":{"mapValue":{"fields":{"sunan":{"mapValue":{"fields":{"asr":{"mapValue":{"fields":{}}}}}}}}}}}"""
        val merged = SunanContent.parse(FirestoreRest.mergeSunan(bundled, doc))
        assertTrue(merged.forPrayer("asr").isEmpty())
        assertFalse(merged.forPrayer("dhuhr").isEmpty())
    }
}
