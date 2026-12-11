package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.buildmodels

import org.gradle.api.problems.ProblemGroup
import org.gradle.api.problems.ProblemId
import org.gradle.api.problems.ProblemSpec
import org.gradle.api.problems.Problems
import org.gradle.api.provider.SetProperty
import org.gradle.features.binding.BuildModel
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.DesktopPlatform
import javax.inject.Inject

@Suppress("UnstableApiUsage")
public interface DesktopPackagingBuildModel : BuildModel {

    public val enabledPlatforms: SetProperty<DesktopPlatform>

    public val problems: DesktopPackagingProblems
}

public interface DesktopPackagingProblems {

    public fun reportMissingComposeProjectFeature(): Nothing
}