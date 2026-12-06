package org.jetbrains.kotlin.gradle.declarative

import org.gradle.util.GradleVersion
import org.jetbrains.kotlin.gradle.declarative.testDsl.BaseTest
import org.jetbrains.kotlin.gradle.declarative.testDsl.EnvironmentalVariables
import org.jetbrains.kotlin.gradle.declarative.testDsl.EnvironmentalVariablesOverride
import org.jetbrains.kotlin.gradle.declarative.testDsl.GradleTest
import org.jetbrains.kotlin.gradle.declarative.testDsl.assertTasksExecuted
import org.jetbrains.kotlin.gradle.declarative.testDsl.build
import org.jetbrains.kotlin.gradle.declarative.testDsl.project
import org.jetbrains.kotlin.gradle.declarative.testDsl.source
import org.junit.jupiter.api.DisplayName
import java.nio.file.Paths
import kotlin.io.path.absolutePathString
import kotlin.io.path.exists
import kotlin.io.path.writeText

@DisplayName("iOS application project type")
class IosApplicationProjectTypeTest : BaseTest() {

    @OptIn(EnvironmentalVariablesOverride::class)
    private val env = EnvironmentalVariables(
        "GRADLEW_PATH" to Paths.get("..").resolve("gradlew").absolutePathString()
    )


    @DisplayName("Smoke test")
    @GradleTest
    fun `Smoke test`(gradleVersion: GradleVersion) {
        project(
            projectName = "base-ecosystem-project",
            gradleVersion = gradleVersion,
            environmentVariables = env
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |iosApplication {
                |    subplatforms = listOf(iosArm64, iosX64)
                |    
                |    publishing {
                |        group = "com.example"
                |        version = "1.0.0"
                |        xcodeIntegration {
                |            entryPoint = auto
                |        }
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir("iosMain").source("Main.kt") {
                //language=kotlin
                """
                |package com.example
                |
                |import platform.UIKit.UIViewController
                |import org.jetbrains.kotlin.gradle.declarative.compiler.annotations.IosApplicationEntryPoint
                |
                |@IosApplicationEntryPoint
                |fun viewController(): UIViewController = TODO()
                """.trimMargin()
            }

            build("build") {
                assertTasksExecuted(":findIosApplicationEntryPoint")
                assertTasksExecuted(":generateEmptyXcodeProject")
                assertTasksExecuted(":buildIosApplication")
            }
        }
    }

    @DisplayName("Objective-C interop was applied")
    @GradleTest
    fun `Objective-C interop was applied`(gradleVersion: GradleVersion) {
        project(
            projectName = "base-ecosystem-project",
            gradleVersion = gradleVersion,
            environmentVariables = env
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |iosApplication {
                |    subplatforms = listOf(iosArm64, iosX64)
                |    
                |    publishing {
                |        group = "com.example"
                |        version = "1.0.0"
                |        xcodeIntegration {
                |            entryPoint = auto
                |            withObjectiveCInterop = true
                |        }
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir("iosMain").source("Main.kt") {
                //language=kotlin
                """
                |package com.example
                |
                |import platform.UIKit.UIViewController
                |import org.jetbrains.kotlin.gradle.declarative.compiler.annotations.IosApplicationEntryPoint
                |
                |@IosApplicationEntryPoint
                |fun viewController(): UIViewController = TODO()
                """.trimMargin()
            }

            build("build") {
                val xcodeFrameworks = projectPath.resolve("build/xcode-frameworks")
                assert(xcodeFrameworks.exists())
            }
        }
    }
}