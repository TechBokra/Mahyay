package com.mahyay.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.mahyay.core.domain.account.AccountResult
import com.mahyay.core.domain.hifz.HifzStore
import com.mahyay.core.domain.sync.HifzCompact
import com.mahyay.core.domain.sync.SyncMemo
import com.mahyay.core.domain.sync.SyncPart
import com.mahyay.core.domain.sync.SyncSection
import com.mahyay.core.domain.sync.SyncStep
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Clock

private const val CHECK_MS = 45_000L
private const val PREF_UID = "sync.v2.uid"
private fun seenKey(s: SyncSection) = "sync.v2.${s.key}.seen"
private fun atKey(s: SyncSection) = "sync.v2.${s.key}.at"
private fun backupKey(s: SyncSection) = "sync.v2.${s.key}.backup"

private val SyncSection.pref: String get() = when (this) {
    SyncSection.HIFZ -> PREF_HIFZ
    SyncSection.KHATMA -> PREF_KHATMA
    SyncSection.MARKS -> PREF_MARKS
    SyncSection.BOOKMARK -> PREF_BOOKMARK_PAGE
    SyncSection.FAVORITES -> PREF_ADHKAR_FAVS
}

/** المزامنة بين أجهزة الشخص نفسه. المنطق في [SyncSection]، وهنا القراءة والكتابة. لا يُضاف قسم دون تعديل سياسة الخصوصية. */
internal object DeviceSync {
    /** يزيد حين تتغيّر بيانات الجهاز من الحساب، فتُبنى الشاشة المفتوحة من جديد ولا تكتب نسختها القديمة فوقها. */
    var version by mutableIntStateOf(0)
        private set
    private val lock = Mutex()

    /** ما يُقارن ويُرفع. null: محتوى تالف، فلا يُمسّ. */
    private fun local(p: MahyayPlatform, s: SyncSection): String? {
        val raw = p.readPref(s.pref).orEmpty()
        return if (s == SyncSection.HIFZ && raw.isNotBlank()) HifzCompact.pack(raw) else raw
    }

    private fun apply(p: MahyayPlatform, s: SyncSection, data: String): Boolean {
        val raw = if (s == SyncSection.HIFZ && data.isNotEmpty()) HifzStore.encode(HifzCompact.unpack(data) ?: return false) else data
        p.writePref(s.pref, raw)
        return true
    }

    private fun memo(p: MahyayPlatform, s: SyncSection) = p.readPref(atKey(s))?.toLongOrNull()?.let { SyncMemo(p.readPref(seenKey(s)).orEmpty(), it) }
    private fun remember(p: MahyayPlatform, s: SyncSection, seen: String, at: Long) { p.writePref(seenKey(s), seen); p.writePref(atKey(s), at.toString()) }

    fun changed(p: MahyayPlatform): Boolean = SyncSection.entries.any { s -> local(p, s)?.let { it != memo(p, s)?.seen.orEmpty() } ?: false }

    suspend fun run(p: MahyayPlatform, fresh: Boolean = false) = lock.withLock {
        // قبل رفع تعديل: آخر ما على الخادم، لا نسخة قبل ثوانٍ، فقد يكون جهاز آخر كتب بينهما.
        if (fresh) (p.account as? CachedAccount)?.forget()
        val uid = p.account.user.value?.uid ?: return@withLock
        val remote = p.account.loadProfile()?.deviceSync ?: return@withLock
        val known = p.readPref(PREF_UID).orEmpty()
        if (known != uid) {
            // حساب آخر استُعمل هنا من قبل: بيانات الجهاز ليست لصاحب هذا الحساب، فلا تُرفع إليه.
            SyncSection.entries.forEach { s -> if (known.isEmpty()) { p.writePref(atKey(s), "") } else remember(p, s, local(p, s).orEmpty(), 0) }
            p.writePref(PREF_UID, uid)
        }
        var pulled = false
        for (s in SyncSection.entries) {
            val mine = local(p, s) ?: continue
            when (val step = s.step(mine, remote[s.key], memo(p, s))) {
                SyncStep.Nothing -> Unit
                is SyncStep.Push -> push(p, s, step.data)
                is SyncStep.Pull -> {
                    if (mine.isNotEmpty() && mine != step.data) p.writePref(backupKey(s), mine)
                    if (mine == step.data || apply(p, s, step.data)) { remember(p, s, step.data, step.at); if (mine != step.data) pulled = true }
                }
                is SyncStep.Both -> {
                    step.backup?.let { p.writePref(backupKey(s), it) }
                    if (step.data == mine || apply(p, s, step.data)) { if (step.data != mine) pulled = true; push(p, s, step.data) }
                }
            }
        }
        if (pulled) version++
    }

    private suspend fun push(p: MahyayPlatform, s: SyncSection, data: String) {
        if (data.length > SyncSection.MAX_CHARS) return
        val at = Clock.System.now().toEpochMilliseconds()
        if (p.account.saveDeviceSync(s.key, SyncPart(data, at)) is AccountResult.Ok) remember(p, s, data, at)
    }
}

/** عند الدخول وكل عودة للتطبيق، ثم كلما تغيّر شيء والتطبيق مفتوح (المقارنة على الجهاز بلا شبكة). */
@Composable
internal fun DeviceSyncEffect(platform: MahyayPlatform, uid: String?, tick: Int) {
    LaunchedEffect(uid, tick) {
        if (uid == null) return@LaunchedEffect
        DeviceSync.run(platform)
        while (true) { delay(CHECK_MS); if (DeviceSync.changed(platform)) DeviceSync.run(platform, fresh = true) }
    }
}
