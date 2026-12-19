package com.mahyay.core.domain.hifz

import kotlinx.serialization.json.Json

/** حفظ حالة الحفظ واستعادتها نصاً (JSON). نص تالف أو من نسخة لا تُقرأ يعطي null ولا يُسقط التطبيق. */
object HifzStore {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun encode(state: HifzState): String = json.encodeToString(HifzState.serializer(), state)

    fun decode(raw: String?): HifzState? =
        raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(HifzState.serializer(), it) }.getOrNull() }
}

/** مقطع متصل من سورة واحدة: من آية إلى آية. */
data class AyahSpan(val surah: Int, val from: Int, val to: Int)

object AyahSpans {
    /** يجمع المواضع المتتالية من السورة نفسها، مع حفظ ترتيب الورود. */
    fun of(refs: List<AyahRef>): List<AyahSpan> {
        val out = mutableListOf<AyahSpan>()
        for (r in refs) {
            val last = out.lastOrNull()
            if (last != null && last.surah == r.surah && last.to + 1 == r.ayah) {
                out[out.lastIndex] = last.copy(to = r.ayah)
            } else {
                out += AyahSpan(r.surah, r.ayah, r.ayah)
            }
        }
        return out
    }
}
