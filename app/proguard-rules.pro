# مكتبات Firebase وMedia3 وWorkManager وkotlinx.serialization تحمل قواعدها معها. هنا ما لا تغطيه.

# مزوّد الدخول بحساب Google يُحمَّل بالاسم وقت التشغيل (توثيق Credential Manager).
-if class androidx.credentials.CredentialManager
-keep class androidx.credentials.playservices.** { *; }

# أسماء مكوّنات 1.3.1 ثابتة: منبّهات قديمة على الأجهزة تصل إليها بالاسم.
-keepnames class com.mahyay.app.** extends android.content.BroadcastReceiver
-keepnames class com.mahyay.app.** extends android.app.Service

# أسطر الأخطاء مقروءة في تقارير Play مع ملف mapping.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
