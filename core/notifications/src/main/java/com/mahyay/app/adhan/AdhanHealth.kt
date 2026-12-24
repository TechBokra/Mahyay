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
import com.mahyay.core.notifications.R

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
            .map { AdhanNotifications.channelFor(it, AdhanStore(context).fullAdhanVoice) }.distinct()
        val channelOn = usedChannels.all { id ->
            nm.getNotificationChannel(id)?.importance != NotificationManager.IMPORTANCE_NONE
        }
        list += HealthCheck(
            "notifications", context.getString(R.string.health_notifications),
            when {
                !notificationsOn -> context.getString(R.string.health_notifications_off)
                !channelOn -> context.getString(R.string.health_channel_off)
                else -> context.getString(R.string.health_allowed)
            },
            if (notificationsOn && channelOn) HealthLevel.OK else HealthLevel.BAD,
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg),
            context.getString(R.string.health_open_notification_settings),
        )

        // 2) التنبيه الدقيق
        val exact = AdhanScheduler.canScheduleExact(context)
        list += HealthCheck(
            "exact", context.getString(R.string.health_exact),
            if (exact) context.getString(R.string.health_exact_ok)
            else context.getString(R.string.health_exact_bad),
            if (exact) HealthLevel.OK else HealthLevel.BAD,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$pkg")) else null,
            context.getString(R.string.health_allow_exact),
        )

        // 3) تحسين البطارية
        val pm = context.getSystemService(PowerManager::class.java)
        val ignoring = pm.isIgnoringBatteryOptimizations(pkg)
        list += HealthCheck(
            "battery", context.getString(R.string.health_battery),
            if (ignoring) context.getString(R.string.health_battery_ok) else context.getString(R.string.health_battery_warn),
            if (ignoring) HealthLevel.OK else HealthLevel.WARN,
            // شاشة النظام العامة: لا تحتاج إذن REQUEST_IGNORE_BATTERY_OPTIMIZATIONS المقيّد في Play.
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            context.getString(R.string.health_open_battery_list),
        )

        // 4) تقييد الخلفية
        val am = context.getSystemService(ActivityManager::class.java)
        val restricted = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && am.isBackgroundRestricted
        list += HealthCheck(
            "background", context.getString(R.string.health_background),
            if (restricted) context.getString(R.string.health_background_bad) else context.getString(R.string.health_background_ok),
            if (restricted) HealthLevel.BAD else HealthLevel.OK,
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")),
            context.getString(R.string.health_open_app_page),
        )

        // 5) صوت المنبّه
        val audio = context.getSystemService(AudioManager::class.java)
        val vol = audio.getStreamVolume(AudioManager.STREAM_ALARM)
        list += HealthCheck(
            "volume", context.getString(R.string.health_volume),
            if (vol > 0) context.getString(R.string.health_volume_level, vol, audio.getStreamMaxVolume(AudioManager.STREAM_ALARM)) else context.getString(R.string.health_volume_zero),
            if (vol > 0) HealthLevel.OK else HealthLevel.WARN,
        )

        // 6) الأذان القادم مجدول فعلًا
        val now = System.currentTimeMillis()
        val active = AdhanPrayer.entries.filter { store.mode(it) != AdhanMode.OFF }
        val scheduled = active.mapNotNull { p -> store.scheduledAt(p)?.takeIf { it > now }?.let { p to it } }
        val next = scheduled.minByOrNull { it.second }
        list += HealthCheck(
            "scheduled", context.getString(R.string.health_next),
            when {
                active.isEmpty() -> context.getString(R.string.health_all_off)
                scheduled.size < active.size -> context.getString(R.string.health_sched_missing, active.size - scheduled.size)
                next != null -> "${next.first.arabicName} ${formatTime(next.second)}" +
                    if (store.scheduledExact(next.first)) "" else context.getString(R.string.health_approx)
                else -> "—"
            },
            if (active.isNotEmpty() && scheduled.size < active.size) HealthLevel.BAD else HealthLevel.OK,
        )

        // 7) آخر أذان اشتغل في وقته
        val last = store.fireLog().firstOrNull { !it.source.endsWith("suppressed") && it.source != "test" }
        list += HealthCheck(
            "last", context.getString(R.string.health_last),
            if (last == null) context.getString(R.string.health_last_none)
            else {
                val lateMin = if (last.scheduledMillis > 0) (last.firedMillis - last.scheduledMillis) / 60_000 else 0
                "${last.prayer?.arabicName ?: "—"} ${formatTime(last.firedMillis)}" +
                    (if (lateMin >= 2) context.getString(R.string.health_late_min, lateMin) else "") +
                    (if (!last.played) context.getString(R.string.health_no_sound) else "")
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

    fun manufacturerTip(context: Context): String? {
        val m = Build.MANUFACTURER.lowercase()
        return when {
            "xiaomi" in m || "redmi" in m || "poco" in m ->
                context.getString(R.string.tip_xiaomi)
            "oppo" in m || "realme" in m || "oneplus" in m ->
                context.getString(R.string.tip_oppo)
            "vivo" in m || "iqoo" in m ->
                context.getString(R.string.tip_vivo)
            "huawei" in m || "honor" in m ->
                context.getString(R.string.tip_huawei)
            "samsung" in m ->
                context.getString(R.string.tip_samsung)
            "infinix" in m || "tecno" in m || "itel" in m ->
                context.getString(R.string.tip_transsion)
            else -> null
        }
    }

    /**
     * شاشات إعداد الطاقة الخاصة بكل شركة، بالترتيب، ثم صفحة التطبيق العامة.
     * أسماء الشاشات من مرجع السلوك dontkillmyapp.com؛ تختلف بين الإصدارات، فنجرّبها واحدة واحدة.
     */
    private fun manufacturerIntents(context: Context): List<Intent> {
        val m = Build.MANUFACTURER.lowercase()
        fun c(pkg: String, cls: String) = Intent().setClassName(pkg, cls)
        val specific = when {
            "xiaomi" in m || "redmi" in m || "poco" in m -> listOf(
                c("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity"),
                c("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"),
            )
            "oppo" in m || "realme" in m || "oneplus" in m -> listOf(
                c("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity"),
                c("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity"),
                c("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity"),
            )
            "vivo" in m || "iqoo" in m -> listOf(
                c("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"),
                c("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager"),
            )
            "huawei" in m || "honor" in m -> listOf(
                c("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"),
                c("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity"),
            )
            "samsung" in m -> listOf(
                c("com.samsung.android.lool", "com.samsung.android.sm.battery.ui.BatteryActivity"),
                c("com.samsung.android.sm", "com.samsung.android.sm.battery.ui.BatteryActivity"),
            )
            "infinix" in m || "tecno" in m || "itel" in m -> listOf(
                c("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity"),
            )
            else -> emptyList()
        }
        return specific + Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
    }

    /** يفتح أول شاشة متاحة على هذا الجهاز. يعيد false إن لم تُفتح أي شاشة. */
    fun openManufacturerSettings(context: Context): Boolean {
        for (intent in manufacturerIntents(context)) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return true
            } catch (_: android.content.ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
        return false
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
