package com.mahyay.app

import android.app.Application
import com.mahyay.app.adhan.AdhanNotifications
import com.mahyay.app.adhan.AdhanRescheduleWorker
import com.mahyay.app.adhan.AdhanScheduler
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.app.adhan.LegacyMigration
import com.mahyay.app.adhan.LockState
import com.mahyay.app.push.Announcements
import com.mahyay.app.push.TimedNotices

class MahyayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AdhanNotifications.createChannels(this)
        if (!LockState.isUnlocked(this)) {
            // قبل فتح القفل: الجدولة فقط (التخزين المحمي بالجهاز). الباقي بعد BOOT_COMPLETED.
            Thread { AdhanScheduler.scheduleAll(this, "app-start-locked") }.start()
            return
        }
        Thread {
            if (!AdhanStore(this).legacyMigrationDone) {
                LegacyMigration.run(this, "app-start")
            } else {
                AdhanScheduler.scheduleAll(this, "app-start")
            }
        }.start()
        AdhanRescheduleWorker.ensure(this)
        Announcements.init(this)
        Thread { runCatching { TimedNotices.refresh(this) }.onFailure { android.util.Log.w("TimedNotices", "refresh", it) } }.start()
    }
}
