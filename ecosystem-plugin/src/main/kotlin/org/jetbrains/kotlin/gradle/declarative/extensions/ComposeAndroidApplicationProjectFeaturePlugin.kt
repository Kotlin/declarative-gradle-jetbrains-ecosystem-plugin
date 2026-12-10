package org.jetbrains.kotlin.gradle.declarative.extensions

import com.android.build.api.dsl.ApplicationDeclarativeDefinition
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.features.annotations.BindsProjectFeature
import org.gradle.features.binding.ProjectFeatureBinding
import org.gradle.features.binding.ProjectFeatureBindingBuilder
import org.jetbrains.kotlin.gradle.declarative.common.definitions.ecosystem.android.whenAGPAvailable
import org.jetbrains.kotlin.gradle.declarative.projectfeature.compose.ComposeDefinition
import org.jetbrains.kotlin.gradle.declarative.projectfeature.compose.ComposeProjectFeatureApplyAction
import org.jetbrains.kotlin.gradle.declarative.projectfeature.compose.bindComposeProjectFeature

@Suppress("UnstableApiUsage")
@BindsProjectFeature(ComposeAndroidApplicationProjectFeaturePlugin::class)
public class ComposeAndroidApplicationProjectFeaturePlugin : Plugin<Project>, ProjectFeatureBinding {
    override fun apply(target: Project): Unit = Unit

    override fun bind(builder: ProjectFeatureBindingBuilder): Unit = whenAGPAvailable {
        builder.bindComposeProjectFeature<ApplicationDeclarativeDefinition, ComposeAndroidApplicationApplyAction>()
    }

    internal abstract class ComposeAndroidApplicationApplyAction : ComposeProjectFeatureApplyAction<ComposeDefinition, ApplicationDeclarativeDefinition>() {

        override fun wireComposeMultiplatform(definition: ComposeDefinition, parentDefinition: ApplicationDeclarativeDefinition) {
            parentDefinition.buildFeatures.compose = true
            // By default, Compose runtime is not present for Android-only projects, so we add it manually
            project.dependencies.add("implementation", "androidx.compose.runtime:runtime:+")
        }
    }
}