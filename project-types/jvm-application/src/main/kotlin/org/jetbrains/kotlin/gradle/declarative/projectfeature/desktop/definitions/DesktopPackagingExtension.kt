package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Nested
import org.gradle.features.binding.DeclaredProjectFeatureBindingBuilder
import org.gradle.features.binding.Definition
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.buildmodels.DesktopPackagingBuildModel

@Suppress("UnstableApiUsage")
public interface DesktopPackagingExtension : Definition<DesktopPackagingBuildModel>, DesktopVersionModifiers {

    public val platforms: ListProperty<DesktopPlatform>

    public val version: Property<DesktopVersion>

    public val copyright: Property<String>

    public val description: Property<String>

    public val vendor: Property<String>

    public val licence: RegularFileProperty

    public val additionalRuntimeModules: ListProperty<String>

    @get:Nested
    public val linuxPlatform: LinuxPackagingExtension

    @get:Nested
    public val macosPlatform: MacosPackagingExtension

    @get:Nested
    public val windowsPlatform: WindowsPackagingExtension
}

public enum class DesktopPlatform {
    linux, macos, windows;

    internal companion object {

        val currentPlatform: DesktopPlatform by lazy {
            val platform = System.getProperty("os.name")
            when {
                platform.equals("Mac OS X", ignoreCase = true) -> macos
                platform.startsWith("Win", ignoreCase = true) -> windows
                platform.startsWith("Linux", ignoreCase = true) -> linux
                else -> error("Unknown platform name: $platform")
            }
        }
    }
}

@Suppress("UnstableApiUsage")
public typealias DesktopPackagingBindingBuilder = DeclaredProjectFeatureBindingBuilder<DesktopPackagingExtension, DesktopPackagingBuildModel>