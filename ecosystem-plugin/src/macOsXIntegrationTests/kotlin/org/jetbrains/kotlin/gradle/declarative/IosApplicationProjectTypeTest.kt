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
import kotlin.io.path.writeText

@DisplayName("iOS application project type")
class IosApplicationProjectTypeTest : BaseTest() {

    private val gradlewPath = Paths.get("..").resolve("gradlew")

    @OptIn(EnvironmentalVariablesOverride::class)
    @DisplayName("smoke test")
    @GradleTest
    fun testSmoke(gradleVersion: GradleVersion) {
        project(
            projectName = "base-ecosystem-project",
            gradleVersion = gradleVersion,
            environmentVariables = EnvironmentalVariables(
                "GRADLEW_PATH" to gradlewPath.absolutePathString()
            )
        ) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |iosApplication {
                |    subplatforms = listOf(iosArm64, iosX64)
                |    
                |    xcodeProject {
                |        entryPoint = auto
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
}