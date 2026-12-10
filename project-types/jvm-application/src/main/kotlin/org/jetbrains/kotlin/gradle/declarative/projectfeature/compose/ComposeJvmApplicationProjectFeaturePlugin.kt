package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.features.annotations.BindsProjectFeature
import org.gradle.features.binding.ProjectFeatureBinding
import org.gradle.features.binding.ProjectFeatureBindingBuilder
import org.jetbrains.kotlin.gradle.declarative.projecttype.JvmApplicationProjectType

@Suppress("UnstableApiUsage")
@BindsProjectFeature(ComposeJvmApplicationProjectFeaturePlugin::class)
public class ComposeJvmApplicationProjectFeaturePlugin : Plugin<Project>, ProjectFeatureBinding {
    override fun apply(target: Project): Unit = Unit

    override fun bind(builder: ProjectFeatureBindingBuilder) {
        builder.bindComposeProjectFeature<JvmApplicationProjectType, ComposeJvmApplicationApplyAction>()
    }

    internal abstract class ComposeJvmApplicationApplyAction : ComposeProjectFeatureApplyAction<ComposeDefinition, JvmApplicationProjectType>() {

        override fun wireComposeMultiplatform(definition: ComposeDefinition, parentDefinition: JvmApplicationProjectType) {
            // Compose compiler plugin requires at least Compose runtime dependency present on the classpath
            project.dependencies.add("implementation", "org.jetbrains.compose.runtime:runtime:+")
        }
    }
}