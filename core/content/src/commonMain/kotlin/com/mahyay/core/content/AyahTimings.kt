package com.mahyay.core.content

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** تسجيل له توقيت لكل آية في MP3Quran. [read] رقمه في واجهة التوقيتات، و[folder] مجلد ملفات السور التي قيست عليها. */
data class TimedReciter(val read: Int, val name: String, val folder: String) {
    fun audioUrl(surah: Int): String = folder + surah.toString().padStart(3, '0') + ".mp3"
}

data class AyahTime(val ayah: Int, val startMs: Long, val endMs: Long) {
    val lengthMs: Long get() = endMs - startMs
}

/**
 * توقيت آيات سورة في تسجيل بعينه. يُفحص عند القراءة، ويُرفض كله إن نقصت آية أو تداخلت أو طال الفراغ بين آيتين:
 * تظليل آية بينما يُتلى غيرها خطأ لا يُقبل، والامتناع أهون منه.
 */
class SurahTimings private constructor(val surah: Int, private val ayahs: List<AyahTime>, private val introMs: Long?) {
    val count: Int get() = ayahs.size
    fun of(ayah: Int): AyahTime = ayahs[ayah - 1]

    /** بداية التلاوة المتصلة من [ayah]: الأولى تبدأ من البسملة إن كانت في التسجيل. */
    fun startFrom(ayah: Int): Long = if (ayah == 1) introMs ?: of(1).startMs else of(ayah).startMs

    /** الآية الجارية عند [positionMs]؛ السكتة بين آيتين تُحسب للسابقة. */
    fun at(positionMs: Long): Int {
        var lo = 0
        var hi = ayahs.lastIndex
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (ayahs[mid].startMs <= positionMs) lo = mid else hi = mid - 1
        }
        return ayahs[lo].ayah
    }

    companion object {
        const val MAX_GAP_MS = 8_000L
        private const val MAX_OVERLAP_MS = 250L
        private const val MIN_LENGTH_MS = 300L
        private val json = Json { ignoreUnknownKeys = true }

        fun url(read: Int, surah: Int) = "https://www.mp3quran.net/api/v3/ayat_timing?surah=$surah&read=$read"

        fun parse(raw: String, surah: Int): SurahTimings? {
            val rows = runCatching { json.parseToJsonElement(raw) as JsonArray }.getOrNull() ?: return null
            val byAyah = rows.mapNotNull { row ->
                val o = runCatching { row.jsonObject }.getOrNull() ?: return@mapNotNull null
                val a = o["ayah"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val s = o["start_time"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                val e = o["end_time"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
                AyahTime(a, s, e)
            }.associateBy { it.ayah }
            val n = QuranIndex.ayahCount(surah)
            if (byAyah.keys.any { it > n }) return null
            val list = (1..n).map { byAyah[it] ?: return null }
            if (list.any { it.startMs < 0 || it.lengthMs < MIN_LENGTH_MS }) return null
            val sound = list.zipWithNext().all { (a, b) -> b.startMs - a.endMs in -MAX_OVERLAP_MS..MAX_GAP_MS && b.startMs > a.startMs }
            if (!sound) return null
            return SurahTimings(surah, list, byAyah[0]?.startMs?.takeIf { it <= list[0].startMs })
        }
    }
}

/** ما يفعله المشغّل بعد كل آية. */
enum class AyahMode { RECITE, TEACH }

/** خطوة تلقين: تُتلى [ref] للمرة [round] من [of]، ثم سكتة [pauseMs] يردّد فيها المستخدم (0 = بلا سكتة). */
data class TeachStep(val ref: AyahRef, val round: Int, val of: Int, val pauseMs: Long)

object Teaching {
    val REPEATS = listOf(1, 3, 5, 7)

    /** السكتة بطول الآية وزيادة خُمسها، ليلحق من يردّد بعد القارئ. */
    fun pauseFor(lengthMs: Long): Long = (lengthMs * 6 / 5).coerceIn(1_500, 60_000)

    fun steps(refs: List<AyahRef>, repeats: Int, withPause: Boolean, length: (AyahRef) -> Long): Sequence<TeachStep> = sequence {
        for (ref in refs) for (i in 1..repeats) yield(TeachStep(ref, i, repeats, if (withPause) pauseFor(length(ref)) else 0))
    }
}
