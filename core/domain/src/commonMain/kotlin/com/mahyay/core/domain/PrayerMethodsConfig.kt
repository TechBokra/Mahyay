package com.mahyay.core.domain

import com.mahyay.core.model.CalcMethod
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

data class PrayerMethodsConfig(
    val schema: Int,
    val version: String,
    val countries: Map<String, PrayerMethodCorrection>,
)

data class PrayerMethodCorrection(
    val method: CalcMethod,
    val verified: Boolean,
    val sourceRef: String,
    val fajrAngle: Double? = null,
    val ishaAngle: Double? = null,
    val adjustments: MethodAdjustments = MethodAdjustments(),
)

/** Null inherits the method's minutes. Zero explicitly removes its adjustment. */
data class MethodAdjustments(
    val fajr: Int? = null,
    val sunrise: Int? = null,
    val dhuhr: Int? = null,
    val asr: Int? = null,
    val maghrib: Int? = null,
    val isha: Int? = null,
)

data class PrayerMethodsResult(val config: PrayerMethodsConfig?, val warnings: List<String>)

object PrayerMethodsReader {
    private val codePattern = Regex("[A-Z]{2}")
    private val integer = Regex("-?(0|[1-9][0-9]*)")
    private val number = Regex("-?(0|[1-9][0-9]*)([.][0-9]+)?([eE][+-]?[0-9]+)?")

    fun read(text: String?): PrayerMethodsResult {
        if (text == null) return PrayerMethodsResult(null, emptyList())
        StrictJson.problem(text)?.let { return PrayerMethodsResult(null, listOf("Invalid prayer methods file: $it")) }
        val warnings = mutableListOf<String>()
        val config = try {
            val root = Json.parseToJsonElement(text) as? JsonObject ?: errorIn("root")
            val schema = root["schema"]?.intValue("schema") ?: errorIn("schema")
            require(schema == 1) { "Unsupported schema" }
            val version = root.requiredText("version")
            val countries = root["countries"] as? JsonObject ?: errorIn("countries")
            val valid = mutableMapOf<String, PrayerMethodCorrection>()
            for ((code, value) in countries) {
                try {
                    require(codePattern.matches(code)) { "Expected two uppercase letters" }
                    valid[code] = (value as? JsonObject ?: errorIn("entry")).correction()
                } catch (e: IllegalArgumentException) {
                    warnings += "countries.$code: ${e.message}"
                }
            }
            PrayerMethodsConfig(schema, version, valid)
        } catch (e: IllegalArgumentException) {
            return PrayerMethodsResult(null, listOf("Invalid prayer methods file: ${e.message}"))
        }
        return PrayerMethodsResult(config, warnings)
    }

    private fun JsonObject.correction(): PrayerMethodCorrection {
        val name = requiredText("method")
        val method = CalcMethod.entries.firstOrNull { it.name == name } ?: errorIn("method")
        val verified = (this["verified"] as? JsonPrimitive)?.takeUnless { it.isString }
            ?.content?.toBooleanStrictOrNull() ?: errorIn("verified")
        val minutes = this["adjustments"]?.let { it as? JsonObject ?: errorIn("adjustments") }
        fun adjustment(key: String): Int? = minutes?.get(key)?.let {
            val field = "adjustments.$key"
            it.intValue(field).takeIf { value -> value in -15..15 } ?: errorIn(field)
        }
        return PrayerMethodCorrection(
            method = method,
            verified = verified,
            sourceRef = requiredText("sourceRef"),
            fajrAngle = angle("fajrAngle"),
            ishaAngle = angle("ishaAngle"),
            adjustments = MethodAdjustments(
                fajr = adjustment("fajr"), sunrise = adjustment("sunrise"),
                dhuhr = adjustment("dhuhr"), asr = adjustment("asr"),
                maghrib = adjustment("maghrib"), isha = adjustment("isha"),
            ),
        )
    }

    private fun JsonObject.requiredText(key: String): String =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString && it.content.isNotBlank() }
            ?.content ?: errorIn(key)

    private fun JsonObject.angle(key: String): Double? = this[key]?.let {
        it.numericText(key, number).toDoubleOrNull()?.takeIf { value -> value in 10.0..25.0 }
            ?: errorIn(key)
    }

    private fun JsonElement.intValue(key: String): Int =
        numericText(key, integer).toIntOrNull() ?: errorIn(key)

    private fun JsonElement.numericText(key: String, pattern: Regex): String =
        (this as? JsonPrimitive)?.takeIf { !it.isString && pattern.matches(it.content) }
            ?.content ?: errorIn(key)

    private fun errorIn(field: String): Nothing = throw IllegalArgumentException("Invalid $field")
}
