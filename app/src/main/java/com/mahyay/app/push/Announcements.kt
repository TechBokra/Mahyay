package com.mahyay.app.push

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.mahyay.app.R
import com.mahyay.app.adhan.AdhanNotifications

/**
 * الإعلانات العامة عبر FCM: موضوع واحد all_users، والإرسال من
 * Firebase Console ← Messaging. لا مفتاح إرسال داخل التطبيق.
 * الأذان وتذكيرات الأذكار محلية ولا تمر من هنا أبدًا.
 */
object Announcements {
    const val TOPIC = "all_users"
    const val PREF_STATUS = "push.status"
    private const val TAG = "Announcements"

    val isConfigured: Boolean get() = com.mahyay.app.account.FirebaseSetup.isConfigured

    fun init(context: Context) {
        if (!com.mahyay.app.account.FirebaseSetup.ensure(context)) {
            Log.i(TAG, "FCM not configured for this build; announcements disabled")
            return
        }
        // نتيجة الاشتراك تُحفظ لتظهر في شاشة الإشعارات («إعلانات الإدارة»)، فيُعرف سبب عدم الوصول دون أدوات.
        val prefs = context.getSharedPreferences("mahyay_ui", Context.MODE_PRIVATE)
        FirebaseMessaging.getInstance().subscribeToTopic(TOPIC)
            .addOnCompleteListener {
                Log.i(TAG, "subscribe $TOPIC ok=${it.isSuccessful}", it.exception)
                prefs.edit().putString(PREF_STATUS, if (it.isSuccessful) "ok" else "fail:" + (it.exception?.message ?: "?").take(120)).apply()
            }
    }

    fun show(context: Context, title: String?, body: String?) {
        // يُجلب الصندوق عند أول عودة للتطبيق دون انتظار ربع الساعة.
        context.getSharedPreferences("mahyay_ui", Context.MODE_PRIVATE).edit().putString("content.inbox.checkedAt", "0").apply()
        if (!AdhanNotifications.canPost(context)) return
        val notification = NotificationCompat.Builder(context, AdhanNotifications.CHANNEL_ANNOUNCEMENTS)
            .setSmallIcon(com.mahyay.core.notifications.R.drawable.ic_stat_adhan)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(
                android.app.PendingIntent.getActivity(
                    context, 7801,
                    com.mahyay.app.adhan.AppIntents.launch(context).putExtra(com.mahyay.app.adhan.AdhkarReminders.PREF_OPEN, "inbox"),
                    android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            .build()
        try {
            NotificationManagerCompat.from(context).notify((System.currentTimeMillis() % 100000).toInt(), notification)
        } catch (_: SecurityException) {
        }
    }
}

/** يعرض الإعلان حين يكون التطبيق في المقدمة (في الخلفية يعرضه النظام)، ويستقبل الإشعار ذا الموعد في الحالين. */
class AnnouncementsService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        if (TimedNotices.accept(this, message.data)) return
        val n = message.notification ?: return
        Announcements.show(this, n.title, n.body)
    }

    override fun onNewToken(token: String) {
        // الاشتراك في الموضوع يكفي؛ لا نحفظ الرمز في Firestore.
        if (Announcements.isConfigured) FirebaseMessaging.getInstance().subscribeToTopic(Announcements.TOPIC)
    }
}
