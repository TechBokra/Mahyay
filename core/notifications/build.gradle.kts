// محرك الأذان على أندرويد: الجدولة، والمستقبِلات، وخدمة الصوت، والقنوات، والصحة، والإعدادات المحلية.
// الحزمة ما زالت com.mahyay.app.adhan حتى لا تتغير أسماء المكوّنات في الـManifest
// ولا مفاتيح الإعدادات المحفوظة؛ تقسيمها إلى core:data يأتي لاحقاً.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.mahyay.core.notifications"
    compileSdk = 36

    defaultConfig {
        minSdk = 28
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = false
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
    api(project(":core:domain"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime.ktx)
    testImplementation(libs.junit)
}

// adhan2 (عبر core:domain) مبنية لـ Java 21، فاختبارات الوحدة تعمل على Java 21.
tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
