package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

import org.gradle.api.file.RegularFile
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Nested
import org.gradle.features.binding.Definition
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.buildmodels.DesktopPackagingBuildModel
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.version.DesktopVersion
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.version.DesktopVersionModifiers

@Suppress("UnstableApiUsage")
public interface DesktopPackaging : Definition<DesktopPackagingBuildModel>, DesktopVersionModifiers {

    public val platforms: ListProperty<DesktopPlatform>

    public val version: Property<DesktopVersion>

    public val copyright: Property<String>

    public val description: Property<String>

    public val vendor: Property<String>

    public val licence: Property<RegularFile>

    public val additionalRuntimeModules: ListProperty<String>

    @get:Nested
    public val linuxPlatform: LinuxPackagingExtension

    @get:Nested
    public val macosPlatform: MacosPackagingExtension

    @get:Nested
    public val windowsPlatform: WindowsPackagingExtension
}

public enum class DesktopPlatform {
    linux, macos, windows
}