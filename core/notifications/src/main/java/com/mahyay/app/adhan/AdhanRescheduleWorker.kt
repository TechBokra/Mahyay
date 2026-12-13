package com.mahyay.app.adhan

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** شبكة أمان كل 12 ساعة إن فات أي سبب آخر لإعادة الجدولة. */
class AdhanRescheduleWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!AdhanStore(applicationContext).legacyMigrationDone) {
            LegacyMigration.run(applicationContext, "worker")
        } else {
            AdhanScheduler.scheduleAll(applicationContext, "worker")
        }
        return Result.success()
    }

    companion object {
        private const val NAME = "adhan-reschedule"

        fun ensure(context: Context) {
            val request = PeriodicWorkRequestBuilder<AdhanRescheduleWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
