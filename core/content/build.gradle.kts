import java.util.Base64

plugins {
    alias(libs.plugins.kotlin.multiplatform)
}

// Embed the same resource on JVM and browser Wasm without a network request.
val sourceFile = layout.projectDirectory.file("src/commonMain/resources/content/sources.json")
val indexFile = layout.projectDirectory.file("src/commonMain/resources/metadata/quran-index.json")
val generatedRegistry = layout.buildDirectory.dir("generated/sources/registry")
val embedRegistry by tasks.registering {
    inputs.files(sourceFile, indexFile)
    outputs.dir(generatedRegistry)
    doLast {
        val file = generatedRegistry.get().file("BundledRegistry.kt").asFile
        file.parentFile.mkdirs()
        val encoded = Base64.getEncoder().encodeToString(sourceFile.asFile.readBytes())
        val index = Base64.getEncoder().encodeToString(indexFile.asFile.readBytes())
        file.writeText("""
            package com.mahyay.core.content

            internal fun bundledRegistry(): String =
                kotlin.io.encoding.Base64.decode("$encoded").decodeToString(throwOnInvalidSequence = true)

            internal fun bundledQuranIndex(): String =
                kotlin.io.encoding.Base64.decode("$index").decodeToString(throwOnInvalidSequence = true)
        """.trimIndent())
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
        commonMain {
            kotlin.srcDir(embedRegistry)
            dependencies {
                api(project(":core:model"))
                implementation(libs.kotlinx.serialization.json)
            }
        }
        jvmTest.dependencies {
            implementation(libs.junit)
        }
    }
}

val repositoryContent = rootProject.layout.projectDirectory.dir("content")
val resourceContent = sourceFile.asFile.parentFile
tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
    inputs.dir(repositoryContent)
    inputs.dir(resourceContent)
    systemProperty("repository.content", repositoryContent.asFile.absolutePath)
    systemProperty("module.content", resourceContent.absolutePath)
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
