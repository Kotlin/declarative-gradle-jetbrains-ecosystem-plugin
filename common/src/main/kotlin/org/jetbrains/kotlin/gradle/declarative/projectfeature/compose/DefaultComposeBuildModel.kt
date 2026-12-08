package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose

import org.gradle.api.Project
import org.gradle.api.file.Directory
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.features.binding.DeclaredProjectFeatureBindingBuilder
import org.jetbrains.compose.resources.ResourcesExtension
import org.jetbrains.kotlin.gradle.declarative.projectfeature.compose.utils.propertyFromVar
import javax.inject.Inject

@Suppress("UnstableApiUsage")
public fun <D : ComposeDefinition> DeclaredProjectFeatureBindingBuilder<D, ComposeBuildModel>.withDefaultComposeBuildModel(): DeclaredProjectFeatureBindingBuilder<D, ComposeBuildModel> =
    withBuildModelImplementationType(DefaultComposeBuildModel::class.java)

internal abstract class DefaultComposeBuildModel @Inject constructor(project: Project) : ComposeBuildModel {

    override val resourcesConfiguration: ComposeResourcesConfiguration =
        project.objects.newInstance(DefaultComposeResourceConfiguration::class.java)
}

internal abstract class DefaultComposeResourceConfiguration
@Inject constructor(project: Project) : ComposeResourcesConfiguration {

    private val resourcesExtension: ResourcesExtension by lazy {
        project.extensions.getByType(ResourcesExtension::class.java)
    }

    override val isResourceClassPublic: Property<Boolean> = project.propertyFromVar(
        displayName = "isResourceClassPublic",
        getter = resourcesExtension::publicResClass,
        setter = { resourcesExtension.publicResClass = it }
    )

    override val resourceClassPackage: Property<String> = project.propertyFromVar(
        displayName = "resourceClassPackage",
        getter = resourcesExtension::packageOfResClass,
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
        getter = resourcesExtension::generateResClass,
        setter = { resourcesExtension.generateResClass = it }
    )

    override fun additionalResourceDirectoryFor(sourceSetName: String, directory: Provider<Directory>) =
        resourcesExtension.customDirectory(sourceSetName, directory)
}