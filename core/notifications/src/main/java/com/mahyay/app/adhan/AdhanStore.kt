package com.mahyay.app.adhan

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.mahyay.core.domain.TimeZoneCountry
import com.mahyay.core.model.AsrSchool
import com.mahyay.core.model.CalcMethod
import com.mahyay.core.model.CalcSettings
import java.time.ZoneId

/**
 * إعدادات الأذان وسجل التشغيل، محليًا على الجهاز فقط (لا تُرفع إلى Firestore).
 * SharedPreferences لأن المستقبِلات تقرؤها بسرعة ومن أي خيط.
 */
class AdhanStore(context: Context) {
    private val prefs: SharedPreferences = deviceProtectedPrefs(context.applicationContext)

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

    /**
     * عند غياب الموقع: القاهرة، كما كان 1.3.1 يفعل، حتى لا يصمت الأذان عند من رقّى دون موقع محفوظ.
     * الشاشة تقول ذلك صراحة وتطلب تحديد الموقع، فلا افتراض صامت.
     */
    fun effectiveLocation(): GeoPoint = location ?: GeoPoint.CAIRO

    /** معرّف المدينة إن اختيرت يدوياً (Cities)؛ null = GPS أو غير محدد. */
    var locationCityId: String?
        get() = prefs.getString(KEY_CITY, null)
        set(value) = prefs.edit { if (value == null) remove(KEY_CITY) else putString(KEY_CITY, value) }

    // --- إعدادات الحساب ---
    /** رمز الدولة المختار أو المنقول من 1.3.1؛ null = يُستنتج من المنطقة الزمنية. */
    var countryCode: String?
        get() = prefs.getString(KEY_COUNTRY, null)
        set(value) = prefs.edit { if (value == null) remove(KEY_COUNTRY) else putString(KEY_COUNTRY, value.uppercase()) }

    /** طريقة اختارها المستخدم يدوياً؛ null = حسب الدولة. */
    var calcMethod: CalcMethod?
        get() = prefs.getString(KEY_METHOD, null)?.let { runCatching { CalcMethod.valueOf(it) }.getOrNull() }
        set(value) = prefs.edit { if (value == null) remove(KEY_METHOD) else putString(KEY_METHOD, value.name) }

    var asrSchool: AsrSchool
        get() = prefs.getString(KEY_ASR, null)?.let { runCatching { AsrSchool.valueOf(it) }.getOrNull() } ?: AsrSchool.SHAFI
        set(value) = prefs.edit { putString(KEY_ASR, value.name) }

    var hijriOffset: Int
        get() = prefs.getInt(KEY_HIJRI_OFFSET, 0).coerceIn(-1, 1)
        set(value) = prefs.edit { putInt(KEY_HIJRI_OFFSET, value.coerceIn(-1, 1)) }

    fun calcSettings(zone: ZoneId = ZoneId.systemDefault()): CalcSettings = CalcSettings(
        countryCode = countryCode ?: TimeZoneCountry.countryFor(zone.id),
        method = calcMethod,
        asr = asrSchool,
        hijriOffset = hijriOffset,
    )

    /** صوت الأذان الكامل: اسم ملف في res/raw. الافتراضي أذان بيروت (CC BY 4.0). */
    var fullAdhanVoice: String
        get() = prefs.getString(KEY_FULL_VOICE, null)?.takeIf { it in FULL_VOICES } ?: FULL_VOICES.first()
        set(value) = prefs.edit { putString(KEY_FULL_VOICE, value.takeIf { it in FULL_VOICES } ?: FULL_VOICES.first()) }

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
        /**
         * التخزين المحمي بالجهاز: يُقرأ بعد إعادة التشغيل وقبل فتح القفل (LOCKED_BOOT_COMPLETED)،
         * فيعمل الأذان قبل أن يفتح المستخدم هاتفه. يُنقل إليه ملف الإعدادات القديم مرة واحدة بعد الفتح.
         */
        private fun deviceProtectedPrefs(app: Context): SharedPreferences {
            val dp = app.createDeviceProtectedStorageContext()
            if (LockState.isUnlocked(app)) {
                val meta = dp.getSharedPreferences(META_FILE, Context.MODE_PRIVATE)
                if (!meta.getBoolean(KEY_MOVED, false)) {
                    dp.moveSharedPreferencesFrom(app, FILE)
                    meta.edit { putBoolean(KEY_MOVED, true) }
                }
            }
            return dp.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        }

        private const val META_FILE = "mahyay_dp_meta"
        private const val KEY_MOVED = "adhan_prefs_moved"

        const val FILE = "mahyay_adhan"
        private const val KEY_LAT = "lat_bits"
        private const val KEY_LNG = "lng_bits"
        private const val KEY_MIGRATED = "migration_v2_alarms_done"
        private const val KEY_PICKER_SHOWN = "sound_picker_shown"
        private const val KEY_LAST_REASON = "last_schedule_reason"
        private const val KEY_LAST_SCHEDULE_AT = "last_schedule_at"
        private const val KEY_LOG = "fire_log"
        private const val KEY_COUNTRY = "calc_country"
        private const val KEY_METHOD = "calc_method"
        private const val KEY_ASR = "calc_asr"
        private const val KEY_HIJRI_OFFSET = "hijri_offset"
        private const val KEY_FULL_VOICE = "full_adhan_voice"
        private const val KEY_CITY = "location_city_id"

        /** ملفات الأذان الكامل المرخّصة (content/LICENSES.md). الأول هو الافتراضي لمن لم يختر. */
        val FULL_VOICES = listOf("adhan_full_mahyay", "adhan_full", "adhan_full_cairo")
        private const val LOG_SIZE = 40

        /** أي أذان لنفس الصلاة خلال هذه المدة يُعتبر تكرارًا. */
        const val DEDUPE_WINDOW_MS = 10 * 60 * 1000L
    }
}
