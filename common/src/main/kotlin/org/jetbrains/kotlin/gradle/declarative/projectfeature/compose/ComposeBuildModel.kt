package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose

import org.gradle.api.file.Directory
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.SetProperty
import org.gradle.features.binding.BuildModel
import org.jetbrains.compose.resources.ResourcesExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet

@Suppress("UnstableApiUsage")
public interface ComposeBuildModel : BuildModel {

    public val resourcesConfiguration: ComposeResourcesConfiguration

    public val compilerPluginConfiguration: ComposeCompilerPluginConfiguration
}

public interface ComposeResourcesConfiguration {

    public val isResourceClassPublic: Property<Boolean>

    public val resourceClassPackage: Property<String>

    public val resourceClassName: Property<String>

    public val resourceClassGeneration: Property<ResourcesExtension.ResourceClassGeneration>

    public fun additionalResourceDirectoryFor(sourceSet: KotlinSourceSet, directory: Provider<Directory>)
}

public interface ComposeCompilerPluginConfiguration {

    public val includeSourceInformation: Property<Boolean>

    public val metricsDestination: DirectoryProperty

    public val reportsDestination: DirectoryProperty

    public val stabilityConfigurationFiles: ListProperty<RegularFile>

    public val includeTraceMarkers: Property<Boolean>

    public val targetKotlinPlatforms: SetProperty<KotlinPlatformType>

    public val includeComposeMappingFile: Property<Boolean>
}