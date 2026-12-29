package com.mahyay.core.domain.inbox

import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** إشعار في صندوق التطبيق. [at] بالمللي ثانية. [open] شاشة يفتحها، أو null. */
@Serializable
data class InboxItem(val id: String, val title: String, val body: String = "", val at: Long, val kind: String = NEWS, val open: String? = null) {
    companion object {
        const val NEWS = "news"
        const val REMINDER = "reminder"
    }
}

/** ما قرأه المستخدم وما حذفه على هذا الجهاز. null في التخزين = أول مرة. */
@Serializable
data class InboxState(val read: Set<String> = emptySet(), val deleted: Set<String> = emptySet())

/**
 * صندوق الإشعارات: إعلانات الإدارة من مستند عام واحد (تصل ولو كان التطبيق مغلقاً أو الإشعارات مقفولة)،
 * والتذكيرات اليومية المحفوظة على الجهاز. الأذان لا يدخله: خمسة كل يوم تُغرق ما سواها.
 */
object Inbox {
    const val MAX = 50
    private const val KEEP_MS = 30L * 24 * 3600 * 1000
    private val json = Json { ignoreUnknownKeys = true }
    private val list = ListSerializer(InboxItem.serializer())

    fun decode(raw: String?): List<InboxItem> =
        raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(list, it) }.getOrNull() }.orEmpty()
            .filter { it.id.isNotBlank() && it.title.isNotBlank() }

    fun encode(items: List<InboxItem>): String = json.encodeToString(list, items)

    /** يضيف تذكيراً محلياً: الأحدث أولاً، بلا تكرار، وبحد [MAX]. */
    fun add(raw: String?, item: InboxItem): String =
        encode((listOf(item) + decode(raw).filter { it.id != item.id }).sortedByDescending { it.at }.take(MAX))

    fun visible(news: List<InboxItem>, local: List<InboxItem>, state: InboxState, now: Long): List<InboxItem> =
        (news + local).distinctBy { it.id }.filter { it.id !in state.deleted && now - it.at < KEEP_MS }.sortedByDescending { it.at }.take(MAX)

    fun state(raw: String?): InboxState? = raw?.takeIf { it.isNotBlank() }?.let { runCatching { json.decodeFromString(InboxState.serializer(), it) }.getOrNull() }
    fun encode(s: InboxState): String = json.encodeToString(InboxState.serializer(), s)

    /** ما خرج من المصدرين لا داعي لتذكّره، فلا تكبر الحالة بلا حد. */
    fun InboxState.pruned(known: Set<String>) = InboxState(read intersect known, deleted intersect known)
}
