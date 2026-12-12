package com.mahyay.app.adhan

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mahyay.app.MainActivity
import com.mahyay.app.R

object AdhanNotifications {
    /** قناة الخدمة أثناء تشغيل الأذان: صامتة لأن الخدمة تشغّل الصوت بنفسها. */
    const val CHANNEL_PLAYING = "adhan_playing_v2"

    /** قناة البديل: إشعار بصوت، حين لا يمكن تشغيل الخدمة. */
    const val CHANNEL_FALLBACK = "adhan_fallback_v2"

    /** إشعار صامت لمن اختار «إشعار بلا صوت». */
    const val CHANNEL_SILENT = "adhan_silent_v2"

    /** إعلانات مَحيّاي العامة (FCM). مستقلة حتى يُسكتها المستخدم دون الأذان. */
    const val CHANNEL_ANNOUNCEMENTS = "announcements"

    const val PLAYING_NOTIFICATION_ID = 7001
    private const val PRAYER_NOTIFICATION_BASE = 7100

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CHANNEL_PLAYING, context.getString(R.string.channel_adhan_playing), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_adhan_playing_desc)
                    setSound(null, null)
                    enableVibration(false)
                },
                NotificationChannel(CHANNEL_FALLBACK, context.getString(R.string.channel_adhan_fallback), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_adhan_fallback_desc)
                    setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarmAttrs)
                },
                NotificationChannel(CHANNEL_SILENT, context.getString(R.string.channel_adhan_silent), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    setSound(null, null)
                },
                NotificationChannel(CHANNEL_ANNOUNCEMENTS, context.getString(R.string.channel_announcements), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.channel_announcements_desc)
                },
            ),
        )
    }

    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

    fun playingNotification(context: Context, prayer: AdhanPrayer): Notification {
        val stop = PendingIntent.getService(
            context, 2, AdhanService.stopIntent(context), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_PLAYING)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(context.getString(R.string.adhan_now_title, prayer.arabicName))
            .setContentText(context.getString(R.string.adhan_now_text))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(openAppIntent(context))
            .setDeleteIntent(stop)
            .addAction(0, context.getString(R.string.adhan_stop), stop)
            .build()
    }

    fun showPrayerNotification(context: Context, prayer: AdhanPrayer, withSound: Boolean) {
        if (!canPost(context)) return
        val n = NotificationCompat.Builder(context, if (withSound) CHANNEL_FALLBACK else CHANNEL_SILENT)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(context.getString(R.string.adhan_now_title, prayer.arabicName))
            .setContentText(context.getString(R.string.adhan_now_text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (withSound) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(context))
            .build()
        try {
            NotificationManagerCompat.from(context).notify(PRAYER_NOTIFICATION_BASE + prayer.ordinal, n)
        } catch (_: SecurityException) {
        }
    }

    fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
}
