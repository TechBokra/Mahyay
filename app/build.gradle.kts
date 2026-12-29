plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// قيم تُمرَّر من خارج المستودع (GitHub Secrets أو ~/.gradle/gradle.properties)، ولا تُكتب هنا أبدًا.
fun secret(name: String): String? =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() }
        ?: System.getenv(name)?.takeIf { it.isNotBlank() }

val uploadKeystorePath = secret("MAHYAY_UPLOAD_KEYSTORE")

/** تطبيق Firebase المسجّل لـ com.mahyay.app.dev (معرّف عام). */
val DEV_FCM_APP = "\"1:219652706812:android:8a4bafe8969d5a285d6279\""

android {
    namespace = "com.mahyay.app"
    compileSdk = 36

    defaultConfig {
        // معرّف التطبيق المنشور على Google Play. لا يُستخدم في Debug (انظر applicationIdSuffix).
        applicationId = "com.mahyay.app"
        // نفس minSdk لنسخة 1.3.1 المنشورة (قرار د6).
        minSdk = 28
        targetSdk = 36
        // 1.3.1 = versionCode 27. الأرقام 28–99 محجوزة لإصلاحات 1.3.x، وبنيات 2.0 تبدأ من 100.
        versionCode = secret("MAHYAY_VERSION_CODE")?.toInt() ?: 100
        versionName = "2.0.0"

        // FCM بدون ملف google-services.json: القيم تأتي من الخارج. فارغة = FCM معطّل.
        buildConfigField("String", "FCM_APP_ID", "\"${secret("MAHYAY_FCM_APP_ID") ?: ""}\"")
        buildConfigField("String", "FCM_API_KEY", "\"${secret("MAHYAY_FCM_API_KEY") ?: ""}\"")
        buildConfigField("String", "FCM_PROJECT_ID", "\"${secret("MAHYAY_FCM_PROJECT_ID") ?: ""}\"")
        buildConfigField("String", "FCM_SENDER_ID", "\"${secret("MAHYAY_FCM_SENDER_ID") ?: ""}\"")
        // M07: معرّف عميل OAuth من نوع «Web» في مشروع Firebase نفسه (لدخول Google). فارغ = زر Google مخفي.
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${secret("MAHYAY_GOOGLE_WEB_CLIENT_ID") ?: ""}\"")
    }

    signingConfigs {
        // مفتاح ثابت لنسخة التجربة فقط (com.mahyay.app.dev) حتى تبقى بصمته مسجّلة في Firebase
        // ويعمل دخول Google. ليس سراً، ولا علاقة له بمفتاح الرفع إلى Play.
        getByName("debug") {
            storeFile = rootProject.file("keys/mahyay-dev.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (uploadKeystorePath != null) {
            create("upload") {
                storeFile = file(uploadKeystorePath)
                storePassword = secret("MAHYAY_UPLOAD_STORE_PASSWORD")
                keyAlias = secret("MAHYAY_UPLOAD_KEY_ALIAS")
                keyPassword = secret("MAHYAY_UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // com.mahyay.app.dev — يتثبت بجانب التطبيق المنشور ولا يستبدله.
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-debug"
            // تطبيق Firebase المسجّل لـ com.mahyay.app.dev (معرّف التطبيق ليس سراً). بدونه تسجّل نسخة التجربة
            // في FCM بمعرّف التطبيق المنشور مع اسم حزمة مختلف، فلا تصلها إعلانات الإدارة.
            if (!secret("MAHYAY_FCM_APP_ID").isNullOrBlank()) {
                buildConfigField("String", "FCM_APP_ID", DEV_FCM_APP)
            }
        }
        release {
            // R8: يحذف ما لا يُستعمل ويسرّع الفتح. ملفات الأذان تُطلب بالاسم، فتحميها res/raw/keep.xml.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // يُوقَّع بمفتاح الرفع فقط إذا مُرِّر من الخارج (CI بأسرار المستودع).
            if (uploadKeystorePath != null) {
                signingConfig = signingConfigs.getByName("upload")
            }
        }
        // نسخة التجربة على الهاتف: بناء الإصدار نفسه (R8) باسم حزمة نسخة التطوير ومفتاحها، فما يُجرَّب هو ما يُنشر.
        create("tryout") {
            initWith(getByName("release"))
            matchingFallbacks += "release"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-debug"
            signingConfig = signingConfigs.getByName("debug")
            if (!secret("MAHYAY_FCM_APP_ID").isNullOrBlank()) buildConfigField("String", "FCM_APP_ID", DEV_FCM_APP)
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    sourceSets.getByName("tryout").res.srcDir("src/debug/res")

    buildFeatures {
        compose = true
        buildConfig = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
        htmlReport = true
        xmlReport = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // M02
    implementation(project(":core:notifications"))
    implementation(project(":shared:ui"))
    implementation(libs.androidx.work.runtime.ktx)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    // M07: الحساب (Google والبريد) ومستند users/{uid}
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.googleid)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)

    // M05: الاستماع
    implementation(libs.media3.exoplayer)
    implementation(libs.media3.session)

    testImplementation(libs.junit)
}

// adhan2 (عبر core:domain) مبنية لـ Java 21، فاختبارات الوحدة تعمل على Java 21.
tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showStandardStreams = false
    }
}
