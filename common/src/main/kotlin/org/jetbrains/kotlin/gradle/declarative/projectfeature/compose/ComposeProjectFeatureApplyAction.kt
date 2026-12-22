package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose

import org.gradle.api.Project
import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging
import org.gradle.api.plugins.PluginManager
import org.gradle.features.binding.BuildModel
import org.gradle.features.binding.Definition
import org.gradle.features.binding.ProjectFeatureApplicationContext
import org.gradle.features.binding.ProjectFeatureApplyAction
import org.jetbrains.compose.ComposeExtension
import javax.inject.Inject

@Suppress("UnstableApiUsage")
public abstract class ComposeProjectFeatureApplyAction<D : ComposeDefinition, P : Definition<*>> : ProjectFeatureApplyAction<D, BuildModel.None, P> {

    @get:Inject
    protected abstract val pluginManager: PluginManager

    @get:Inject
    protected abstract val project: Project

    protected val logger: Logger = Logging.getLogger(this::class.simpleName)

    override fun apply(
        context: ProjectFeatureApplicationContext,
        definition: D,
        buildModel: BuildModel.None,
        parentDefinition: P
    ) {
        logger.info("Applying Compose Multiplatform project feature to the project.")

        pluginManager.apply("org.jetbrains.compose")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        wireComposeMultiplatform(definition, parentDefinition)
    }

    protected open fun wireComposeMultiplatform(definition: D, parentDefinition: P): Unit = Unit

    @Suppress("unused")
    protected inline fun withComposeMultiplatform(crossinline action: ComposeExtension.() -> Unit) {
        pluginManager.withPlugin("org.jetbrains.compose") {
            project.extensions.getByType(ComposeExtension::class.java).action()
        }
    }
}