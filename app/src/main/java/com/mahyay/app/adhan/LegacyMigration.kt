package com.mahyay.app.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.mahyay.app.AthanAlarmReceiver
import com.mahyay.core.domain.LegacyHijriSetting
import org.json.JSONObject

/**
 * تسليم 1.3.1 → 2.0. يعمل مرة واحدة عند MY_PACKAGE_REPLACED، أو عند أول
 * منبّه قديم، أو عند أول فتح — أيها أسبق.
 *
 * الترتيب مقصود: نضبط الخانات الجديدة أولًا، ثم نلغي القديم، حتى لا تمر
 * لحظة بلا منبّه. وأي منبّه قديم يفوت الإلغاء يصطدم بمنع التكرار في المستقبِل.
 */
object LegacyMigration {
    private const val TAG = "LegacyMigration"

    /** ملف shared_preferences في Flutter (الواجهة القديمة SharedPreferences.getInstance). */
    const val FLUTTER_PREFS = "FlutterSharedPreferences"

    /** ملف المنبّهات الأصلية في 1.3.1 (AthanBootReceiver). */
    const val LEGACY_NATIVE_PREFS = "AthanNativeAlarms"
    const val LEGACY_NATIVE_KEY = "scheduled_alarms_json"

    /** مستقبِل android_alarm_manager_plus — غير موجود في 2.0، فمنبّهاته لا تعمل، لكننا ننظّفها. */
    const val ALARM_MANAGER_PLUS_RECEIVER = "dev.fluttercommunity.plus.androidalarmmanager.AlarmBroadcastReceiver"

    /** البادئة التي يضعها Flutter قبل الأرقام العشرية المحفوظة كنص. */
    const val FLUTTER_DOUBLE_PREFIX = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBEb3VibGUu"

    /** كل المعرّفات التي قد يكون 1.3.1 ضبطها: 1–10، 100–129 … 500–529، 9999. */
    val legacyIds: List<Int> = (1..10) + (1..5).flatMap { p -> (0..29).map { p * 100 + it } } + 9999

    data class Result(val location: GeoPoint?, val nativeCancelled: Int, val pluginCancelled: Int)

    @Synchronized
    fun run(context: Context, reason: String): Result? {
        val store = AdhanStore(context)
        if (store.legacyMigrationDone) return null

        // 1) الموقع
        val flutter = context.getSharedPreferences(FLUTTER_PREFS, Context.MODE_PRIVATE)
        val lat = decodeFlutterDouble(flutter.all["flutter.last_latitude"])
        val lng = decodeFlutterDouble(flutter.all["flutter.last_longitude"])
        val location = if (lat != null && lng != null && lat in -90.0..90.0 && lng in -180.0..180.0) GeoPoint(lat, lng) else null
        if (location != null && store.location == null) store.location = location

        // 1ب) إعداد الهجري في 1.3.1 = اسم دولة: ننقل الدولة (بذرة طريقة الحساب) والتعديل.
        LegacyHijriSetting.migrate(flutter.all["flutter.hijri_adjustment"] as? String)?.let { m ->
            if (store.countryCode == null && m.countryCode != null) store.countryCode = m.countryCode
            store.hijriOffset = m.hijriOffset
        }

        // 2) الخانات الجديدة أولًا
        AdhanScheduler.scheduleAll(context, reason = "migration:$reason")

        // 3) إلغاء منبّهات 1.3.1
        val am = context.getSystemService(AlarmManager::class.java)
        val nativePrefs = context.getSharedPreferences(LEGACY_NATIVE_PREFS, Context.MODE_PRIVATE)
        val savedIds = runCatching {
            JSONObject(nativePrefs.getString(LEGACY_NATIVE_KEY, null) ?: "{}").keys().asSequence()
                .mapNotNull { it.toIntOrNull() }.toList()
        }.getOrDefault(emptyList())
        val ids = (legacyIds + savedIds).distinct()

        var nativeCancelled = 0
        var pluginCancelled = 0
        for (id in ids) {
            val native = Intent(context, AthanAlarmReceiver::class.java).setAction(AthanAlarmReceiver.ACTION_PLAY_ATHAN)
            PendingIntent.getBroadcast(context, id, native, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                ?.let { am.cancel(it); it.cancel(); nativeCancelled++ }

            val plugin = Intent().setClassName(context.packageName, ALARM_MANAGER_PLUS_RECEIVER)
            PendingIntent.getBroadcast(context, id, plugin, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                ?.let { am.cancel(it); it.cancel(); pluginCancelled++ }
        }
        nativePrefs.edit().remove(LEGACY_NATIVE_KEY).apply()

        store.legacyMigrationDone = true
        Log.i(TAG, "done reason=$reason location=${location != null} native=$nativeCancelled plugin=$pluginCancelled")
        return Result(location, nativeCancelled, pluginCancelled)
    }

    /** يفك رقمًا عشريًا كما يحفظه Flutter: نص ببادئة، أو Float، أو Long بتمثيل البتات. */
    fun decodeFlutterDouble(raw: Any?): Double? = when (raw) {
        is String -> raw.removePrefix(FLUTTER_DOUBLE_PREFIX).toDoubleOrNull()
        is Float -> raw.toDouble()
        is Double -> raw
        is Long -> java.lang.Double.longBitsToDouble(raw)
        is Int -> raw.toDouble()
        else -> null
    }
}
