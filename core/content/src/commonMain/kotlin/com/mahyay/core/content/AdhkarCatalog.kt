package com.mahyay.core.content

import com.mahyay.core.model.SourcedText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

data class AdhkarChapter(val id: String, val number: Int, val title: String)

data class AdhkarEntry(
    val id: String,
    val chapterNumber: Int,
    val order: Int,
    val text: SourcedText,
    val repetitions: Int,
    val audio: String? = null,
    /** تخريج الذكر أو فضله كما ورد في مصدره، يُعرض تحت النص. */
    val note: String? = null,
)

enum class AdhkarSection { MORNING, EVENING, SLEEP, AFTER_PRAYER, WAKING }

/** The public reader validates the entire file before exposing any chapter or entry. */
class AdhkarCatalog private constructor(
    val chapters: List<AdhkarChapter>,
    val entries: List<AdhkarEntry>,
    val sections: Map<AdhkarSection, List<String>>,
) {
    companion object {
        fun forDisplay(json: String): AdhkarCatalog = checked(json, SourceRegistry.load())

        internal fun checked(json: String, registry: SourceRegistry): AdhkarCatalog {
            val catalog = parse(json)
            val guard = ContentGuard(registry)
            require(guard.violations(catalog.entries.map { it.text }).isEmpty())
            return catalog
        }

        internal fun parse(json: String): AdhkarCatalog {
            val data = Json.parseToJsonElement(json).record("chapters", "entries", "sections")
            val chapters = data.array("chapters").map {
                val row = it.record("id", "number", "title")
                AdhkarChapter(row.identifier(), row.positive("number"), row.requiredString("title"))
            }.sortedBy { it.number }
            val chapterIds = chapters.map { it.id }.toSet()
            val numbers = chapters.map { it.number }.toSet()
            require(chapters.isNotEmpty() && chapters.size == chapterIds.size && numbers.size == chapters.size)

            val entries = data.array("entries").map {
                val row = it.record("id", "chapterNumber", "order", "text", "repetitions", optional = setOf("audio", "note"))
                val text = row.getValue("text").record("text", "sourceId", "reference")
                AdhkarEntry(
                    id = row.identifier(),
                    chapterNumber = row.positive("chapterNumber"),
                    order = row.positive("order"),
                    text = SourcedText(text.requiredString("text"), text.requiredString("sourceId"), text.requiredString("reference")),
                    repetitions = row.positive("repetitions"),
                    audio = if (row["audio"] == null || row["audio"] == JsonNull) null else row.requiredString("audio"),
                    note = if (row["note"] == null || row["note"] == JsonNull) null else row.requiredString("note"),
                )
            }.sortedWith(compareBy(AdhkarEntry::chapterNumber, AdhkarEntry::order))
            require(entries.map { it.chapterNumber }.toSet() == numbers)
            require(entries.distinctBy { it.id }.size == entries.size)
            require(entries.distinctBy { it.chapterNumber to it.order }.size == entries.size)

            val sections = data.getValue("sections")
            require(sections is JsonObject && sections.keys == AdhkarSection.entries.map { it.name }.toSet())
            val groups = AdhkarSection.entries.associateWith { section ->
                val ids = sections.array(section.name).map {
                    require(it is JsonPrimitive && it.isString && it.content in chapterIds)
                    it.content
                }
                require(ids.size == ids.distinct().size)
                ids
            }
            return AdhkarCatalog(chapters, entries, groups)
        }

        private fun JsonElement.record(vararg fields: String, optional: Set<String> = emptySet()): JsonObject {
            require(this is JsonObject)
            val required = fields.toSet()
            require(keys.containsAll(required) && (keys - required).all { it in optional })
            return this
        }

        private fun JsonObject.array(key: String): JsonArray {
            val items = get(key)
            require(items is JsonArray)
            return items
        }

        private fun JsonObject.identifier(): String = requiredString("id").also { require(it == it.trim()) }

        private fun JsonObject.positive(key: String): Int {
            val value = get(key)
            require(value is JsonPrimitive && !value.isString)
            return requireNotNull(value.intOrNull).also { require(it > 0) }
        }
    }
}
