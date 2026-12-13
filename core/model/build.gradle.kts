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
    api(libs.kotlinx.datetime)
    testImplementation(libs.junit)
}
