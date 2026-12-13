package com.mahyay.app.adhan

import android.app.ActivityManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

enum class HealthLevel { OK, WARN, BAD }

data class HealthCheck(
    val id: String,
    val title: String,
    val detail: String,
    val level: HealthLevel,
    /** الشاشة التي تصلح المشكلة، إن وُجدت. */
    val fix: Intent? = null,
    val fixLabel: String? = null,
)

/** يجيب عن سؤال واحد: هل سيُؤذَّن في الموعد على هذا الجهاز؟ */
object AdhanHealth {

    fun checks(context: Context): List<HealthCheck> {
        val pkg = context.packageName
        val list = mutableListOf<HealthCheck>()

        // 1) الإشعارات وقناة الأذان
        val notificationsOn = AdhanNotifications.canPost(context)
        val nm = context.getSystemService(NotificationManager::class.java)
        val store = AdhanStore(context)
        val usedChannels = AdhanPrayer.entries.map { store.mode(it) }.filter { it != AdhanMode.OFF }
            .map { AdhanNotifications.channelFor(it) }.distinct()
        val channelOn = usedChannels.all { id ->
            nm.getNotificationChannel(id)?.importance != NotificationManager.IMPORTANCE_NONE
        }
        list += HealthCheck(
            "notifications", "الإشعارات",
            when {
                !notificationsOn -> "الإشعارات متوقفة لمَحيّاي، فلن يظهر إشعار الأذان ولا زر الإيقاف."
                !channelOn -> "قناة «الأذان» متوقفة في إعدادات الإشعارات."
                else -> "مسموح بها."
            },
            if (notificationsOn && channelOn) HealthLevel.OK else HealthLevel.BAD,
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg),
            "فتح إعدادات الإشعارات",
        )

        // 2) التنبيه الدقيق
        val exact = AdhanScheduler.canScheduleExact(context)
        list += HealthCheck(
            "exact", "التنبيه الدقيق",
            if (exact) "مسموح. الأذان يُضبط على الدقيقة."
            else "غير مسموح. الأذان سيصل كإشعار متأخر وبلا صوت الأذان، وقد يتأخر دقائق.",
            if (exact) HealthLevel.OK else HealthLevel.BAD,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$pkg")) else null,
            "السماح بالتنبيه الدقيق",
        )

        // 3) تحسين البطارية
        val pm = context.getSystemService(PowerManager::class.java)
        val ignoring = pm.isIgnoringBatteryOptimizations(pkg)
        list += HealthCheck(
            "battery", "تحسين البطارية",
            if (ignoring) "مَحيّاي مستثنى." else "غير مستثنى. على بعض الأجهزة يؤخر هذا المنبّهات أو يلغيها.",
            if (ignoring) HealthLevel.OK else HealthLevel.WARN,
            // شاشة النظام العامة: لا تحتاج إذن REQUEST_IGNORE_BATTERY_OPTIMIZATIONS المقيّد في Play.
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            "فتح قائمة الاستثناءات",
        )

        // 4) تقييد الخلفية
        val am = context.getSystemService(ActivityManager::class.java)
        val restricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && am.isBackgroundRestricted
        list += HealthCheck(
            "background", "العمل في الخلفية",
            if (restricted) "مقيّد. لن يعمل الأذان والتطبيق مغلق." else "غير مقيّد.",
            if (restricted) HealthLevel.BAD else HealthLevel.OK,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")),
            "فتح صفحة التطبيق",
        )

        // 5) صوت المنبّه
        val audio = context.getSystemService(AudioManager::class.java)
        val vol = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        list += HealthCheck(
            "volume", "صوت المنبّه",
            if (vol > 0) "مستوى $vol من ${audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)}." else "صوت المنبّه صفر، فلن يُسمع الأذان.",
            if (vol > 0) HealthLevel.OK else HealthLevel.WARN,
        )

        // 6) الأذان القادم مجدول فعلًا
        val now = System.currentTimeMillis()
        val active = AdhanPrayer.entries.filter { store.mode(it) != AdhanMode.OFF }
        val scheduled = active.mapNotNull { p -> store.scheduledAt(p)?.takeIf { it > now }?.let { p to it } }
        val next = scheduled.minByOrNull { it.second }
        list += HealthCheck(
            "scheduled", "الأذان القادم",
            when {
                active.isEmpty() -> "كل الصلوات مطفأة."
                scheduled.size < active.size -> "${active.size - scheduled.size} من الصلوات غير مجدولة. اضغط «أعد الجدولة الآن»."
                next != null -> "${next.first.arabicName} ${formatTime(next.second)}" +
                    if (store.scheduledExact(next.first)) "" else " (تقريبي)"
                else -> "—"
            },
            if (active.isNotEmpty() && scheduled.size < active.size) HealthLevel.BAD else HealthLevel.OK,
        )

        // 7) آخر أذان اشتغل في وقته
        val last = store.fireLog().firstOrNull { !it.source.endsWith("suppressed") && it.source != "test" }
        list += HealthCheck(
            "last", "آخر أذان",
            if (last == null) "لم يُسجَّل أذان بعد على هذه النسخة."
            else {
                val lateMin = if (last.scheduledMillis > 0) (last.firedMillis - last.scheduledMillis) / 60_000 else 0
                "${last.prayer?.arabicName ?: "—"} ${formatTime(last.firedMillis)}" +
                    (if (lateMin >= 2) "، متأخر $lateMin دقيقة" else "") +
                    (if (!last.played) "، بلا صوت" else "")
            },
            when {
                last == null -> HealthLevel.OK
                last.scheduledMillis > 0 && last.firedMillis - last.scheduledMillis >= 5 * 60_000 -> HealthLevel.WARN
                !last.played -> HealthLevel.WARN
                else -> HealthLevel.OK
            },
        )
        return list
    }

    fun manufacturerTip(): String? {
        val m = Build.MANUFACTURER.lowercase()
        return when {
            "xiaomi" in m || "redmi" in m || "poco" in m ->
                "شاومي: الإعدادات ← التطبيقات ← مَحيّاي ← التشغيل التلقائي (فعّله)، ثم «توفير البطارية» ← «بلا قيود». ولا تسحب التطبيق من قائمة التطبيقات الأخيرة؛ اقفله بأيقونة القفل."
            "oppo" in m || "realme" in m || "oneplus" in m ->
                "أوبو وريلمي: الإعدادات ← البطارية ← مَحيّاي ← السماح بالنشاط في الخلفية والتشغيل التلقائي."
            "vivo" in m || "iqoo" in m ->
                "فيفو: الإعدادات ← البطارية ← استهلاك الطاقة في الخلفية ← مَحيّاي ← السماح."
            "huawei" in m || "honor" in m ->
                "هواوي: الإعدادات ← البطارية ← تشغيل التطبيق ← مَحيّاي ← إدارة يدوية وفعّل الخيارات الثلاثة."
            "samsung" in m ->
                "سامسونج: الإعدادات ← البطارية ← حدود استخدام الخلفية ← أضف مَحيّاي إلى «التطبيقات التي لا تخلد للنوم أبدًا»."
            "infinix" in m || "tecno" in m || "itel" in m ->
                "إنفينكس وتكنو: مدير الهاتف ← إدارة التشغيل التلقائي ← فعّل مَحيّاي، وأوقف «تنظيف الخلفية» له."
            else -> null
        }
    }

    fun overall(checks: List<HealthCheck>): HealthLevel = when {
        checks.any { it.level == HealthLevel.BAD } -> HealthLevel.BAD
        checks.any { it.level == HealthLevel.WARN } -> HealthLevel.WARN
        else -> HealthLevel.OK
    }

    private fun formatTime(millis: Long): String =
        java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("EEEE h:mm a", java.util.Locale.forLanguageTag("ar")))
}
