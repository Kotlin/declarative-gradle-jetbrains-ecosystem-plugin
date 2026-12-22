package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

import org.gradle.api.provider.Property
import org.gradle.features.binding.BuildModel
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

@Suppress("UnstableApiUsage")
public interface LinuxPackagingExtension : PlatformPackagingExtension<LinuxPlatformDistribution, BuildModel.None> {

    public val createShortcut: Property<Boolean>

    public val category: Property<String>

    public val menuGroup: Property<String>
}

public enum class LinuxPlatformDistribution(override val format: TargetFormat) : DesktopPlatformDistribution {
    deb(TargetFormat.Deb), rpm(TargetFormat.Rpm)
}