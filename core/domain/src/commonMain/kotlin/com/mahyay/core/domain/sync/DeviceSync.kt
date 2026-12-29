package com.mahyay.core.domain.sync

import com.mahyay.core.domain.hifz.AyahRef
import com.mahyay.core.domain.hifz.HifzState
import com.mahyay.core.domain.hifz.HifzStore
import com.mahyay.core.domain.hifz.Memory
import com.mahyay.core.domain.khatma.KhatmaStore
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** قسم في الحساب: محتواه، ورقم إصداره (وقت كتابته بالمللي ثانية). */
data class SyncPart(val data: String, val at: Long)

/** ما عرفه هذا الجهاز عن القسم عند آخر مزامنة. [seen] المحتوى المحلي وقتها، و[at] إصدار الحساب وقتها. */
data class SyncMemo(val seen: String, val at: Long)

sealed interface SyncStep {
    data object Nothing : SyncStep
    /** يُكتب ما في الجهاز إلى الحساب. */
    data class Push(val data: String) : SyncStep
    /** يُكتب ما في الحساب إلى الجهاز. */
    data class Pull(val data: String, val at: Long) : SyncStep
    /** تغيّر الاثنان: [data] في الاثنين، و[backup] ما تُرك من الجهاز (أو null إن لم يُترك شيء). */
    data class Both(val data: String, val backup: String?) : SyncStep
}

/**
 * المزامنة بين أجهزة الشخص نفسه، قسماً قسماً. ما تغيّر في جهة واحدة يُنقل إلى الأخرى كما هو.
 * وإن تغيّرت الجهتان: العلامات والمفضلة تُجمع، والحفظ والورد يبقى منهما ما فيه تقدّم أكثر وتُحفظ نسخة من الآخر على الجهاز.
 * أيام العذر وقضاء رمضان واختيار «أنا» خارج المزامنة عمداً.
 */
enum class SyncSection(val key: String) {
    HIFZ("hifz"), KHATMA("khatma"), MARKS("marks"), BOOKMARK("bookmark"), FAVORITES("favorites");

    fun step(local: String, remote: SyncPart?, memo: SyncMemo?): SyncStep {
        val localChanged = local != memo?.seen.orEmpty()
        val remoteChanged = remote != null && remote.at != (memo?.at ?: 0L)
        return when {
            remote == null -> if (local.isEmpty() || (memo != null && !localChanged)) SyncStep.Nothing else SyncStep.Push(local)
            local == remote.data -> if (remoteChanged) SyncStep.Pull(remote.data, remote.at) else SyncStep.Nothing
            remoteChanged && !localChanged -> SyncStep.Pull(remote.data, remote.at)
            remoteChanged -> both(local, remote.data)
            localChanged -> SyncStep.Push(local)
            else -> SyncStep.Nothing
        }
    }

    private fun both(local: String, remote: String): SyncStep {
        if (local.isEmpty()) return SyncStep.Both(remote, null)
        if (remote.isEmpty()) return SyncStep.Both(local, null)
        return when (this) {
            FAVORITES -> SyncStep.Both((remote.split(',') + local.split(',')).filter { it.isNotBlank() }.distinct().joinToString(","), null)
            MARKS -> SyncStep.Both(mergeMarks(local, remote), null)
            BOOKMARK -> SyncStep.Both(local, null)
            HIFZ -> keep(local, remote) { HifzCompact.unpack(it)?.memories?.size }
            KHATMA -> keep(local, remote) { s -> KhatmaStore.decode(s)?.log?.values?.sumOf { it.size } }
        }
    }

    private fun keep(local: String, remote: String, progress: (String) -> Int?): SyncStep {
        val l = progress(local) ?: return SyncStep.Both(remote, local)
        val r = progress(remote) ?: return SyncStep.Both(local, null)
        return if (l > r) SyncStep.Both(local, null) else SyncStep.Both(remote, local)
    }

    private fun mergeMarks(local: String, remote: String): String {
        fun list(s: String) = runCatching { Json.parseToJsonElement(s) as kotlinx.serialization.json.JsonArray }.getOrNull().orEmpty().mapNotNull { it as? JsonObject }
        fun id(o: JsonObject) = o["s"]?.jsonPrimitive?.contentOrNull + ":" + o["a"]?.jsonPrimitive?.contentOrNull
        val all = LinkedHashMap<String, JsonObject>()
        for (o in list(remote) + list(local)) {
            val note = o["n"]?.jsonPrimitive?.contentOrNull.orEmpty()
            // الملاحظة المكتوبة لا تُمحى بعلامة بلا ملاحظة.
            if (id(o) !in all || note.isNotBlank()) all[id(o)] = o
        }
        return kotlinx.serialization.json.JsonArray(all.values.toList()).toString()
    }

    companion object {
        /** أكبر من هذا لا يُرفع: مستند الحساب محدود، وفيه سجل الصلوات. */
        const val MAX_CHARS = 90_000
    }
}

/** حالة الحفظ مضغوطة: المصحف كله آية آية يتجاوز حد مستند الحساب، والآيات المتتالية بالتواريخ نفسها سطر واحد. */
object HifzCompact {
    fun pack(raw: String): String? {
        val s = HifzStore.decode(raw) ?: return null
        val head = Json.parseToJsonElement(HifzStore.encode(s.copy(memories = emptyList(), pending = emptyList()))).jsonObject
        val runs = mutableListOf<MutableList<Memory>>()
        for (m in s.memories) {
            val p = runs.lastOrNull()?.last()
            if (p != null && p.ref.surah == m.ref.surah && p.ref.ayah + 1 == m.ref.ayah && p.copy(ref = m.ref) == m) runs.last() += m else runs += mutableListOf(m)
        }
        val packed = runs.joinToString(";") { r -> r.first().let { "${it.ref.surah}:${it.ref.ayah}-${r.last().ref.ayah}|${it.learned}|${it.lastReview}|${if (it.reinforce) 1 else 0}" } }
        val pending = s.pending.joinToString(";") { "${it.surah}:${it.ayah}" }
        return JsonObject(head + mapOf("m" to JsonPrimitive(packed), "p" to JsonPrimitive(pending))).toString()
    }

    /** null إن فسد شيء: لا تُقبل خطة ناقصة. */
    fun unpack(data: String): HifzState? = runCatching {
        val o = Json.parseToJsonElement(data).jsonObject
        val base = HifzStore.decode(JsonObject(o - setOf("m", "p")).toString())!!
        val memories = o.getValue("m").jsonPrimitive.content.split(';').filter { it.isNotEmpty() }.flatMap { run ->
            val (span, learned, last, re) = run.split('|')
            val surah = span.substringBefore(':').toInt()
            val (a, b) = span.substringAfter(':').split('-').map { it.toInt() }
            (a..b).map { Memory(AyahRef(surah, it), LocalDate.parse(learned), LocalDate.parse(last), re == "1") }
        }
        val pending = o.getValue("p").jsonPrimitive.content.split(';').filter { it.isNotEmpty() }.map { AyahRef(it.substringBefore(':').toInt(), it.substringAfter(':').toInt()) }
        base.copy(memories = memories, pending = pending)
    }.getOrNull()
}
