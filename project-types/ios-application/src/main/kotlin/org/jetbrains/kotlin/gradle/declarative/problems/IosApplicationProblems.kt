package org.jetbrains.kotlin.gradle.declarative.problems

import org.gradle.api.problems.ProblemGroup
import org.gradle.api.problems.ProblemId

@Suppress("UnstableApiUsage")
internal object IosApplicationProblems {

    private val GROUP: ProblemGroup = ProblemGroup.create("org.jetbrains.kotlin.gradle.declarative.iosapplication", "JetBrains iOS Application Project Problems")

    val NO_ENTRY_POINT_FOUND = ProblemId.create("no-entry-point-found", "No @IosApplicationEntryPoint function found in the project sources nor dependencies.", GROUP)
}