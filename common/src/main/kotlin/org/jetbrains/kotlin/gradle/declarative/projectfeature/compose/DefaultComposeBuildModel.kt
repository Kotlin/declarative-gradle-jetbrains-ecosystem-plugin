package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose

import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFile
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.SetProperty
import org.gradle.features.binding.DeclaredProjectFeatureBindingBuilder
import org.jetbrains.compose.resources.ResourcesExtension
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension
import org.jetbrains.kotlin.gradle.declarative.projectfeature.compose.utils.propertyFromVar
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet
import javax.inject.Inject

@Suppress("UnstableApiUsage")
public fun <D : ComposeDefinition> DeclaredProjectFeatureBindingBuilder<D, ComposeBuildModel>.withDefaultComposeBuildModel(): DeclaredProjectFeatureBindingBuilder<D, ComposeBuildModel> =
    withBuildModelImplementationType(DefaultComposeBuildModel::class.java)

internal abstract class DefaultComposeBuildModel @Inject constructor(project: Project) : ComposeBuildModel {

    override val resourcesConfiguration: ComposeResourcesConfiguration =
        project.objects.newInstance(DefaultComposeResourceConfiguration::class.java)

    override val compilerPluginConfiguration: ComposeCompilerPluginConfiguration =
        project.objects.newInstance(DefaultComposeCompilerPluginConfiguration::class.java)
}

internal abstract class DefaultComposeResourceConfiguration
@Inject constructor(private val project: Project) : ComposeResourcesConfiguration {

    private val resourcesExtension: ResourcesExtension by lazy {
        project.extensions.getByType(ResourcesExtension::class.java)
    }

    override val isResourceClassPublic: Property<Boolean> = project.propertyFromVar(
        displayName = "isResourceClassPublic",
        getter =  { resourcesExtension.publicResClass },
        setter = { resourcesExtension.publicResClass = it }
    )

    override val resourceClassPackage: Property<String> = project.propertyFromVar(
        displayName = "resourceClassPackage",
        getter = { resourcesExtension.packageOfResClass },
        setter = { resourcesExtension.packageOfResClass = it }
    )

    override val resourceClassName: Property<String> = project.propertyFromVar(
        displayName = "resourceClassClassName",
        getter = {
            fun String.asUnderscoredIdentifier(): String = replace('-', '_')
                .let { if (it.isNotEmpty() && it.first().isDigit()) "_$it" else it }

            resourcesExtension.nameOfResClass.takeIf(String::isNotEmpty) ?: run {
                val groupName = project.group.toString().lowercase().asUnderscoredIdentifier()
                val moduleName = project.name.lowercase().asUnderscoredIdentifier()
                val id = if (groupName.isNotEmpty()) "$groupName.$moduleName" else moduleName
                "$id.generated.resources"
            }
        },
        setter = { resourcesExtension.nameOfResClass = it }
    )

    override val resourceClassGeneration: Property<ResourcesExtension.ResourceClassGeneration> = project.propertyFromVar(
        displayName = "resourceClassGeneration",
        getter =  { resourcesExtension.generateResClass },
        setter = { resourcesExtension.generateResClass = it }
    )

    override fun additionalResourceDirectoryFor(sourceSet: KotlinSourceSet, directory: Provider<Directory>) {
        require(sourceSet.project == project) {
            "The $sourceSet must belong to the current project (${project.name}), got ${sourceSet.project.name} project instead!"
        }
        resourcesExtension.customDirectory(sourceSet.name, directory)
    }
}

internal abstract class DefaultComposeCompilerPluginConfiguration
@Inject constructor(project: Project) : ComposeCompilerPluginConfiguration {

    private val compilerPluginExtension: ComposeCompilerGradlePluginExtension by lazy {
        project.extensions.getByType(ComposeCompilerGradlePluginExtension::class.java)
    }

    override val includeSourceInformation: Property<Boolean>
        get() = compilerPluginExtension.includeSourceInformation

    override val metricsDestination: DirectoryProperty
        get() = compilerPluginExtension.metricsDestination

    override val reportsDestination: DirectoryProperty
        get() = compilerPluginExtension.reportsDestination

    override val stabilityConfigurationFiles: ListProperty<RegularFile>
        get() = compilerPluginExtension.stabilityConfigurationFiles

    override val includeTraceMarkers: Property<Boolean>
        get() = compilerPluginExtension.includeTraceMarkers

    override val targetKotlinPlatforms: SetProperty<KotlinPlatformType>
        get() = compilerPluginExtension.targetKotlinPlatforms

    override val includeComposeMappingFile: Property<Boolean>
        get() = compilerPluginExtension.includeComposeMappingFile
}