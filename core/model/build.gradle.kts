// Kotlin خالص بلا أي اعتماد على Android: يعمل على أندرويد (jvm) وفي المتصفح (wasmJs).
plugins {
    alias(libs.plugins.kotlin.multiplatform)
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
            api(libs.kotlinx.datetime)
        }
        jvmTest.dependencies {
            implementation(libs.junit)
        }
    }
}
