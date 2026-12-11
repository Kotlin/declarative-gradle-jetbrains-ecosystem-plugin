package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

import org.gradle.api.file.RegularFile
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.features.binding.BuildModel
import org.gradle.features.binding.Definition
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

public interface DesktopPlatformDistribution {

    public val format: TargetFormat
}

@Suppress("UnstableApiUsage")
public interface PlatformPackagingExtension<P : DesktopPlatformDistribution, B : BuildModel> : Definition<B> {

    public val distributions: ListProperty<P>

    public val icon: Property<RegularFile>
}