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
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mahyay.core.notifications.R

object AdhanNotifications {
    /**
     * ثلاث قنوات حسب نوع التنبيه (قرار ت-هـ). صوت القناة يُسمع فقط حين تتعذّر الخدمة الأمامية؛
     * في الحالة العادية تشغّل الخدمة الصوت، وإشعارها صامت (setSilent) فلا يتكرر الصوت.
     */
    const val CHANNEL_TAKBIR = "adhan_takbir_v4"
    const val CHANNEL_FULL = "adhan_full_v4"
    const val CHANNEL_SILENT = "adhan_silent_v3"

    /** إعلانات مَحيّاي العامة (FCM). مستقلة حتى يُسكتها المستخدم دون الأذان. */
    const val CHANNEL_ANNOUNCEMENTS = "announcements_v2"

    /** قنوات سابقة تُحذف عند الترقية. قنوات v3 حفظت صوتها برقم المورد، وهو يتغيّر مع كل ملف صوت جديد. */
    private val OLD_CHANNELS = listOf("adhan_playing_v2", "adhan_fallback_v2", "adhan_silent_v2", "announcements", "adhan_takbir_v3", "adhan_full_v3", "adhan_full_cairo_v1")

    const val PLAYING_NOTIFICATION_ID = 7001
    private const val PRAYER_NOTIFICATION_BASE = 7100

    /**
     * قناة الأذان الكامل لكل صوت: صوت القناة ثابت في أندرويد بعد إنشائها، فلو كانت قناة واحدة
     * لسُمع الصوت الأول دائماً حين تتعذّر الخدمة الأمامية، مهما اختار المستخدم.
     */
    fun fullChannel(voice: String): String =
        if (voice == AdhanStore.FULL_VOICES.first()) CHANNEL_FULL else "${voice}_v2"

    fun channelFor(mode: AdhanMode, voice: String = AdhanStore.FULL_VOICES.first()): String = when (mode) {
        AdhanMode.FULL -> fullChannel(voice)
        AdhanMode.TAKBIR -> CHANNEL_TAKBIR
        AdhanMode.SILENT, AdhanMode.OFF -> CHANNEL_SILENT
    }

    private fun voiceLabel(context: Context, voice: String): String =
        when (voice) {
            "adhan_full" -> context.getString(R.string.voice_beirut_short)
            "adhan_full_cairo" -> context.getString(R.string.voice_cairo_short)
            else -> voice
        }

    /** بالاسم لا بالرقم: القناة تحفظ الرابط، ورقم المورد يتغيّر بين الإصدارات فيشير إلى ملف آخر. */
    private fun rawUri(context: Context, name: String): Uri? {
        @Suppress("DiscouragedApi")
        val id = context.resources.getIdentifier(name, "raw", context.packageName)
        return if (id == 0) null else Uri.parse("android.resource://${context.packageName}/raw/$name")
    }

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        OLD_CHANNELS.forEach { nm.deleteNotificationChannel(it) }
        val alarmAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val fallbackTone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        nm.createNotificationChannels(
            listOf<NotificationChannel>(
                NotificationChannel(CHANNEL_TAKBIR, context.getString(R.string.channel_adhan_takbir), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_adhan_takbir_desc)
                    setSound(rawUri(context, "takbir") ?: fallbackTone, alarmAttrs)
                },
                NotificationChannel(CHANNEL_FULL, context.getString(R.string.channel_adhan_full), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_adhan_full_desc)
                    setSound(rawUri(context, AdhanStore.FULL_VOICES.first()) ?: fallbackTone, alarmAttrs)
                },
                *AdhanStore.FULL_VOICES.drop(1).map { voice ->
                    NotificationChannel(fullChannel(voice), context.getString(R.string.channel_adhan_full_voice, voiceLabel(context, voice)), NotificationManager.IMPORTANCE_HIGH).apply {
                        description = context.getString(R.string.channel_adhan_full_desc)
                        setSound(rawUri(context, voice) ?: fallbackTone, alarmAttrs)
                    }
                }.toTypedArray(),
                NotificationChannel(CHANNEL_SILENT, context.getString(R.string.channel_adhan_silent), NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = context.getString(R.string.channel_adhan_silent_desc)
                    setSound(null, null)
                },
                // عالية الأهمية: صوت وتنبيه منبثق، لأن الإعلانات قليلة ومقصودة (القناة الأولى كانت بلا تنبيه ظاهر).
                NotificationChannel(CHANNEL_ANNOUNCEMENTS, context.getString(R.string.channel_announcements), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = context.getString(R.string.channel_announcements_desc)
                },
            ),
        )
    }

    private fun openAppIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context, 1,
            AppIntents.launch(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )

    fun playingNotification(context: Context, prayer: AdhanPrayer, mode: AdhanMode): Notification {
        val stop = PendingIntent.getService(
            context, 2, AdhanService.stopIntent(context), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, channelFor(mode, AdhanStore(context).fullAdhanVoice))
            .setSilent(true)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(context.getString(R.string.adhan_now_title, prayer.arabicName))
            .withEntryText(context, prayer)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setContentIntent(openAppIntent(context))
            .setDeleteIntent(stop)
            .addAction(0, context.getString(R.string.adhan_stop), stop)
            .build()
    }

    /** سطر مختصر في الشريط، والنص كاملاً بتخريجه عند التوسيع. */
    private fun NotificationCompat.Builder.withEntryText(context: Context, prayer: AdhanPrayer): NotificationCompat.Builder {
        val text = PrayerEntryText.of(context, prayer) ?: return setContentText(context.getString(R.string.adhan_now_text))
        return setContentText(text.replace(Regex("\\s+"), " ")).setStyle(NotificationCompat.BigTextStyle().bigText(text))
    }

    /** [timeoutMs] صفر: يبقى حتى يزيله المستخدم. */
    /** إشعار بلا خدمة: بصوت قناته (تكبير أو أذان) أو صامت. */
    fun showPrayerNotification(context: Context, prayer: AdhanPrayer, mode: AdhanMode, timeoutMs: Long = 0) {
        if (!canPost(context)) return
        val withSound = mode == AdhanMode.TAKBIR || mode == AdhanMode.FULL
        val n = NotificationCompat.Builder(context, channelFor(mode, AdhanStore(context).fullAdhanVoice))
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setContentTitle(context.getString(R.string.adhan_now_title, prayer.arabicName))
            .withEntryText(context, prayer)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(if (withSound) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .apply { if (timeoutMs > 0) setTimeoutAfter(timeoutMs) }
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
