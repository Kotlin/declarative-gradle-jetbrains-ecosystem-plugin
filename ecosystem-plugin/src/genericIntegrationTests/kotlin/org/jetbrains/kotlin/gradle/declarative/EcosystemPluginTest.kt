package org.jetbrains.kotlin.gradle.declarative

import org.gradle.util.GradleVersion
import org.jetbrains.kotlin.gradle.declarative.testDsl.BaseTest
import org.jetbrains.kotlin.gradle.declarative.testDsl.GradleTest
import org.jetbrains.kotlin.gradle.declarative.testDsl.TestVersions
import org.jetbrains.kotlin.gradle.declarative.testDsl.assertOutputContains
import org.jetbrains.kotlin.gradle.declarative.testDsl.buildAndFail
import org.jetbrains.kotlin.gradle.declarative.testDsl.project
import org.junit.jupiter.api.DisplayName
import java.nio.file.Paths
import kotlin.io.path.writeText

@DisplayName("Ecosystem Plugin Test")
class EcosystemPluginTest : BaseTest() {

    @DisplayName("Gradle version mismatch")
    @GradleTest
    fun testGradleVersionMismatch(gradleVersion: GradleVersion) {
        project("base-ecosystem-project", GradleVersion.version("9.6.0")) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |library {
                |    platforms = listOf("jvm")
                |}
                """.trimMargin()
            )

            buildAndFail("help") {
                assertOutputContains("Plugin org.jetbrains.ecosystem:ecosystem-plugin:.* requires at least Gradle ${gradleVersion.version}.".toRegex())
            }
        }
    }

    @DisplayName("Missing K1 implementation flag for 'kotlin-reflect' when the Android ecosystem plugin is applied")
    @GradleTest
    fun `Missing K1 implementation flag for 'kotlin-reflect' when the Android ecosystem plugin is applied`(gradleVersion: GradleVersion) {
        // Clean the Test Kit caches just in case another test with the flag enabled was executed earlier
        Paths.get(".").resolve("build/testKitCache/").toFile().deleteRecursively()

        project("android-app-project", gradleVersion) {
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
                |androidApp {
                |    namespace = "org.example.app"
                |    compileSdk = 37
                |
                |    compileOptions {
                |        sourceCompatibility = VERSION_21
                |        targetCompatibility = VERSION_21
                |    }
                |
                |    defaultConfig {
                |        minSdk = 30
                |        versionCode = 1
                |        versionName = "0.0.1"
                |        applicationId = "org.example.app"
                |    }
                |}
                """.trimMargin()
            )

            // IMPORTANT: We cannot actually pass the JVM argument with `gradle.properties` to the test kit because the
            // GradleRunner runs in a sandbox so its arguments must be passed through its builder
            buildAndFail("help", fixAndroidEcosystemDeclarativeResolution = false) {
                assertOutputContains("Missing `-Dkotlin.reflect.jvm.useK1Implementation=true` JVM argument in Gradle daemon process when `com.android.ecosystem` plugin is applied!")
            }
        }
    }
}