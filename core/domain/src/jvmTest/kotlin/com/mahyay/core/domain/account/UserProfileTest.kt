package com.mahyay.core.domain.account

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserProfileTest {
    private fun parse(s: String) = UserProfile.from(Json.parseToJsonElement(s) as JsonObject)

    @Test fun readsLegacyDocument() {
        val p = parse(
            """
            {"displayName":"أحمد","email":"a@b.c","role":"user",
             "stats":{"points":120,"streak":3,"maxStreak":9,"quranPagesRead":40,"lastQuranPage":41,"lastActivityDate":"2026-12-20T10:00:00Z"},
             "dailyQuran":{"2026-12-20":[39,40],"bad-key":[1],"2026-12-21":[0,605,7,1000,1521,1522]},
             "dailyPrayers":{"2026-12-20":{"fajr":{"status":"early","hasSunnah":true},"dhuhr":{"status":"on_time"},"asr":"oops"}},
             "dailyAzkar":{"2026-12-20":["4lv0gZcgssXXUOl6TMdz",5]}}
            """,
        )
        assertEquals("أحمد", p.displayName)
        assertEquals(120, p.points)
        assertEquals(9, p.maxStreak)
        assertEquals(listOf(39, 40), p.dailyQuran[LocalDate(2026, 12, 20)])
        assertEquals(listOf(7, 1521), p.dailyQuran[LocalDate(2026, 12, 21)])
        assertEquals(2, p.dailyQuran.size)
        assertEquals(mapOf("fajr" to "early", "dhuhr" to "on_time"), p.dailyPrayers[LocalDate(2026, 12, 20)])
        assertEquals(listOf("4lv0gZcgssXXUOl6TMdz"), p.dailyAzkar[LocalDate(2026, 12, 20)])
    }

    @Test fun emptyDocumentHasDefaults() {
        val p = parse("{}")
        assertNull(p.displayName)
        assertEquals(0, p.points)
        assertEquals(1, p.lastQuranPage)
        assertTrue(p.dailyQuran.isEmpty())
    }

    @Test fun dailySunnahCheckedOnly() {
        val p = parse("""{"dailySunnah":{"2026-12-20":{"fajr":{"pre":{"checked":true,"rakats":2}},"dhuhr":{"post":{"checked":false}}}}}""")
        assertEquals(setOf("fajr:pre"), p.dailySunnah[LocalDate(2026, 12, 20)])
    }

    @Test fun dailyRewards() {
        val p = parse("""{"dailyRewards":{"2026-12-20":["nawafil_abc","quran_page_3"]}}""")
        assertEquals(setOf("nawafil_abc", "quran_page_3"), p.dailyRewards[LocalDate(2026, 12, 20)])
    }

    @Test fun adminRole() {
        assertEquals(true, parse("""{"role":"admin"}""").isAdmin)
        assertEquals(false, parse("""{}""").isAdmin)
    }

    @Test fun monthlyHijriPoints() {
        assertEquals(mapOf("1448-09" to 40), parse("""{"monthlyHijriPoints":{"1448-09":40,"x":"bad"}}""").monthlyHijriPoints)
    }

    @Test fun numbersStoredAsDoublesStillRead() {
        assertEquals(15, parse("""{"stats":{"points":15.0}}""").points)
    }
}
