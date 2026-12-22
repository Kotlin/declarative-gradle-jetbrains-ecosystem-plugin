package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.features.annotations.BindsProjectFeature
import org.gradle.features.binding.ProjectFeatureBinding
import org.gradle.features.binding.ProjectFeatureBindingBuilder
import org.gradle.features.dsl.bindProjectFeature
import org.jetbrains.kotlin.gradle.declarative.projecttype.LibraryProjectType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

@Suppress("UnstableApiUsage")
@BindsProjectFeature(ComposeLibraryProjectFeaturePlugin::class)
public class ComposeLibraryProjectFeaturePlugin : Plugin<Project>, ProjectFeatureBinding {
    override fun apply(target: Project): Unit = Unit

    override fun bind(builder: ProjectFeatureBindingBuilder) {
        builder.bindProjectFeature("compose", ComposeLibraryApplyAction::class)
            .withUnsafeApplyAction()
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
}