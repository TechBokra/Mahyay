package com.mahyay.app.adhan

import android.content.Context
import android.os.UserManager

/**
 * قبل أول فتح للقفل بعد إعادة التشغيل لا يُقرأ إلا التخزين المحمي بالجهاز.
 * WorkManager وFirebase وملفات Flutter القديمة تنتظر الفتح.
 */
object LockState {
    fun isUnlocked(context: Context): Boolean =
        context.getSystemService(UserManager::class.java)?.isUserUnlocked ?: true
}
