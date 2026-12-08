package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose

import org.gradle.api.file.Directory
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.features.binding.BuildModel
import org.jetbrains.compose.resources.ResourcesExtension

@Suppress("UnstableApiUsage")
public interface ComposeBuildModel : BuildModel {

    public val resourcesConfiguration: ComposeResourcesConfiguration
}

public interface ComposeResourcesConfiguration {

    public val isResourceClassPublic: Property<Boolean>

    public val resourceClassPackage: Property<String>

    public val resourceClassName: Property<String>

    public val resourceClassGeneration: Property<ResourcesExtension.ResourceClassGeneration>

    public fun additionalResourceDirectoryFor(sourceSetName: String, directory: Provider<Directory>)
}