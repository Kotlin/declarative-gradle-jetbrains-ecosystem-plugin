package org.jetbrains.kotlin.gradle.declarative

import org.gradle.api.logging.LogLevel
import org.gradle.util.GradleVersion
import org.jetbrains.kotlin.gradle.declarative.testDsl.BaseTest
import org.jetbrains.kotlin.gradle.declarative.testDsl.BuildOptions
import org.jetbrains.kotlin.gradle.declarative.testDsl.GradleTest
import org.jetbrains.kotlin.gradle.declarative.testDsl.TestVersions
import org.jetbrains.kotlin.gradle.declarative.testDsl.assertCompilerArgument
import org.jetbrains.kotlin.gradle.declarative.testDsl.assertAllToBeExecutedTasksPassed
import org.jetbrains.kotlin.gradle.declarative.testDsl.assertOutputContains
import org.jetbrains.kotlin.gradle.declarative.testDsl.assertTasksExecuted
import org.jetbrains.kotlin.gradle.declarative.testDsl.build
import org.jetbrains.kotlin.gradle.declarative.testDsl.buildAndFail
import org.jetbrains.kotlin.gradle.declarative.testDsl.jdk21Info
import org.jetbrains.kotlin.gradle.declarative.testDsl.project
import org.jetbrains.kotlin.gradle.declarative.testDsl.source
import org.junit.jupiter.api.DisplayName
import java.nio.file.Paths
import kotlin.io.path.writeText

@DisplayName("Library project type")
class LibraryProjectTypeTest : BaseTest() {

    @DisplayName("smoke test")
    @GradleTest
    fun testSmoke(gradleVersion: GradleVersion) {
        project("base-ecosystem-project", gradleVersion) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm, common, web, ios)
                |}
                """.trimMargin()
            )

            build("help") {
                assertOutputContains("JetbrainsEcosystemPlugin applied to settings")
            }
        }
    }

    @DisplayName("Jvm only platform")
    @GradleTest
    fun testJvm(gradleVersion: GradleVersion) {
        project("base-ecosystem-project", gradleVersion) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm)
                |}
                """.trimMargin()
            )

            build("help") {
                assertOutputContains("Enabling Kotlin/JVM plugin")
            }
        }
    }

    @DisplayName("Jvm and common platform")
    @GradleTest
    fun testJvmAndCommon(gradleVersion: GradleVersion) {
        project("base-ecosystem-project", gradleVersion) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm, common)
                |}
                """.trimMargin()
            )

            build("help") {
                assertOutputContains("Enabling Kotlin/KMP plugin with 'jvm()' target")
            }
        }
    }

    @DisplayName("Add dependency to jvm project")
    @GradleTest
    fun testJvmAddDependencies(gradleVersion: GradleVersion) {
        project("base-ecosystem-project", gradleVersion) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm)
                |    
                |    dependencies {
                |        api("org.jetbrains.kotlinx:kotlinx-coroutines-core:${TestVersions.Dependencies.COROUTINES}")
                |        implementation("org.jetbrains.kotlinx:kotlinx-datetime:${TestVersions.Dependencies.DATETIME}")
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir().source("com/example/coroutines.kt") {
                //language=kotlin
                """
                |package com.example
                |
                |import kotlinx.coroutines.*
                |import java.time.LocalDate
                |import kotlinx.datetime.*
                |
                |fun main() = runBlocking { 
                |   println("Hello, DCL!")
                |   val day = LocalDate(2020, 2, 21)
                |   val yearMonth: YearMonth = day.yearMonth    
                |}
                """.trimMargin()
            }

            build("compileKotlin") {
                assertTasksExecuted(":compileKotlin")
            }
        }
    }

    @DisplayName("Add platform dependency to jvm project")
    @GradleTest
    fun testAddJvmPlatformDependencies(gradleVersion: GradleVersion) {
        project("base-ecosystem-project", gradleVersion) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm)
                |    
                |    dependencies {
                |        jvmPlatform {
                |            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:${TestVersions.Dependencies.COROUTINES}")
                |            implementation("org.jetbrains.kotlinx:kotlinx-datetime:${TestVersions.Dependencies.DATETIME}")
                |        }
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir().source("com/example/coroutines.kt") {
                //language=kotlin
                """
                |package com.example
                |
                |import kotlinx.coroutines.*
                |import java.time.LocalDate
                |import kotlinx.datetime.*
                |
                |fun main() = runBlocking { 
                |   println("Hello, DCL!")
                |   val day = LocalDate(2020, 2, 21)
                |   val yearMonth: YearMonth = day.yearMonth    
                |}
                """.trimMargin()
            }

            build("compileKotlin") {
                assertTasksExecuted(":compileKotlin")
            }
        }
    }

    @DisplayName("Add common dependency")
    @GradleTest
    fun testAddCommonDependency(gradleVersion: GradleVersion) {
        project(
            "base-ecosystem-project",
            gradleVersion,
            buildOptions = defaultBuildOptions.copy(isolatedProjects = BuildOptions.IsolatedProjectsMode.DISABLED),
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm, web)
                |    
                |    dependencies {
                |        api("org.jetbrains.kotlinx:kotlinx-coroutines-core:${TestVersions.Dependencies.COROUTINES}")
                |        implementation("org.jetbrains.kotlinx:kotlinx-datetime:${TestVersions.Dependencies.DATETIME}")
                |    }
                |}
                """.trimMargin()
            )

            setOf("jvmMain", "webMain").forEach {
                kotlinSourcesDir(it).source("com/example/coroutines.kt") {
                    //language=kotlin
                    """
                |package com.example
                |
                |import kotlinx.coroutines.*
                |import kotlinx.datetime.*
                |
                |suspend fun main() = coroutineScope {
                |    async { 
                |        println(DatePeriod().toString())
                |    }
                |}
                """.trimMargin()
                }
            }

            build(
                "compileKotlinJvm",
                "compileKotlinJs",
                "compileKotlinWasmJs",
            ) {
                assertTasksExecuted(
                    ":compileKotlinJvm",
                    ":compileKotlinJs",
                    ":compileKotlinWasmJs",
                )
            }
        }
    }

    @DisplayName("Add platform dependencies")
    @GradleTest
    fun testAddPlatformDependencies(gradleVersion: GradleVersion) {
        project(
            "base-ecosystem-project",
            gradleVersion,
            buildOptions = defaultBuildOptions.copy(isolatedProjects = BuildOptions.IsolatedProjectsMode.DISABLED),
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm, web)
                |    
                |    dependencies {
                |        jvmPlatform {
                |            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:${TestVersions.Dependencies.COROUTINES}")
                |            implementation("org.jetbrains.kotlinx:kotlinx-datetime:${TestVersions.Dependencies.DATETIME}")
                |        }
                |        
                |        webPlatform {
                |            api("org.jetbrains.kotlinx:kotlinx-coroutines-core:${TestVersions.Dependencies.COROUTINES}")
                |            implementation("org.jetbrains.kotlinx:kotlinx-datetime:${TestVersions.Dependencies.DATETIME}")
                |        }
                |    }
                |}
                """.trimMargin()
            )

            setOf("jvmMain", "webMain").forEach {
                kotlinSourcesDir(it).source("com/example/coroutines.kt") {
                    //language=kotlin
                    """
                |package com.example
                |
                |import kotlinx.coroutines.*
                |import kotlinx.datetime.*
                |
                |suspend fun main() = coroutineScope {
                |    async { 
                |        println(DatePeriod().toString())
                |    }
                |}
                """.trimMargin()
                }
            }

            build(
                "compileKotlinJvm",
                "compileKotlinJs",
                "compileKotlinWasmJs",
            ) {
                assertTasksExecuted(
                    ":compileKotlinJvm",
                    ":compileKotlinJs",
                    ":compileKotlinWasmJs",
                )
            }
        }
    }

    @DisplayName("it is possible configure JVM toolchain")
    @GradleTest
    fun testJvmToolchainConfiguration(
        gradleVersion: GradleVersion
    ) {
        project("base-ecosystem-project", gradleVersion) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm)
                |    
                |    jvmPlatform {
                |        toolchain {
                |            releaseVersion = 21
                |        }
                |    }
                |}
                """.trimMargin()
            )

            build("assemble", "-Pkotlin.internal.compiler.arguments.log.level=warning") {
                assertTasksExecuted(":compileKotlin")
                assertCompilerArgument(
                    ":compileKotlin",
                    "-jvm-target 21",
                    logLevel = LogLevel.INFO,
                )
                assertCompilerArgument(
                    ":compileKotlin",
                    "-jdk-home ${jdk21Info.javaHome.absolutePath}",
                    logLevel = LogLevel.INFO,
                )
            }
        }
    }

    @DisplayName("Jvm-only: configure compiler options")
    @GradleTest
    fun testJvmCompilerOptions(
        gradleVersion: GradleVersion
    ) {
        project("base-ecosystem-project", gradleVersion) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm)
                |    
                |    kotlin {
                |        compilerOptions {
                |            languageVersion = KOTLIN_2_2
                |            allWarningsAsErrors = true
                |        }
                |    }
                |    
                |    jvmPlatform {
                |        kotlin {
                |            compilerOptions {
                |                languageVersion = KOTLIN_2_3
                |                jvmDefault = ENABLE
                |            }
                |        }
                |    }
                |}
                """.trimMargin()
            )

            build("assemble", "-Pkotlin.internal.compiler.arguments.log.level=warning") {
                assertTasksExecuted(":compileKotlin")

                assertCompilerArgument(
                    ":compileKotlin",
                    "-language-version 2.3",
                    logLevel = LogLevel.INFO,
                )
                assertCompilerArgument(
                    ":compileKotlin",
                    "-Werror",
                    logLevel = LogLevel.INFO,
                )
                assertCompilerArgument(
                    ":compileKotlin",
                    "-jvm-default=enable",
                    logLevel = LogLevel.INFO,
                )
            }
        }
    }

    @DisplayName("KMP: configure compiler options")
    @GradleTest
    fun testKmpCompilerOptions(
        gradleVersion: GradleVersion
    ) {
        project(
            "base-ecosystem-project",
            gradleVersion,
            buildOptions = defaultBuildOptions.copy(isolatedProjects = BuildOptions.IsolatedProjectsMode.DISABLED)
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm, web)
                |    
                |    kotlin {
                |        compilerOptions {
                |            languageVersion = KOTLIN_2_5
                |            allWarningsAsErrors = true
                |        }
                |    }
                |    
                |    jvmPlatform {
                |        kotlin {
                |            compilerOptions {
                |                languageVersion = KOTLIN_2_5
                |                jvmDefault = ENABLE
                |            }
                |        }
                |    }
                |    
                |    webPlatform {
                |        kotlin {
                |            compilerOptions {
                |               languageVersion = KOTLIN_2_5
                |            }
                |        }
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir("commonMain").source("src/kotlin/main.kt") {
                //language=kotlin
                """
                |package org.example
                |
                |fun main() {
                |   println("Hello")
                |}
                """.trimMargin()
            }

            build("assemble", "-Pkotlin.internal.compiler.arguments.log.level=warning") {
                assertTasksExecuted(":compileKotlinJvm", ":compileKotlinJs", ":compileKotlinWasmJs")

                assertCompilerArgument(
                    ":compileKotlinJvm",
                    "-language-version 2.5",
                    logLevel = LogLevel.INFO,
                )
                assertCompilerArgument(
                    ":compileKotlinJvm",
                    "-Werror",
                    logLevel = LogLevel.INFO,
                )
                assertCompilerArgument(
                    ":compileKotlinJvm",
                    "-jvm-default=enable",
                    logLevel = LogLevel.INFO,
                )
                assertCompilerArgument(
                    ":compileKotlinJs",
                    "-language-version 2.5",
                    logLevel = LogLevel.INFO,
                )
                assertCompilerArgument(
                    ":compileKotlinWasmJs",
                    "-language-version 2.5",
                    logLevel = LogLevel.INFO,
                )
            }
        }
    }

    @DisplayName("with Kotlin serialization")
    @GradleTest
    fun testKotlinSerializationFeature(gradleVersion: GradleVersion) {
        project(
            "base-ecosystem-project",
            gradleVersion,
            buildOptions = defaultBuildOptions.copy(isolatedProjects = BuildOptions.IsolatedProjectsMode.DISABLED)
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm, web)
                |    
                |    kotlin {
                |        serialization {
                |            enabledFormats = listOf("json")
                |        }
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir("commonMain").source("main.kt") {
                //language=kotlin
                """
                |package org.example
                |
                |import kotlinx.serialization.*
                |import kotlinx.serialization.json.*
                |
                |@Serializable 
                |data class Project(val name: String, val language: String)
                |
                |fun main() {
                |    println("Hello, web application!")
                |    
                |    val data = Project("kotlinx.serialization", "Kotlin")
                |    val string = Json.encodeToString(data)  
                |}
                """.trimMargin()
            }

            build("compileKotlinJvm") {
                assertTasksExecuted(":compileKotlinJvm")
            }
        }
    }

    @DisplayName("common test dependencies is possible to configure")
    @GradleTest
    fun testCommonTestDependencies(gradleVersion: GradleVersion) {
        project(
            "base-ecosystem-project",
            gradleVersion,
            buildOptions = defaultBuildOptions.copy(
                // Fixme: JavaCompile inputs are causing CC serialization error
                configurationCache = BuildOptions.ConfigurationCacheValue.DISABLED,
                isolatedProjects = BuildOptions.IsolatedProjectsMode.DISABLED
            )
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm, web)
                |    
                |    testing {
                |        dependencies {
                |            implementation("org.jetbrains.kotlin:kotlin-test")
                |        }
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir("commonTest").source("someTest.kt") {
                //language=kotlin
                """
                |package org.example
                |
                |import kotlin.test.assertEquals
                |import kotlin.test.Test
                |
                |class OneTest {
                |     @Test
                |     fun testOne() {
                |          assertEquals(1, 0 + 1)
                |     }    
                |}
                """.trimMargin()
            }

            build("jvmTest", "jsTest") {
                assertTasksExecuted(":jvmTest", ":jsTest")
            }
        }
    }

    @DisplayName("platform test dependencies is possible to configure")
    @GradleTest
    fun testPlatformTestDependencies(gradleVersion: GradleVersion) {
        project(
            "base-ecosystem-project",
            gradleVersion,
            buildOptions = defaultBuildOptions.copy(
                // Fixme: JavaCompile inputs are causing CC serialization error
                configurationCache = BuildOptions.ConfigurationCacheValue.DISABLED,
                isolatedProjects = BuildOptions.IsolatedProjectsMode.DISABLED
            )
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm, web)
                |    
                |    testing {
                |        dependencies {
                |            jvmPlatform {
                |                implementation("org.jetbrains.kotlin:kotlin-test")
                |            }
                |            webPlatform {
                |                implementation("org.jetbrains.kotlin:kotlin-test")
                |            }
                |        }
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir("commonTest").source("someTest.kt") {
                //language=kotlin
                """
                |package org.example
                |
                |import kotlin.test.assertEquals
                |import kotlin.test.Test
                |
                |class OneTest {
                |     @Test
                |     fun testOne() {
                |          assertEquals(1, 0 + 1)
                |     }    
                |}
                """.trimMargin()
            }

            build("jvmTest", "jsTest") {
                assertTasksExecuted(":jvmTest", ":jsTest")
            }
        }
    }

    @DisplayName("Jvm-only dependencies is possible to configure")
    @GradleTest
    fun testJvmDependencies(gradleVersion: GradleVersion) {
        project(
            "base-ecosystem-project",
            gradleVersion,
            buildOptions = defaultBuildOptions.copy(
                // Fixme: JavaCompile inputs are causing CC serialization error
                configurationCache = BuildOptions.ConfigurationCacheValue.DISABLED,
                isolatedProjects = BuildOptions.IsolatedProjectsMode.DISABLED
            )
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm)
                |    
                |    testing {
                |        dependencies {
                |            implementation("org.jetbrains.kotlin:kotlin-test")
                |        }
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir("test").source("someTest.kt") {
                //language=kotlin
                """
                |package org.example
                |
                |import kotlin.test.assertEquals
                |import kotlin.test.Test
                |
                |class OneTest {
                |     @Test
                |     fun testOne() {
                |          assertEquals(1, 0 + 1)
                |     }    
                |}
                """.trimMargin()
            }

            build("test") {
                assertTasksExecuted(":test")
            }
        }
    }

    @DisplayName("Generic publishing configuration")
    @GradleTest
    fun testGenericPublishingConfiguration(gradleVersion: GradleVersion) {
        project(
            "base-ecosystem-project",
            gradleVersion,
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(jvm)
                |    
                |    publishing {
                |        group = "org.example"
                |        version = "1.0.0"
                |    }
                |}
                """.trimMargin()
            )

            build("help")
        }
    }

    @DisplayName("Android platform")
    @GradleTest
    fun testAndroidPlatform(gradleVersion: GradleVersion) {
        // Clean the Test Kit caches just in case another test with the flag disabled was executed earlier
        Paths.get(".").resolve("build/testKitCache/").toFile().deleteRecursively()

        project("base-ecosystem-project", gradleVersion) {
            gradleProperties.writeText(
                """
                |android.experimental.declarative=true
                |android.useAndroidX=true
                """.trimMargin()
            )

            settingsGradleDcl.writeText(
                //language=declarative
                """
                |pluginManagement {
                |    repositories {
                |        mavenCentral()
                |        google()
                |        gradlePluginPortal()
                |        maven { url = uri("${System.getProperty("maven.repo.url")}") }
                |        maven {
                |            url = uri("https://androidx.dev/studio/builds/${TestVersions.Android.NIGHTLY_BUILD}/artifacts/artifacts/repository")
                |        }
                |    }
                |}
                |
                |plugins {
                |    id("org.jetbrains.ecosystem").version("0.0.1-SNAPSHOT")
                |    id("com.android.ecosystem").version("${TestVersions.Android.ECOSYSTEM_PLUGIN}")
                |}
                |
                |dependencyResolutionManagement {
                |    repositories {
                |        mavenCentral()
                |        google()
                |        maven {
                |            url = uri("https://androidx.dev/studio/builds/${TestVersions.Android.NIGHTLY_BUILD}/artifacts/artifacts/repository")
                |        }
                |    }
                |}
                """.trimMargin()
            )

            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(android)
                |    
                |    androidPlatform {
                |        compileSdk = release(37, 2)
                |        namespace = "base-ecosystem-project"
                |    }
                |}    
                """.trimMargin()
            )

            kotlinSourcesDir("commonMain").source("Platform.kt") {
                //language=kotlin
                """
                |interface Platform {
                |    val name: String
                |}
                |
                |expect fun getPlatform(): Platform
                """.trimMargin()
            }

            kotlinSourcesDir("androidMain").source("Platform.android.kt") {
                //language=kotlin
                """
                |import android.os.Build
                |
                |class AndroidPlatform : Platform {
                |    override val name: String = "Android ${'$'}{Build.VERSION.SDK_INT}"
                |}
                |
                |actual fun getPlatform(): Platform = AndroidPlatform()
                """.trimMargin()
            }

            build("build", fixAndroidEcosystemDeclarativeResolution = true) {
                assertTasksExecuted(":assembleAndroidMain", ":build")
                assertAllToBeExecutedTasksPassed()
            }
        }
    }

    @DisplayName("Android platform: missing `com.android.ecosystem` plugin")
    @GradleTest
    fun testMissingAndroidEcosystemDependency(gradleVersion: GradleVersion) {
        project("base-ecosystem-project", gradleVersion) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf(android)
                |}    
                """.trimMargin()
            )

            kotlinSourcesDir("commonMain").source("Platform.kt") {
                //language=kotlin
                """
                |interface Platform {
                |    val name: String
                |}
                |
                |expect fun getPlatform(): Platform
                """.trimMargin()
            }

            kotlinSourcesDir("androidMain").source("Platform.android.kt") {
                //language=kotlin
                """
                |import android.os.Build
                |
                |class AndroidPlatform : Platform {
                |    override val name: String = "Android ${'$'}{Build.VERSION.SDK_INT}"
                |}
                |
                |actual fun getPlatform(): Platform = AndroidPlatform()
                """.trimMargin()
            }

            buildAndFail("build") {
                assertOutputContains("Android ecosystem plugin was not applied")
            }
        }
    }
}