package com.mahyay.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** رواية/مصحف صوتي لقارئ: الخادم وقائمة السور المتاحة. */
data class Moshaf(val id: Int, val name: String, val server: String, val surahs: List<Int>) {
    /** رابط ملف السورة: الخادم + رقم السورة بثلاث خانات. */
    fun audioUrl(surah: Int): String {
        require(surah in surahs) { "السورة $surah غير متاحة في هذا المصحف" }
        return server.trimEnd('/') + "/" + surah.toString().padStart(3, '0') + ".mp3"
    }
}

data class Reciter(val id: Int, val name: String, val moshafs: List<Moshaf>)

/**
 * واجهة MP3Quran (الإصدار 3): قائمة القرّاء ومصاحفهم. البيانات تُجلب وقت الاستخدام ولا تُضمَّن.
 * القراءة متسامحة: يُتجاهل القارئ أو المصحف الناقص بدل إسقاط القائمة كلها.
 */
object Mp3Quran {
    const val RECITERS_URL = "https://mp3quran.net/api/v3/reciters?language=ar"
    const val SOURCE_ID = "mp3quran"

    private val json = Json { ignoreUnknownKeys = true }

    fun parseReciters(raw: String): List<Reciter> {
        val root = json.parseToJsonElement(raw).jsonObject
        val list = root["reciters"]?.jsonArray ?: return emptyList()
        return list.mapNotNull { element ->
            val obj = element as? JsonObject ?: return@mapNotNull null
            val id = obj.int("id") ?: return@mapNotNull null
            val name = obj.string("name")?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val moshafs = obj["moshaf"]?.jsonArray?.mapNotNull { m -> parseMoshaf(m as? JsonObject) }.orEmpty()
            if (moshafs.isEmpty()) null else Reciter(id, name, moshafs)
        }.sortedBy { it.name }
    }

    private fun parseMoshaf(obj: JsonObject?): Moshaf? {
        obj ?: return null
        val id = obj.int("id") ?: return null
        val server = obj.string("server")?.takeIf { it.startsWith("https://") } ?: return null
        val surahs = obj.string("surah_list").orEmpty().split(',')
            .mapNotNull { it.trim().toIntOrNull() }.filter { it in 1..114 }.distinct().sorted()
        if (surahs.isEmpty()) return null
        return Moshaf(id, obj.string("name").orEmpty().trim(), server, surahs)
    }

    private fun JsonObject.int(key: String) = this[key]?.jsonPrimitive?.intOrNull
    private fun JsonObject.string(key: String) = this[key]?.jsonPrimitive?.contentOrNull
}
