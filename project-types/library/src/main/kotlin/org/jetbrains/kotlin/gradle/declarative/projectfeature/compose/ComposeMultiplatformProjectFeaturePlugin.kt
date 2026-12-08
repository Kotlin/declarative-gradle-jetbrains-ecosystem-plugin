package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose

import com.android.build.api.dsl.ApplicationDeclarativeDefinition
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging
import org.gradle.api.plugins.PluginManager
import org.gradle.features.annotations.BindsProjectFeature
import org.gradle.features.binding.BuildModel
import org.gradle.features.binding.Definition
import org.gradle.features.binding.ProjectFeatureApplicationContext
import org.gradle.features.binding.ProjectFeatureApplyAction
import org.gradle.features.binding.ProjectFeatureBinding
import org.gradle.features.binding.ProjectFeatureBindingBuilder
import org.gradle.features.dsl.bindProjectFeature
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.kotlin.gradle.declarative.common.definitions.ecosystem.android.whenAGPAvailable
import org.jetbrains.kotlin.gradle.declarative.projecttype.LibraryProjectType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import javax.inject.Inject

@Suppress("UnstableApiUsage")
@BindsProjectFeature(ComposeMultiplatformProjectFeaturePlugin::class)
public class ComposeMultiplatformProjectFeaturePlugin : Plugin<Project>, ProjectFeatureBinding {
    override fun apply(target: Project): Unit = Unit

    override fun bind(builder: ProjectFeatureBindingBuilder) {
        builder.bindProjectFeature("compose", ComposeLibraryApplyAction::class)
            .withUnsafeApplyAction()
        whenAGPAvailable {
            builder.bindProjectFeature("compose", ComposeAndroidApplicationApplyAction::class)
                .withUnsafeApplyAction()
        }
    }

    internal abstract class ComposeProjectFeatureApplyAction<D : ComposeDefinition, P : Definition<*>> : ProjectFeatureApplyAction<D, BuildModel.None, P> {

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

        open fun wireComposeMultiplatform(definition: D, parentDefinition: P) = Unit

        @Suppress("unused")
        protected inline fun withComposeMultiplatform(crossinline action: ComposeExtension.() -> Unit) {
            pluginManager.withPlugin("org.jetbrains.compose") {
                project.extensions.getByType(ComposeExtension::class.java).action()
            }
        }
    }

    internal abstract class ComposeLibraryApplyAction : ComposeProjectFeatureApplyAction<ComposeDefinition, LibraryProjectType>() {
        override fun wireComposeMultiplatform(definition: ComposeDefinition, parentDefinition: LibraryProjectType) =
            // IMPORTANT: The processing of Android resources must be enabled when Compose resources are present!
            //
            // This is an Android limitation; the only way Android applications can consume Compose resources, contained
            // in `composeResources` folder in either `commonMain` or `androidMain` source set, is if they are packaged
            // together with Android assets in `androidMain`. `androidMain` does not need to have any Android assets
            // in its `res` folder (nor the folder itself), but the resource processing must be enabled.
            //
            // For applications on other platforms, the resource packaging is done by Compose directly.
            withKmpPlugin {
                android {
                    androidResources.enable = true
                }
            }

        private fun withKmpPlugin(action: KotlinMultiplatformExtension.() -> Unit) {
            pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
                val kmpExtension = project.extensions.getByType(KotlinMultiplatformExtension::class.java)
                action(kmpExtension)
            }
        }

        private inline fun KotlinMultiplatformExtension.android(crossinline action: KotlinMultiplatformAndroidLibraryTarget.() -> Unit = {}) {
            pluginManager.withPlugin("com.android.kotlin.multiplatform.library") {
                extensions.getByType(KotlinMultiplatformAndroidLibraryTarget::class.java).action()
            }
        }
    }

    internal abstract class ComposeAndroidApplicationApplyAction : ComposeProjectFeatureApplyAction<ComposeDefinition, ApplicationDeclarativeDefinition>() {

        override fun wireComposeMultiplatform(definition: ComposeDefinition, parentDefinition: ApplicationDeclarativeDefinition) {
            parentDefinition.buildFeatures.compose = true
            // By default, Compose runtime is not present for Android-only projects, so we add it manually
            project.dependencies.add("implementation", "androidx.compose.runtime:runtime:+")
        }
    }
}