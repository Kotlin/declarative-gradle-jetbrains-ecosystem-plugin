package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.buildmodels

import org.gradle.api.GradleException
import org.gradle.api.model.ObjectFactory
import org.gradle.api.problems.ProblemId
import org.gradle.api.problems.Problems
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.DesktopPackagingBindingBuilder
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.DesktopPlatform
import javax.inject.Inject

@Suppress("UnstableApiUsage")
public fun DesktopPackagingBindingBuilder.withDefaultDesktopPackagingBuildModel(): DesktopPackagingBindingBuilder =
    withBuildModelImplementationType(DefaultDesktopPackagingBuildModel::class.java)

internal abstract class DefaultDesktopPackagingBuildModel
@Inject constructor(objectFactory: ObjectFactory): DesktopPackagingBuildModel {

    override val problems: DesktopPackagingProblems =
        objectFactory.newInstance(DefaultDesktopPackagingProblems::class.java)
}

@Suppress("UnstableApiUsage")
internal abstract class DefaultDesktopPackagingProblems
@Inject constructor(private val problems: Problems): DesktopPackagingProblems {

    private val problemGroup =
        problems.groups.others.group("jvmApplication")
            .group("desktop")

    private val missingComposeProjectFeature: ProblemId =
        problemGroup.problemId("missing-compose-project-feature")

    private val unableToFindMainApplication: ProblemId =
        problemGroup.problemId("unable-to-find-main-application")

    private val multipleDesktopPlatformsSpecified: ProblemId =
        problemGroup.problemId("multiple-desktop-platforms-specified")

    override fun reportMissingComposeProjectFeature(): Nothing =
        throw problems.reporter.throwing(
            GradleException("Missing a `compose { ... }` extension in a `jvmApplication` with a `desktop { ... }` packaging extension!"),
            missingComposeProjectFeature
        ) {
            it.details("""
                Desktop packaging (with `desktop { ... }`) relies on the enabled Compose Multiplatform support provided by the top-level `compose { ... }` extension.
            """.trimIndent())
            it.solution("""
                Declare the `compose { ... }` extension directly inside the body of `jvmApplication { ... }` to enable Compose Multiplatform support for the project.
            """.trimIndent())
        }

    override fun reportUnableToFindMainApplication(): Nothing =
        throw problems.reporter.throwing(
            GradleException("Unable to find the application corresponding to the `main` compilation!"),
            unableToFindMainApplication
        ) {
            it.details("""
                Internal error: Unable to find the JVM application belonging to the `main` compilation unit.
            """.trimIndent())
            // TODO: add solution description
        }

    override fun reportMultipleDesktopPlatformsSpecified(platforms: Set<DesktopPlatform>) =
        problems.reporter.report(multipleDesktopPlatformsSpecified) {
            it.details("""
                Multiple desktop platforms for packaging specified: ${platforms.joinToString(", ")}
            """.trimIndent())
            it.solution("""
                To package the application for different platforms than the current one (${DesktopPlatform.currentPlatform}), you must build the application on each specific platform individually!
            """.trimIndent())
        }
}
