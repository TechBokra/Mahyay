package com.mahyay.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

enum class CommercialUse { Allowed, Pending, Denied }

data class Source(
    val id: String,
    val title: String,
    val publisher: String,
    val url: String,
    val license: String,
    val licenseUrl: String,
    val commercialUse: CommercialUse,
    val attribution: String,
)

internal fun JsonObject.requiredString(key: String): String {
    val field = get(key) as? JsonPrimitive
    require(field != null && field.isString && field.content.isNotBlank()) { "Missing or invalid $key" }
    return field.content
}

class SourceRegistry private constructor(private val sources: Map<String, Source>) {
    operator fun get(id: String): Source? = sources[id]

    companion object {
        fun load(): SourceRegistry = parse(bundledRegistry())

        fun parse(json: String): SourceRegistry {
            val rows = Json.parseToJsonElement(json)
            require(rows is JsonArray) { "Expected a source array" }
            val sources = mutableMapOf<String, Source>()
            for ((index, row) in rows.withIndex()) {
                require(row is JsonObject) { "Invalid source at $index" }
                require(row.keys == sourceFields) { "Unexpected source fields at $index" }
                val id = row.requiredString("id")
                require(id == id.trim() && id !in sources) { "Invalid or duplicate source ID: $id" }
                sources[id] = Source(
                    id = id,
                    title = row.requiredString("title"),
                    publisher = row.requiredString("publisher"),
                    url = row.https("url"),
                    license = row.requiredString("license"),
                    licenseUrl = row.https("licenseUrl"),
                    commercialUse = CommercialUse.valueOf(row.requiredString("commercialUse")),
                    attribution = row.requiredString("attribution"),
                )
            }
            return SourceRegistry(sources)
        }

        private val sourceFields = setOf(
            "id", "title", "publisher", "url", "license", "licenseUrl", "commercialUse", "attribution",
        )
        private val hostLabel = Regex("[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?")

        private fun JsonObject.https(key: String): String {
            val value = requiredString(key)
            val authority = value.substringAfter("://").takeWhile { it !in "/?#" }
            val host = authority.substringBefore(':')
            val port = authority.substringAfter(':', "")
            require(
                value.startsWith("https://", ignoreCase = true) &&
                    value.none { it.isWhitespace() || it.isISOControl() || it == '\\' } &&
                    host.split('.').all(hostLabel::matches) &&
                    (':' !in authority || (port.all { it in '0'..'9' } && (port.toIntOrNull() ?: 0) in 1..65535))
            ) { "Invalid HTTPS address in $key" }
            return value
        }
    }
}
