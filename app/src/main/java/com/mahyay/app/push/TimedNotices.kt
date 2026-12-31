package com.mahyay.app.push

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.mahyay.app.adhan.AdhanScheduler
import com.mahyay.core.domain.inbox.Inbox
import com.mahyay.core.domain.inbox.InboxItem
import com.mahyay.core.domain.inbox.TimedNotice
import com.mahyay.core.domain.inbox.TimedNotices as Rules

/**
 * إشعار من الإدارة بموعد قريب: تصل رسالة صامتة فيها النص والموعد، والهاتف يعرضه في وقته بمنبّه محلي.
 * السبب: الخادم المجاني (GitHub) يفحص كل ٤ إلى ٨ ساعات، فلا يُعتمد عليه في موعد بعد دقائق.
 */
object TimedNotices {
    private const val TAG = "TimedNotices"
    private const val PREF = "push.timed"
    private const val INBOX = "inbox.local"
    private const val EXTRA_ID = "notice"

    private fun prefs(context: Context) = context.getSharedPreferences("mahyay_ui", Context.MODE_PRIVATE)

    /** true: كانت رسالة موعد وعولجت. */
    @Synchronized
    fun accept(context: Context, data: Map<String, String>, now: Long = System.currentTimeMillis()): Boolean {
        val msg = Rules.parse(data) ?: return false
        val p = prefs(context)
        p.edit().putString(PREF, Rules.apply(p.getString(PREF, null), msg)).apply()
        if (msg.at == 0L) {
            // إلغاء: لا يُعرض، ويخرج من الصندوق إن كان قد عُرض.
            alarm(context, msg.id, PendingIntent.FLAG_NO_CREATE)?.let { context.getSystemService(AlarmManager::class.java).cancel(it); it.cancel() }
            p.edit().putString(INBOX, Inbox.encode(Inbox.decode(p.getString(INBOX, null)).filterNot { it.id.startsWith(msg.id + "-") })).apply()
        }
        Log.i(TAG, "accept at=${msg.at}")
        refresh(context, now)
        return true
    }

    /** يعرض ما حان ويضبط منبّهاً لما بقي. يُستدعى عند الوصول، والتشغيل، وإعادة تشغيل الهاتف، والمنبّه نفسه. */
    @Synchronized
    fun refresh(context: Context, now: Long = System.currentTimeMillis()) {
        val p = prefs(context)
        val raw = p.getString(PREF, null) ?: return
        val split = Rules.split(raw, now)
        if (split.rest != raw) p.edit().putString(PREF, split.rest).apply()
        for (n in split.due) {
            p.edit().putString(INBOX, Inbox.add(p.getString(INBOX, null), InboxItem("${n.id}-${n.at}", n.title, n.body, n.at))).apply()
            Announcements.show(context, n.title, n.body)
            Log.i(TAG, "shown late=${now - n.at}")
        }
        split.waiting.forEach { schedule(context, it) }
        if (split.waiting.isNotEmpty()) Log.i(TAG, "waiting ${split.waiting.size} exact=${AdhanScheduler.canScheduleExact(context)}")
    }

    private fun schedule(context: Context, n: TimedNotice) {
        val am = context.getSystemService(AlarmManager::class.java)
        val op = alarm(context, n.id, PendingIntent.FLAG_UPDATE_CURRENT)!!
        try {
            if (AdhanScheduler.canScheduleExact(context)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.at, op)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.at, op)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, n.at, op)
        }
    }

    @SuppressLint("WrongConstant")
    private fun alarm(context: Context, id: String, flag: Int): PendingIntent? =
        PendingIntent.getBroadcast(context, 7802, Intent(context, TimedNoticeReceiver::class.java).setAction("$EXTRA_ID:$id"), flag or PendingIntent.FLAG_IMMUTABLE)
}

/** المنبّه، وإعادة تشغيل الهاتف (تمحو المنبّهات)، وتغيير الساعة. */
class TimedNoticeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runCatching { TimedNotices.refresh(context) }.onFailure { Log.w("TimedNotices", "refresh", it) }
    }
}
