package com.mahyay.app

import android.app.Application
import com.mahyay.app.adhan.AdhanNotifications
import com.mahyay.app.adhan.AdhanRescheduleWorker
import com.mahyay.app.adhan.AdhanScheduler
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.app.adhan.LegacyMigration
import com.mahyay.app.push.Announcements

class MahyayApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AdhanNotifications.createChannels(this)
        Thread {
            if (!AdhanStore(this).legacyMigrationDone) {
                LegacyMigration.run(this, "app-start")
            } else {
                AdhanScheduler.scheduleAll(this, "app-start")
            }
        }.start()
        AdhanRescheduleWorker.ensure(this)
        Announcements.init(this)
    }
}
