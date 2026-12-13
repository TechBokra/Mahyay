package com.mahyay.app.adhan

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * يعيد الجدولة بعد: إعادة التشغيل (وقبل فتح القفل عبر LOCKED_BOOT_COMPLETED)، التحديث من Play (ومنه الترقية من 1.3.1)،
 * تغيير الوقت أو المنطقة الزمنية، ومنح إذن التنبيه الدقيق.
 * لا يشغّل صوتًا أبدًا (أندرويد 15 يمنع mediaPlayback من BOOT_COMPLETED).
 */
class AdhanSystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val reason = when (action) {
            Intent.ACTION_LOCKED_BOOT_COMPLETED -> "locked-boot"
            Intent.ACTION_BOOT_COMPLETED, "android.intent.action.QUICKBOOT_POWERON" -> "boot"
            Intent.ACTION_MY_PACKAGE_REPLACED -> "package-replaced"
            Intent.ACTION_TIME_CHANGED -> "time-set"
            Intent.ACTION_TIMEZONE_CHANGED -> "timezone"
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> "exact-permission"
            else -> return
        }
        Log.i("AdhanSystemReceiver", "action=$action")
        val pending = goAsync()
        Thread {
            try {
                when {
                    !LockState.isUnlocked(context) -> AdhanScheduler.scheduleAll(context, reason)
                    !AdhanStore(context).legacyMigrationDone -> LegacyMigration.run(context, reason)
                    else -> AdhanScheduler.scheduleAll(context, reason)
                }
                if (reason == "boot" && LockState.isUnlocked(context)) AdhanRescheduleWorker.ensure(context)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
