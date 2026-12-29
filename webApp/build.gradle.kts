// نسخة الويب: تطبيق Compose Multiplatform يعمل في المتصفح (Kotlin/Wasm) بالواجهة المشتركة نفسها.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName.set("mahyay")
        browser {
            commonWebpackConfig { outputFileName = "mahyay.js" }
        }
        binaries.executable()
    }

    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
        optIn.add("kotlin.js.ExperimentalWasmJsInterop")
    }

    sourceSets {
        wasmJsMain.dependencies {
            implementation(project(":shared:ui"))
            implementation(compose.runtime)
            implementation(compose.ui)
            implementation(compose.material3)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            // قاعدة المناطق الزمنية لـ kotlinx-datetime في المتصفح (التوقيت الصيفي في مصر وغيرها).
            implementation(npm("@js-joda/timezone", "2.22.0"))
        }
    }
}
