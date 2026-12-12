# مَحيّاي 2.0 — Android

تطبيق عبادة يومية عربي من Tech Bokra: الصلاة والأذكار والورد وسجل الاستخدام الشخصي.
هذا المستودع هو إصدار أندرويد الجديد المبني بـ Kotlin وJetpack Compose (Material 3).

> الحالة: **M00 — تأسيس المشروع**. التطبيق يفتح على شاشة «اليوم» بمحتوى مؤقت.
> المواقيت والأذان والسجل والمصحف وFirebase والترحيل والتوقيع الإنتاجي مراحل لاحقة.

## المتطلبات

- JDK 17
- Android SDK بمنصة API 36 (Android Studio أو command-line tools)، مع ضبط `ANDROID_HOME` أو ملف `local.properties` يحتوي `sdk.dir=...`
- لا حاجة لتثبيت Gradle؛ استخدم `./gradlew` (Gradle 8.14.3)

## معرّفات التطبيق

| نوع البناء | applicationId | الغرض |
|---|---|---|
| debug | `com.mahyay.app.dev` | نسخة التطوير، تتثبت بجانب التطبيق المنشور |
| release | `com.mahyay.app` | معرّف Google Play (التوقيع الإنتاجي غير مضبوط بعد) |

## أوامر البناء

```bash
./gradlew assembleDebug      # بناء Debug APK
./gradlew lintDebug          # فحص Lint
./gradlew installDebug       # تثبيت على جهاز/محاكي متصل
adb shell am start -n com.mahyay.app.dev/com.mahyay.app.MainActivity
```

على Windows استخدم `gradlew.bat` بدل `./gradlew`.

## مكان الـAPK

```
app/build/outputs/apk/debug/app-debug.apk
```

تقرير Lint: `app/build/reports/lint-results-debug.html`

## CI

`.github/workflows/android.yml` يشغّل `assembleDebug` و`lintDebug` على كل push وPR،
ويرفع Debug APK كـartifact باسم `mahyay-debug-apk` (وتقرير Lint باسم `lint-report`).

## الأمان

لا تُضَف إلى المستودع ملفات توقيع (`*.jks`، `*.keystore`) ولا `google-services.json`
ولا أي أسرار أو إعدادات إنتاج. هذه الملفات مستبعدة في `.gitignore`.
