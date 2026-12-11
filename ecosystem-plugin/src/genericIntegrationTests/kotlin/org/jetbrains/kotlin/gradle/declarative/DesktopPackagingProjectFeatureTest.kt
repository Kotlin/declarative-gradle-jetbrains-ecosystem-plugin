package org.jetbrains.kotlin.gradle.declarative

import org.gradle.util.GradleVersion
import org.jetbrains.kotlin.gradle.declarative.testDsl.BaseTest
import org.jetbrains.kotlin.gradle.declarative.testDsl.GradleTest
import org.jetbrains.kotlin.gradle.declarative.testDsl.TestVersions
import org.jetbrains.kotlin.gradle.declarative.testDsl.assertOutputContains
import org.jetbrains.kotlin.gradle.declarative.testDsl.assertTasksExecuted
import org.jetbrains.kotlin.gradle.declarative.testDsl.build
import org.jetbrains.kotlin.gradle.declarative.testDsl.project
import org.junit.jupiter.api.DisplayName
import kotlin.io.path.writeText

@DisplayName("`desktop {}` Project Feature")
class DesktopPackagingProjectFeatureTest : BaseTest() {

    @GradleTest
    fun `Compose desktop application was built`(gradleVersion: GradleVersion) {
        project("base-ecosystem-project", gradleVersion) {
            buildGradleDcl.writeText(
                //language=declarative
                """
                |jvmApplication {
                |    mainClass = "org.example.MainDesktopKt"
                |    
                |    compose { }
                |    
                |    dependencies {
                |        implementation("org.jetbrains.compose.foundation:foundation:${TestVersions.Compose.CURRENT}")
                |        implementation("org.jetbrains.compose.ui:ui:${TestVersions.Compose.CURRENT}")
                |        implementation("org.jetbrains.compose.material3:material3:${TestVersions.Compose.MATERIAL_3}")
                |        implementation("org.jetbrains.compose.components:components-resources:${TestVersions.Compose.CURRENT}")
                |        implementation("org.jetbrains.compose.ui:ui-tooling-preview:${TestVersions.Compose.CURRENT}")
                |    }
                |    
                |    packaging {
                |        desktop {
                |            platforms = listOf(linux, macos, windows)
                |            version = version(1, 0, 0)
                |            
                |            linuxPlatform {
                |                distributions = listOf(deb)
                |            }
                |            
                |            macosPlatform {
                |                distributions = listOf(dmg)
                |            }
                |            
                |            windowsPlatform {
                |                distributions = listOf(exe)
                |            }
                |        }
                |    }
                |}
                """.trimMargin()
            )

            kotlinSourcesDir("main").resolve("mainDesktop.kt").writeText(
                //language=kotlin
                """
                |package org.example
                |
                |import androidx.compose.animation.AnimatedVisibility
                |import androidx.compose.foundation.Image
                |import androidx.compose.foundation.background
                |import androidx.compose.foundation.interaction.MutableInteractionSource
                |import androidx.compose.foundation.interaction.PressInteraction
                |import androidx.compose.foundation.layout.Column
                |import androidx.compose.foundation.layout.fillMaxSize
                |import androidx.compose.foundation.layout.fillMaxWidth
                |import androidx.compose.foundation.layout.safeContentPadding
                |import androidx.compose.material3.Button
                |import androidx.compose.material3.MaterialTheme
                |import androidx.compose.material3.Text
                |import androidx.compose.runtime.*
                |import androidx.compose.ui.Alignment
                |import androidx.compose.ui.geometry.Offset
                |import androidx.compose.ui.Modifier
                |import androidx.compose.ui.tooling.preview.Preview
                |import androidx.compose.ui.window.Window
                |import androidx.compose.ui.window.application
                |import androidx.compose.ui.window.rememberWindowState
                |import kotlinx.coroutines.delay
                |import kotlin.time.Duration.Companion.milliseconds
                |import org.jetbrains.compose.resources.painterResource
                |
                |import base_ecosystem_project.generated.resources.Res
                |import base_ecosystem_project.generated.resources.compose_multiplatform
                |
                |@Composable
                |fun App() {
                |    MaterialTheme {
                |        var showContent by remember { mutableStateOf(true) }
                |        Column(
                |            modifier = Modifier
                |                .background(MaterialTheme.colorScheme.primaryContainer)
                |                .safeContentPadding()
                |                .fillMaxSize(),
                |            horizontalAlignment = Alignment.CenterHorizontally,
                |        ) {
                |            Button(onClick = { showContent = !showContent }) {
                |                Text("Click me!")
                |            }
                |            AnimatedVisibility(showContent) {
                |                Column(
                |                    modifier = Modifier.fillMaxWidth(),
                |                    horizontalAlignment = Alignment.CenterHorizontally,
                |                ) {
                |                    Image(painterResource(Res.drawable.compose_multiplatform), null)
                |                    Text("Compose: Hello, DCL!")
                |                    println("Test successful!")
                |                }
                |            }
                |        }
                |    }
                |}
                |
                |fun main() = application {
                |    Window(
                |        onCloseRequest = ::exitApplication,
                |        visible = false,
                |    ) {
                |        App()
                |        exitApplication()
                |    }
                |}
                """.trimMargin()
            )

            build("runDistributable") {
                assertTasksExecuted(":jar", ":runDistributable")
                assertOutputContains("Test successful!")
            }
        }
    }
}