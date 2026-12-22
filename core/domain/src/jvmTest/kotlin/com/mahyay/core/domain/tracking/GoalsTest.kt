package com.mahyay.core.domain.tracking

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalsTest {
    @Test fun parsesLegacyGoal() {
        val doc = Json.parseToJsonElement(
            """{"title":"هدف الوتر","icon":"🌙","type":"witr_prayer","targetAmount":3,"unit":"ركعة",
                "currentProgress":0,"completedDays":["2027-02-09T22:00:00Z","2027-02-10T22:00:00Z"],
                "status":"active","isHidden":false,"createdAt":"2026-01-01T00:00:00Z"}""",
        ) as JsonObject
        val g = Goal.from("system_witr_prayer", doc, TimeZone.of("Africa/Cairo"))
        assertTrue(g.isDaily)
        assertTrue(g.isSystem)
        assertTrue(g.doneOn(LocalDate(2027, 2, 10)))
        assertTrue(g.doneOn(LocalDate(2027, 2, 11)))
        assertFalse(g.doneOn(LocalDate(2027, 2, 9)))
    }

    @Test fun defaultsForMissingFields() {
        val g = Goal.from("x", JsonObject(emptyMap()), TimeZone.UTC)
        assertEquals("🎯", g.icon)
        assertEquals(1, g.targetAmount)
        assertEquals("active", g.status)
        assertEquals(3, Goal.SYSTEM.size)
    }
}
