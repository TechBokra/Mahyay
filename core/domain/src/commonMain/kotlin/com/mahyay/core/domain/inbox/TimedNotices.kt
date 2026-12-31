package com.mahyay.core.domain.inbox

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** إشعار إدارة ينتظر موعده على الهاتف. [at] بالمللي ثانية، وصفر = إلغاء. [rev] وقت الحفظ في اللوحة، فلا يغلب قديمٌ جديداً. */
@Serializable
data class TimedNotice(val id: String, val at: Long, val rev: Long, val title: String = "", val body: String = "")

object TimedNotices {
    /** بعد الموعد بأكثر من هذا لا يُعرض: «أصبحنا» لا تصلح عصراً. */
    const val MAX_LATE_MS = 60 * 60 * 1000L
    private const val MAX = 20
    /** الإلغاء يُحفظ يومين، حتى لا تعيده رسالة أقدم تأخرت. */
    private const val KEEP_CANCEL_MS = 2 * 24 * 3600 * 1000L
    private val json = Json { ignoreUnknownKeys = true }
    private val list = ListSerializer(TimedNotice.serializer())

    /** بيانات رسالة FCM كما ترسلها لوحة التحكم (admin.js)، أو null إن لم تكن رسالة موعد. */
    fun parse(data: Map<String, String>): TimedNotice? {
        val id = data["notice.id"]?.takeIf { it.isNotBlank() } ?: return null
        val at = data["notice.at"]?.toLongOrNull() ?: return null
        val rev = data["notice.rev"]?.toLongOrNull() ?: return null
        val title = data["notice.title"].orEmpty()
        if (at < 0 || (at > 0 && title.isBlank())) return null
        return TimedNotice(id, at, rev, title, data["notice.body"].orEmpty())
    }

    private fun decode(raw: String?) = raw?.let { runCatching { json.decodeFromString(list, it) }.getOrNull() }.orEmpty()
    private fun encode(items: List<TimedNotice>) = json.encodeToString(list, items)

    fun apply(raw: String?, msg: TimedNotice): String {
        val old = decode(raw)
        if (old.any { it.id == msg.id && it.rev >= msg.rev }) return encode(old)
        return encode((old.filter { it.id != msg.id } + msg).sortedByDescending { it.rev }.take(MAX))
    }

    class Split(val due: List<TimedNotice>, val waiting: List<TimedNotice>, val rest: String)

    /** [Split.due] يُعرض الآن مرة واحدة، وما فات موعده كثيراً يسقط. */
    fun split(raw: String?, now: Long): Split {
        val all = decode(raw)
        val waiting = all.filter { it.at > now }
        val due = all.filter { it.at in 1..now && now - it.at <= MAX_LATE_MS }.sortedBy { it.at }
        // ما عُرض يبقى كإلغاء، فلا تعرضه رسالة مكررة مرة ثانية.
        val done = all.filter { it.at <= now }.map { TimedNotice(it.id, 0, it.rev) }.filter { now - it.rev < KEEP_CANCEL_MS }
        return Split(due, waiting, encode((waiting + done).sortedByDescending { it.rev }))
    }
}
