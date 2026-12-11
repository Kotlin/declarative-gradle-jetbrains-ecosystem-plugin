package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

import org.gradle.api.provider.Property
import org.gradle.features.binding.BuildModel
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

@Suppress("UnstableApiUsage")
public interface WindowsPackagingExtension : PlatformPackagingExtension<WindowsPlatformDistribution, BuildModel.None> {

    public val createShortcut: Property<Boolean>

    public val runWithConsole: Property<Boolean>

    public val chooseInstallDirectory: Property<Boolean>

    public val localUserInstallation: Property<Boolean>

    public val menuGroup: Property<String>
}

public enum class WindowsPlatformDistribution(override val format: TargetFormat) : DesktopPlatformDistribution {
    exe(TargetFormat.Exe), msi(TargetFormat.Msi)
}