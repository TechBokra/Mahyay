// Kotlin خالص بلا أي اعتماد على Android: الحساب نفسه يعمل على أندرويد (jvm) وفي المتصفح (wasmJs).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    kotlin("plugin.serialization") version libs.versions.kotlin.get()
    jacoco
}

// Verify the engine itself, including nested classes, on the existing CI test path.
val engineClasses = layout.buildDirectory.dir("classes/kotlin/jvm/main").map { output ->
    output.asFileTree.matching { include("com/mahyay/core/domain/hifz/HifzEngine*.class") }
}
val engineCoverage by tasks.registering(JacocoCoverageVerification::class) {
    classDirectories.setFrom(engineClasses)
    executionData(layout.buildDirectory.file("jacoco/jvmTest.exec"))
    doFirst { check(!engineClasses.get().isEmpty) }
    violationRules {
        rule {
            limit {
                counter = "LINE"
                minimum = "0.90".toBigDecimal()
            }
        }
    }
}

kotlin {
    jvmToolchain(17)
    jvm()
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs { browser() }

    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
            implementation(project(":core:content"))
            // Batoul Apps — Kotlin Multiplatform (JVM وWasm)، ترخيص MIT. 0.0.7 مبنية بـ Kotlin 2.4 فلا تُقرأ بمترجمنا (2.2).
            implementation(libs.adhan2)
            implementation(libs.kotlinx.serialization.json)
        }
        jvmTest.dependencies {
            implementation(libs.junit)
        }
    }
}

// adhan2 (JVM) مبنية لـ Java 21 (class file 65)، فالاختبارات تعمل على Java 21.
// على أندرويد يحوّلها D8 كأي مكتبة، فلا أثر لذلك على التطبيق.
tasks.withType<Test>().configureEach {
    if (name == "jvmTest") finalizedBy(engineCoverage)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
