package com.mahyay.shared.ui

import kotlinx.coroutines.flow.StateFlow

/** ما تعرضه شاشة الاستماع عن المشغّل. المدد بالمللي ثانية؛ 0 = غير معروفة بعد. */
data class AudioState(
    val url: String? = null,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    /** يزيد كلما انتهى مقطع إلى آخره، لتقرر الشاشة: توقف أو التالي أو إعادة. */
    val endedCount: Int = 0,
    val error: Boolean = false,
)

/**
 * مشغّل التلاوة. أندرويد: Media3 داخل خدمة وسائط (خلفية وشاشة القفل والسماعات).
 * الويب: عنصر audio في المتصفح مع Media Session.
 */
interface QuranAudio {
    val state: StateFlow<AudioState>
    fun play(url: String, title: String, artist: String)
    fun pause()
    fun resume()
    fun stop()
    fun seekTo(positionMs: Long)

    /**
     * يشغّل من [startMs]، ويقف عند [endMs] إن أُعطي ويزيد [AudioState.endedCount] كأن المقطع انتهى.
     * الملف المفتوح نفسه لا يُحمّل من جديد، فالتكرار فوري.
     */
    fun playRange(url: String, title: String, artist: String, startMs: Long, endMs: Long? = null)

    /** السور المحفوظة على الجهاز، أو null حيث لا تنزيل (الويب). */
    val offline: OfflineAudio? get() = null
}

/** تنزيل سورة بصوت قارئ لتُسمع بلا إنترنت. */
interface OfflineAudio {
    /** الرابط ← التقدّم من 0 إلى 1؛ 1 = محفوظة كاملة. الغائب غير محفوظ. */
    val saved: StateFlow<Map<String, Float>>

    /** يقرأ حال هذه الروابط من القرص (عند فتح القارئ). */
    fun check(urls: List<String>)
    fun download(url: String)
    fun delete(url: String)
}
