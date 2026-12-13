package com.mahyay.app.push

import android.content.Context
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.mahyay.app.BuildConfig
import com.mahyay.app.R
import com.mahyay.app.adhan.AdhanNotifications

/**
 * الإعلانات العامة عبر FCM: موضوع واحد all_users، والإرسال من
 * Firebase Console ← Messaging. لا مفتاح إرسال داخل التطبيق.
 * الأذان وتذكيرات الأذكار محلية ولا تمر من هنا أبدًا.
 */
object Announcements {
    const val TOPIC = "all_users"
    private const val TAG = "Announcements"

    val isConfigured: Boolean
        get() = BuildConfig.FCM_APP_ID.isNotBlank() && BuildConfig.FCM_API_KEY.isNotBlank() &&
            BuildConfig.FCM_PROJECT_ID.isNotBlank() && BuildConfig.FCM_SENDER_ID.isNotBlank()

    fun init(context: Context) {
        if (!isConfigured) {
            Log.i(TAG, "FCM not configured for this build; announcements disabled")
            return
        }
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId(BuildConfig.FCM_APP_ID)
                    .setApiKey(BuildConfig.FCM_API_KEY)
                    .setProjectId(BuildConfig.FCM_PROJECT_ID)
                    .setGcmSenderId(BuildConfig.FCM_SENDER_ID)
                    .build(),
            )
        }
        FirebaseMessaging.getInstance().subscribeToTopic(TOPIC)
            .addOnCompleteListener { Log.i(TAG, "subscribe $TOPIC ok=${it.isSuccessful}") }
    }
}

/** يعرض الإعلان حين يكون التطبيق في المقدمة (في الخلفية يعرضه النظام على قناة announcements). */
class AnnouncementsService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val n = message.notification ?: return
        if (!AdhanNotifications.canPost(this)) return
        val notification = NotificationCompat.Builder(this, AdhanNotifications.CHANNEL_ANNOUNCEMENTS)
            .setSmallIcon(com.mahyay.core.notifications.R.drawable.ic_stat_adhan)
            .setContentTitle(n.title)
            .setContentText(n.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(n.body))
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(this).notify((System.currentTimeMillis() % 100000).toInt(), notification)
        } catch (_: SecurityException) {
        }
    }

    override fun onNewToken(token: String) {
        // الاشتراك في الموضوع يكفي؛ لا نحفظ الرمز في Firestore.
        if (Announcements.isConfigured) FirebaseMessaging.getInstance().subscribeToTopic(Announcements.TOPIC)
    }
}
