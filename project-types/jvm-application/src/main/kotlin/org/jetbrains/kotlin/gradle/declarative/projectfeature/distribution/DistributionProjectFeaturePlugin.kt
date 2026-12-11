package org.jetbrains.kotlin.gradle.declarative.projectfeature.distribution

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.distribution.DistributionContainer
import org.gradle.api.distribution.plugins.DistributionPlugin
import org.gradle.api.logging.Logging
import org.gradle.api.plugins.PluginManager
import org.gradle.features.annotations.BindsProjectFeature
import org.gradle.features.binding.ProjectFeatureApplicationContext
import org.gradle.features.binding.ProjectFeatureApplyAction
import org.gradle.features.binding.ProjectFeatureBinding
import org.gradle.features.binding.ProjectFeatureBindingBuilder
import org.gradle.features.dsl.bindProjectFeature
import org.jetbrains.kotlin.gradle.declarative.common.definitions.CommonPackagingExtension
import org.jetbrains.kotlin.gradle.declarative.common.definitions.PackagingExtension
import javax.inject.Inject

@Suppress("UnstableApiUsage")
@BindsProjectFeature(DistributionProjectFeaturePlugin.Binding::class)
public class DistributionProjectFeaturePlugin : Plugin<Project> {
    override fun apply(target: Project) {}

    public class Binding : ProjectFeatureBinding {


        override fun bind(builder: ProjectFeatureBindingBuilder) {
            builder
                .bindProjectFeature(
                    "distribution",
                    DistributionProjectFeatureApplyAction::class,
                )
                .withUnsafeApplyAction()
                .withBuildModelImplementationType(DefaultDistributionBuildModel::class.java)
        }
    }

    internal abstract class DistributionProjectFeatureApplyAction : ProjectFeatureApplyAction<DistributionDefinition, DistributionBuildModel, CommonPackagingExtension> {

        @get:Inject
        abstract val pluginManager: PluginManager

        @get:Inject
        abstract val project: Project

        private val logger = Logging.getLogger(this::class.simpleName)

        override fun apply(
            context: ProjectFeatureApplicationContext,
            definition: DistributionDefinition,
            buildModel: DistributionBuildModel,
            parentDefinition: CommonPackagingExtension
        ) {
            logger.info("Applying distribution project feature")

            pluginManager.apply("distribution-base")
            val distributionContainer = project.extensions.getByType(DistributionContainer::class.java)
            (buildModel as DefaultDistributionBuildModel)._distributions = distributionContainer

            buildModel.distributions.register(DistributionPlugin.MAIN_DISTRIBUTION_NAME) { distribution ->
                distribution.distributionBaseName.value(definition.name.orElse("main"))
                distribution.distributionClassifier.value(definition.classifier)
            }
        }
    }
}