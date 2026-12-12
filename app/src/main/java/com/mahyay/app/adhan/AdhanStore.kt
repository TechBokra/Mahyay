package com.mahyay.app.adhan

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * إعدادات الأذان وسجل التشغيل، محليًا على الجهاز فقط (لا تُرفع إلى Firestore).
 * SharedPreferences لأن المستقبِلات تقرؤها بسرعة ومن أي خيط.
 */
class AdhanStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    var location: GeoPoint?
        get() {
            if (!prefs.contains(KEY_LAT) || !prefs.contains(KEY_LNG)) return null
            return GeoPoint(
                java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LAT, 0)),
                java.lang.Double.longBitsToDouble(prefs.getLong(KEY_LNG, 0)),
            )
        }
        set(value) = prefs.edit {
            if (value == null) {
                remove(KEY_LAT); remove(KEY_LNG)
            } else {
                putLong(KEY_LAT, java.lang.Double.doubleToRawLongBits(value.latitude))
                putLong(KEY_LNG, java.lang.Double.doubleToRawLongBits(value.longitude))
            }
        }

    fun effectiveLocation(): GeoPoint = location ?: GeoPoint.CAIRO

    fun mode(prayer: AdhanPrayer): AdhanMode =
        prefs.getString("mode_${prayer.name}", null)?.let { runCatching { AdhanMode.valueOf(it) }.getOrNull() }
            ?: AdhanMode.TAKBIR

    fun setMode(prayer: AdhanPrayer, mode: AdhanMode) = prefs.edit { putString("mode_${prayer.name}", mode.name) }

    var legacyMigrationDone: Boolean
        get() = prefs.getBoolean(KEY_MIGRATED, false)
        set(value) = prefs.edit { putBoolean(KEY_MIGRATED, value) }

    var soundPickerShown: Boolean
        get() = prefs.getBoolean(KEY_PICKER_SHOWN, false)
        set(value) = prefs.edit { putBoolean(KEY_PICKER_SHOWN, value) }

    // --- الجدولة ---
    fun setScheduled(prayer: AdhanPrayer, atMillis: Long, exact: Boolean) = prefs.edit {
        putLong("sched_${prayer.name}", atMillis)
        putBoolean("sched_exact_${prayer.name}", exact)
    }

    fun clearScheduled(prayer: AdhanPrayer) = prefs.edit {
        remove("sched_${prayer.name}"); remove("sched_exact_${prayer.name}")
    }

    fun scheduledAt(prayer: AdhanPrayer): Long? =
        prefs.getLong("sched_${prayer.name}", -1).takeIf { it > 0 }

    fun scheduledExact(prayer: AdhanPrayer): Boolean = prefs.getBoolean("sched_exact_${prayer.name}", false)

    var lastScheduleReason: String?
        get() = prefs.getString(KEY_LAST_REASON, null)
        set(value) = prefs.edit { putString(KEY_LAST_REASON, value) }

    var lastScheduleAtMillis: Long
        get() = prefs.getLong(KEY_LAST_SCHEDULE_AT, 0)
        set(value) = prefs.edit { putLong(KEY_LAST_SCHEDULE_AT, value) }

    // --- سجل التشغيل (لمنع التكرار ولشاشة الصحة) ---
    fun lastFiredAt(prayer: AdhanPrayer): Long = prefs.getLong("fired_${prayer.name}", 0)

    fun recordFired(prayer: AdhanPrayer, scheduledMillis: Long, firedMillis: Long, source: String, played: Boolean) =
        prefs.edit {
            putLong("fired_${prayer.name}", firedMillis)
            val entry = "${prayer.name}|$scheduledMillis|$firedMillis|$source|$played"
            val log = (prefs.getString(KEY_LOG, "") ?: "").split('\n').filter { it.isNotBlank() }
            putString(KEY_LOG, (listOf(entry) + log).take(LOG_SIZE).joinToString("\n"))
        }

    fun recordSuppressed(prayer: AdhanPrayer, firedMillis: Long, source: String) = prefs.edit {
        val entry = "${prayer.name}|0|$firedMillis|$source-suppressed|false"
        val log = (prefs.getString(KEY_LOG, "") ?: "").split('\n').filter { it.isNotBlank() }
        putString(KEY_LOG, (listOf(entry) + log).take(LOG_SIZE).joinToString("\n"))
    }

    data class FireRecord(
        val prayer: AdhanPrayer?,
        val scheduledMillis: Long,
        val firedMillis: Long,
        val source: String,
        val played: Boolean,
    )

    fun fireLog(): List<FireRecord> =
        (prefs.getString(KEY_LOG, "") ?: "").split('\n').filter { it.isNotBlank() }.mapNotNull { line ->
            val p = line.split('|')
            if (p.size < 5) null else FireRecord(
                AdhanPrayer.fromName(p[0]), p[1].toLongOrNull() ?: 0, p[2].toLongOrNull() ?: 0, p[3], p[4] == "true",
            )
        }

    companion object {
        const val FILE = "mahyay_adhan"
        private const val KEY_LAT = "lat_bits"
        private const val KEY_LNG = "lng_bits"
        private const val KEY_MIGRATED = "migration_v2_alarms_done"
        private const val KEY_PICKER_SHOWN = "sound_picker_shown"
        private const val KEY_LAST_REASON = "last_schedule_reason"
        private const val KEY_LAST_SCHEDULE_AT = "last_schedule_at"
        private const val KEY_LOG = "fire_log"
        private const val LOG_SIZE = 40

        /** أي أذان لنفس الصلاة خلال هذه المدة يُعتبر تكرارًا. */
        const val DEDUPE_WINDOW_MS = 10 * 60 * 1000L
    }
}
