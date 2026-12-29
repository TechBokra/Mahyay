package com.mahyay.shared.ui

import com.mahyay.core.content.AyahMode
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.content.SurahTimings
import com.mahyay.core.content.Teaching
import com.mahyay.core.content.TimedReciter
import com.mahyay.core.content.TimedReciters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource

private const val PREF_RECITER = "ayah.reciter"
private const val PREF_REPEAT = "ayah.repeat"
private const val PREF_PAUSE = "ayah.pause"
private const val PREF_TEACH = "ayah.teach"

internal enum class AyahProblem { NETWORK, TIMING, AUDIO }

/**
 * ما يُتلى الآن. [silence]: سكتة الترديد. [refs]: مقطع التلقين (فارغ في التلاوة المتصلة).
 */
internal data class AyahNow(
    val reciter: TimedReciter,
    val ref: AyahRef,
    val mode: AyahMode,
    val refs: List<AyahRef> = emptyList(),
    val round: Int = 1,
    val of: Int = 1,
    val loading: Boolean = false,
    val silence: Boolean = false,
    val paused: Boolean = false,
    val finished: Boolean = false,
    val problem: AyahProblem? = null,
)

/** تلاوة من آية بعينها، أو تلقين مقطع: تكرار وسكتة. يبقى يعمل عند مغادرة المصحف، ومشغّل الصوت واحد في التطبيق. */
internal object AyahPlayer {
    private val scope = MainScope()
    private val _now = MutableStateFlow<AyahNow?>(null)
    val now: StateFlow<AyahNow?> = _now
    private var job: Job? = null
    private val timings = mutableMapOf<Pair<Int, Int>, SurahTimings>()
    private var titles: List<String> = emptyList()

    fun reciter(p: MahyayPlatform): TimedReciter =
        p.readPref(PREF_RECITER)?.toIntOrNull()?.let { id -> TimedReciters.ALL.firstOrNull { it.read == id } } ?: TimedReciters.ALL.first()
    fun setReciter(p: MahyayPlatform, r: TimedReciter) = p.writePref(PREF_RECITER, r.read.toString())
    fun repeats(p: MahyayPlatform): Int = p.readPref(PREF_REPEAT)?.toIntOrNull()?.takeIf { it in Teaching.REPEATS } ?: 3
    fun setRepeats(p: MahyayPlatform, n: Int) = p.writePref(PREF_REPEAT, n.toString())
    fun pauses(p: MahyayPlatform): Boolean = p.readPref(PREF_PAUSE) != "0"
    fun setPauses(p: MahyayPlatform, on: Boolean) = p.writePref(PREF_PAUSE, if (on) "1" else "0")
    fun teaches(p: MahyayPlatform): Boolean = p.readPref(PREF_TEACH) == "1"
    fun setTeaches(p: MahyayPlatform, on: Boolean) = p.writePref(PREF_TEACH, if (on) "1" else "0")

    private suspend fun load(p: MahyayPlatform, r: TimedReciter, surah: Int): SurahTimings {
        timings[r.read to surah]?.let { return it }
        val raw = try { p.fetchText(SurahTimings.url(r.read, surah)) } catch (e: CancellationException) { throw e } catch (e: Exception) { throw Stop(AyahProblem.NETWORK) }
        return SurahTimings.parse(raw, surah)?.also { timings[r.read to surah] = it } ?: throw Stop(AyahProblem.TIMING)
    }

    private class Stop(val problem: AyahProblem?) : Exception()

    /** ينتظر نهاية المقطع. يتوقف بصمت إن شغّل المستخدم ملفاً آخر من صفحة الاستماع. */
    private suspend fun awaitEnd(audio: QuranAudio, url: String, base: Int, onPosition: (Long) -> Unit = {}) {
        val began = TimeSource.Monotonic.markNow()
        audio.state.first { s ->
            // أول لحظات التشغيل قد تحمل حالة الملف السابق.
            val settled = began.elapsedNow() > 800.milliseconds
            if (settled && s.url != url) throw Stop(null)
            if (settled && s.error) throw Stop(AyahProblem.AUDIO)
            if (s.url == url && s.playing) onPosition(s.positionMs)
            s.endedCount > base
        }
    }

    private fun start(first: AyahNow, block: suspend () -> Unit) {
        job?.cancel()
        _now.value = first
        job = scope.launch {
            try {
                block()
                _now.value = _now.value?.copy(finished = true, silence = false)
            } catch (e: Stop) {
                _now.value = if (e.problem == null) null else _now.value?.copy(loading = false, silence = false, problem = e.problem)
            }
        }
    }

    fun recite(p: MahyayPlatform, from: AyahRef, names: List<String>) {
        titles = names
        val r = reciter(p)
        val audio = p.quranAudio
        start(AyahNow(r, from, AyahMode.RECITE, loading = true)) {
            var ayah = from.ayah
            for (surah in from.surah..QuranIndex.surahCount) {
                val t = load(p, r, surah)
                val url = r.audioUrl(surah)
                val begin = t.startFrom(ayah)
                val base = audio.state.value.endedCount
                _now.value = _now.value?.copy(ref = AyahRef(surah, ayah), loading = false)
                audio.playRange(url, titles.getOrElse(surah - 1) { "" }, r.name, begin)
                var armed = false
                awaitEnd(audio, url, base) { pos ->
                    if (!armed) armed = pos in (begin - 500)..(begin + 4_000)
                    if (armed) {
                        val ref = AyahRef(surah, t.at(pos))
                        if (_now.value?.ref != ref) _now.value = _now.value?.copy(ref = ref)
                    }
                }
                ayah = 1
            }
        }
    }

    fun teach(p: MahyayPlatform, refs: List<AyahRef>, names: List<String>, from: AyahRef = refs.first()) {
        titles = names
        val r = reciter(p)
        val audio = p.quranAudio
        val repeats = repeats(p)
        val pauses = pauses(p)
        start(AyahNow(r, from, AyahMode.TEACH, refs, 1, repeats, loading = true)) {
            val rest = refs.dropWhile { it != from }
            val times = rest.map { it.surah }.distinct().associateWith { load(p, r, it) }
            fun time(ref: AyahRef) = times.getValue(ref.surah).of(ref.ayah)
            for (step in Teaching.steps(rest, repeats, pauses) { time(it).lengthMs }) {
                _now.value = _now.value?.copy(ref = step.ref, round = step.round, loading = false, silence = false)
                awaitNotPaused()
                val url = r.audioUrl(step.ref.surah)
                val base = audio.state.value.endedCount
                audio.playRange(url, titles.getOrElse(step.ref.surah - 1) { "" }, r.name, time(step.ref).startMs, time(step.ref).endMs)
                awaitEnd(audio, url, base)
                if (step.pauseMs > 0) {
                    _now.value = _now.value?.copy(silence = true)
                    var left = step.pauseMs
                    while (left > 0) { delay(100); awaitNotPaused(); left -= 100 }
                }
            }
        }
    }

    private suspend fun awaitNotPaused() { _now.first { it?.paused != true } }

    fun toggle(p: MahyayPlatform) {
        val n = _now.value ?: return
        val audio = p.quranAudio
        when {
            n.problem != null || n.finished -> restart(p, if (n.finished && n.refs.isNotEmpty()) n.refs.first() else n.ref)
            n.silence -> _now.value = n.copy(paused = !n.paused)
            audio.state.value.playing -> { _now.value = n.copy(paused = true); audio.pause() }
            else -> { _now.value = n.copy(paused = false); audio.resume() }
        }
    }

    /** يعيد من [ref] بالإعدادات الحالية (بعد تغيير القارئ أو التكرار مثلاً). */
    fun restart(p: MahyayPlatform, ref: AyahRef) {
        val n = _now.value ?: return
        if (n.mode == AyahMode.TEACH) teach(p, n.refs, titles, ref) else recite(p, ref, titles)
    }

    fun skip(p: MahyayPlatform, step: Int) {
        val n = _now.value ?: return
        val next = if (n.mode == AyahMode.TEACH) n.refs.getOrNull(n.refs.indexOf(n.ref) + step) else neighbour(n.ref, step)
        if (next != null) restart(p, next)
    }

    fun stop(p: MahyayPlatform) {
        if (_now.value == null) return
        job?.cancel()
        _now.value = null
        p.quranAudio.stop()
    }

    private fun neighbour(ref: AyahRef, step: Int): AyahRef? = when {
        ref.ayah + step in 1..QuranIndex.ayahCount(ref.surah) -> AyahRef(ref.surah, ref.ayah + step)
        step > 0 && ref.surah < QuranIndex.surahCount -> AyahRef(ref.surah + 1, 1)
        step < 0 && ref.surah > 1 -> AyahRef(ref.surah - 1, QuranIndex.ayahCount(ref.surah - 1))
        else -> null
    }
}
