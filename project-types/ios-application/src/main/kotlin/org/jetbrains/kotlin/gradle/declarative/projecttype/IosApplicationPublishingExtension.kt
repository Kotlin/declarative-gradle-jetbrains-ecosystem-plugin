package org.jetbrains.kotlin.gradle.declarative.projecttype

import org.gradle.api.provider.Property
import org.gradle.api.tasks.Nested
import org.gradle.features.binding.BuildModel
import org.gradle.features.binding.Definition

@Suppress("UnstableApiUsage")
public interface IosApplicationPublishingExtension : Definition<BuildModel.None> {

    public val group: Property<String>

    public val version: Property<String>

    @get:Nested
    public val xcodeIntegration: XcodeProjectIntegrationExtension
}