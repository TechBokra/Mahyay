plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.mahyay.app"
    compileSdk = 36

    defaultConfig {
        // معرّف التطبيق المنشور على Google Play. لا يُستخدم في Debug (انظر applicationIdSuffix).
        applicationId = "com.mahyay.app"
        // مؤقت حتى يتأكد في M01 من minSdk الخاص بالنسخة المنشورة.
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "2.0.0-dev"
    }

    buildTypes {
        debug {
            // com.mahyay.app.dev — يتثبت بجانب التطبيق المنشور ولا يستبدله.
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-debug"
        }
        release {
            // التوقيع الإنتاجي وR8 مؤجلان لمرحلة لاحقة. لا إعدادات توقيع في المستودع.
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
        htmlReport = true
        xmlReport = true
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
