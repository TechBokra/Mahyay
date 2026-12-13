// Kotlin خالص بلا أي اعتماد على Android، جاهز للنقل إلى Kotlin Multiplatform (ق4).
plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(17)
    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
    }
}

dependencies {
    api(project(":core:model"))
    // Batoul Apps — Kotlin Multiplatform، ترخيص MIT. 0.0.7 مبنية بـ Kotlin 2.4 فلا تُقرأ بمترجمنا (2.2).
    implementation(libs.adhan2)
    testImplementation(libs.junit)
}

// adhan2 (JVM) مبنية لـ Java 21 (class file 65)، فالاختبارات تعمل على Java 21.
// على أندرويد يحوّلها D8 كأي مكتبة، فلا أثر لذلك على التطبيق.
tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
