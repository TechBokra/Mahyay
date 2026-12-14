package com.mahyay.core.domain

import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import com.mahyay.core.model.GeoPoint
import com.mahyay.core.model.HijriDate
import com.mahyay.core.model.MinuteAdjustments
import com.mahyay.core.model.Prayer
import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerMethodsConfigTest {
    private val point = GeoPoint(30.0, 31.0)
    private val date = LocalDate(2026, 6, 10)
    private val automatic = CalcSettings(countryCode = "zz")

    private fun row(method: String = "DUBAI", extra: String = "") =
        """{"method":"$method","verified":false,"sourceRef":"fixture"$extra}"""

    private fun file(rows: String) =
        """{"schema":1,"version":"2026-12-13.1","countries":{$rows},"next":true}"""

    private fun config(entry: String): PrayerMethodsConfig {
        val result = PrayerMethodsReader.read(file(""""ZZ":$entry"""))
        assertTrue(result.warnings.toString(), result.warnings.isEmpty())
        return requireNotNull(result.config)
    }

    @Test
    fun readsBoundariesAndIgnoresUnknownFieldsAtEveryLevel() {
        val parsed = config(row(extra = ""","fajrAngle":10,"ishaAngle":25.0,"future":[],
            "adjustments":{"fajr":-15,"isha":15,"unknown":100}"""))
        assertEquals(1, parsed.schema)
        assertEquals("2026-12-13.1", parsed.version)
        val correction = parsed.countries.getValue("ZZ")
        assertEquals(10.0, correction.fajrAngle)
        assertEquals(25.0, correction.ishaAngle)
        assertEquals(MethodAdjustments(fajr = -15, isha = 15), correction.adjustments)
    }

    @Test
    fun invalidRowsWarnIndividuallyAndKeepValidSiblings() {
        val invalid = mapOf(
            "X" to row(), "AAA" to row(), "xy" to row(), "A1" to row(),
            "AA" to row("UNKNOWN"), "AB" to "null", "AC" to "[]",
            "AD" to """{"verified":true,"sourceRef":"test"}""",
            "AE" to """{"method":"DUBAI","sourceRef":"test"}""",
            "AF" to """{"method":"DUBAI","verified":false}""",
            "AG" to row(extra = ""","fajrAngle":9.99"""),
            "AH" to row(extra = ""","ishaAngle":25.1"""),
            "AI" to row(extra = ""","fajrAngle":"18""""),
            "AJ" to row(extra = ""","ishaAngle":null"""),
            "AK" to row(extra = ""","adjustments":{"asr":16}"""),
            "AL" to row(extra = ""","adjustments":{"sunrise":-16}"""),
            "AM" to row(extra = ""","adjustments":{"isha":1.5}"""),
            "AN" to row(extra = ""","adjustments":{"maghrib":"4"}"""),
            "AO" to row(extra = ""","adjustments":false"""),
            "AP" to row().replace("false", "\"false\""),
            "AQ" to row().replace("fixture", " "),
        )
        val rows = invalid.entries.joinToString(",") { (code, value) -> """"$code":$value""" }
        val result = PrayerMethodsReader.read(file("""$rows,"ZZ":${row()}"""))
        assertEquals(setOf("ZZ"), result.config?.countries?.keys)
        assertEquals(invalid.size, result.warnings.size)
        for (code in invalid.keys) {
            assertTrue(code, result.warnings.any { it.startsWith("countries.$code:") })
        }
        assertEquals(CountryMethodTable.entryFor("AE"),
            CountryMethodTable.merged(result.config).single { it.countryCode == "AE" })
    }

    @Test
    fun absentOrBrokenEnvelopePreservesTheBuiltInTableAndTimes() {
        val original = file("")
        val settings = CalcSettings(countryCode = "EG")
        val expected = PrayerTimesCalculator().dayTimes(point, date, settings)
        for (text in listOf(null, "{", "[]", "{}", "null", original.dropLast(1),
            original.replace(":1,", ":2,"), original.replace(":1,", ":\"1\","),
            original.replace("2026-12-13.1", ""), original.replace("{}", "[]"))) {
            val result = PrayerMethodsReader.read(text)
            assertNull(text, result.config)
            assertEquals(text == null, result.warnings.isEmpty())
            assertSame(CountryMethodTable.entries, CountryMethodTable.merged(result.config))
            assertEquals(expected, PrayerTimesCalculator(corrections = result.config).dayTimes(point, date, settings))
        }
    }

    @Test
    fun mergeReplacesOneEntryAddsAnotherAndLeavesManualSelectionAlone() {
        val result = PrayerMethodsReader.read(file(""""EG":${row()},"ZZ":${row("KUWAIT")}"""))
        val parsed = requireNotNull(result.config)
        val merged = CountryMethodTable.merged(parsed)
        assertEquals(CountryMethodTable.entries.size + 1, merged.size)
        val replaced = merged.single { it.countryCode == "EG" }
        assertEquals(CalcMethod.DUBAI, replaced.method)
        assertEquals("fixture", replaced.note)
        assertEquals(false, replaced.verified)
        assertEquals(CalcMethod.EGYPTIAN, CountryMethodTable.methodFor("EG"))
        val calc = PrayerTimesCalculator(corrections = parsed)
        assertEquals(CalcMethod.KUWAIT, calc.resolvedMethod(automatic))
        assertEquals(CalcMethod.DUBAI, calc.resolvedMethod(CalcSettings(countryCode = "eg")))
        assertEquals(CountryMethodTable.DEFAULT, calc.resolvedMethod(CalcSettings()))
        assertEquals(CountryMethodTable.DEFAULT, calc.resolvedMethod(CalcSettings(countryCode = "XX")))
        val manual = automatic.copy(method = CalcMethod.EGYPTIAN)
        assertEquals(PrayerTimesCalculator().dayTimes(point, date, manual), calc.dayTimes(point, date, manual))
    }

    @Test
    fun explicitMinutesReplaceOnlyNamedDefaultsAndPreserveUserOffsets() {
        val parsed = config(row(extra = ""","adjustments":{"dhuhr":5,"asr":0,"maghrib":-1}"""))
        val calc = PrayerTimesCalculator(corrections = parsed)
        val settings = automatic.copy(adjustments = MinuteAdjustments(dhuhr = 2, maghrib = -2))
        val base = PrayerTimesCalculator().dayTimes(point, date, CalcSettings(method = CalcMethod.DUBAI))
        val actual = calc.dayTimes(point, date, settings)
        // Dubai defaults to +3 for these three prayers. Explicit zero removes it.
        val deltas = MinuteAdjustments(dhuhr = 5 - 3 + 2, asr = -3, maghrib = -1 - 3 - 2)
        for (prayer in Prayer.entries) {
            assertEquals(prayer.name, deltas[prayer] * 60L, actual[prayer].epochSeconds - base[prayer].epochSeconds)
        }
        val manual = settings.copy(method = CalcMethod.DUBAI)
        assertEquals(PrayerTimesCalculator().dayTimes(point, date, manual), calc.dayTimes(point, date, manual))
    }

    @Test
    fun anglesChangeOnlyTheCorrespondingTimes() {
        val parsed = config(row("ANGLES_18_18", ""","fajrAngle":15.0,"ishaAngle":16.0"""))
        val base = PrayerTimesCalculator().dayTimes(point, date, CalcSettings(method = CalcMethod.ANGLES_18_18))
        val actual = PrayerTimesCalculator(corrections = parsed).dayTimes(point, date, automatic)
        assertTrue(actual[Prayer.FAJR] > base[Prayer.FAJR])
        assertTrue(actual[Prayer.ISHA] < base[Prayer.ISHA])
        for (prayer in listOf(Prayer.SUNRISE, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB)) {
            assertEquals(base[prayer], actual[prayer])
        }
    }

    @Test
    fun explicitIshaAngleOverridesEvenRamadanInterval() {
        val ramadan = HijriCalendar { HijriDate(1448, 9, 12) }
        val interval = config(row("UMM_AL_QURA"))
        val angle = config(row("UMM_AL_QURA", ""","ishaAngle":16"""))
        val plain = PrayerTimesCalculator(ramadan, interval).dayTimes(point, date, automatic)
        assertEquals(7200L, plain[Prayer.ISHA].epochSeconds - plain[Prayer.MAGHRIB].epochSeconds)
        val adjusted = PrayerTimesCalculator(ramadan, angle).dayTimes(point, date, automatic)
        assertTrue(adjusted[Prayer.ISHA] != plain[Prayer.ISHA])
        assertEquals(PrayerTimesCalculator(corrections = angle).dayTimes(point, date, automatic), adjusted)
        assertEquals(plain[Prayer.FAJR], adjusted[Prayer.FAJR])
    }

    private fun assertRejectedWhole(text: String) {
        val result = PrayerMethodsReader.read(text)
        assertNull(result.config)
        assertEquals(1, result.warnings.size)
        assertTrue(result.warnings.single(), result.warnings.single().startsWith("Invalid prayer methods file"))
    }

    @Test
    fun unquotedValueAnywhereRejectsWholeFile() {
        assertRejectedWhole("""{"schema":1,"version":"v","countries":{"EG":${row()}},"extra":oops}""")
        assertRejectedWhole("""{"schema":1,"version":"v","countries":{"EG":${row(extra = ""","note":tru""")}}}""")
        assertRejectedWhole("""{"schema":1,"version":"v","countries":{"EG":${row()}}} trailing""")
        assertRejectedWhole("""{"schema":1,"version":"v","countries":{"EG":${row()},}}""")
    }

    @Test
    fun validUnknownFieldIsStillIgnored() {
        val r = PrayerMethodsReader.read("""{"schema":1,"version":"v","countries":{"EG":${row()}},"extra":{"a":[1,2.5,true,null,"x\u0041"]}}""")
        assertTrue(r.warnings.toString(), r.warnings.isEmpty())
        assertEquals(CalcMethod.DUBAI, r.config!!.countries.getValue("EG").method)
    }

    @Test
    fun duplicateCountryRejectsWholeFileInEitherOrder() {
        assertRejectedWhole("""{"schema":1,"version":"v","countries":{"EG":${row()},"EG":${row("NOPE")}}}""")
        assertRejectedWhole("""{"schema":1,"version":"v","countries":{"EG":${row("NOPE")},"EG":${row()}}}""")
    }

    @Test
    fun duplicateKeyAtAnyLevelRejectsWholeFile() {
        assertRejectedWhole("""{"schema":1,"schema":1,"version":"v","countries":{}}""")
        assertRejectedWhole("""{"schema":1,"version":"v","countries":{"EG":${row(extra = ""","adjustments":{"isha":1,"isha":2}""")}}}""")
    }
}
