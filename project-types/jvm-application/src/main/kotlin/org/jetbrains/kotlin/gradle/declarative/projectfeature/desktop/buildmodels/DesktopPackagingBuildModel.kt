package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.buildmodels

import org.gradle.api.provider.SetProperty
import org.gradle.features.binding.BuildModel
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.DesktopPlatform

@Suppress("UnstableApiUsage")
public interface DesktopPackagingBuildModel : BuildModel {

    public val enabledPlatforms: SetProperty<DesktopPlatform>

    public val problems: DesktopPackagingProblems
}

public interface DesktopPackagingProblems {

    public fun reportMissingComposeProjectFeature(): Nothing

    public fun reportUnableToFindMainApplication(): Nothing

    public fun reportMultipleDesktopPlatformsSpecified(platforms: Set<DesktopPlatform>)
}