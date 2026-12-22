package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging
import org.gradle.api.plugins.PluginManager
import org.gradle.api.problems.Problems
import org.gradle.features.annotations.BindsProjectFeature
import org.gradle.features.binding.ProjectFeatureApplicationContext
import org.gradle.features.binding.ProjectFeatureApplyAction
import org.gradle.features.binding.ProjectFeatureBinding
import org.gradle.features.binding.ProjectFeatureBindingBuilder
import org.gradle.features.dsl.bindProjectFeature
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.desktop.DesktopExtension
import org.jetbrains.compose.desktop.application.dsl.JvmApplicationDistributions
import org.jetbrains.compose.desktop.application.tasks.AbstractNotarizationTask
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.buildmodels.DesktopPackagingBuildModel
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.buildmodels.withDefaultDesktopPackagingBuildModel
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.DesktopPackagingExtension
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.DesktopPlatform
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.DesktopPlatformDistribution
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.LinuxPackagingExtension
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.MacosPackagingExtension
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.PlatformPackagingExtension
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.WindowsPackagingExtension
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions.withDefaultDesktopPackagingExtensionImplementationType
import org.jetbrains.kotlin.gradle.declarative.projecttype.JvmApplicationPackagingExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmExtension
import org.jetbrains.kotlin.gradle.utils.named
import org.jetbrains.kotlin.konan.target.HostManager
import javax.inject.Inject
import kotlin.enums.enumEntries

@Suppress("UnstableApiUsage")
@BindsProjectFeature(DesktopPackagingProjectFeaturePlugin::class)
public class DesktopPackagingProjectFeaturePlugin : Plugin<Project>, ProjectFeatureBinding {
    override fun apply(target: Project): Unit = Unit

    override fun bind(builder: ProjectFeatureBindingBuilder) {
        builder.bindProjectFeature("desktop", DesktopPackagingApplyAction::class)
            .withDefaultDesktopPackagingExtensionImplementationType()
            .withDefaultDesktopPackagingBuildModel()
            .withUnsafeApplyAction()
    }

    internal abstract class DesktopPackagingApplyAction : ProjectFeatureApplyAction<DesktopPackagingExtension, DesktopPackagingBuildModel, JvmApplicationPackagingExtension> {

        @get:Inject
        abstract val project: Project

        @get:Inject
        abstract val pluginManager: PluginManager

        @get:Inject
        abstract val problems: Problems

        private val logger: Logger = Logging.getLogger(DesktopPackagingProjectFeaturePlugin::class.java)

        override fun apply(
            context: ProjectFeatureApplicationContext,
            definition: DesktopPackagingExtension,
            buildModel: DesktopPackagingBuildModel,
            parentDefinition: JvmApplicationPackagingExtension
        ) = withJvm {
            logger.info("Applying Compose desktop distribution project feature to the project.")

            if (!pluginManager.hasPlugin("org.jetbrains.compose") || !pluginManager.hasPlugin("org.jetbrains.kotlin.plugin.compose")) {
                buildModel.problems.reportMissingComposeProjectFeature()
            }

            val applicationBuildModel = context.getBuildModel(parentDefinition)
            buildModel.enabledPlatforms.value(definition.platforms.convention(DesktopPlatform.entries))

            val mainApplication = applicationBuildModel.applications.findByName("main")
                ?: buildModel.problems.reportUnableToFindMainApplication()

            withComposeMultiplatform {
                withDesktop {
                    application.mainClass = mainApplication.mainClassName.orNull
                    application.nativeDistributions.let { distributions ->
                        distributions.packageVersion = definition.version.orNull?.toString()
                        distributions.copyright = definition.copyright.orNull
                        distributions.description = definition.description.orNull
                        distributions.vendor = definition.vendor.orNull
                        distributions.licenseFile.convention(definition.licence)

                        definition.additionalRuntimeModules.orNull?.let {
                            if (it.isEmpty()) return@let
                            distributions.modules.clear()
                            distributions.modules.addAll(it)
                        }

                        context(distributions) {
                            val platforms = buildModel.enabledPlatforms.getOrElse(emptySet()).also {
                                when {
                                    it.singleOrNull() != DesktopPlatform.currentPlatform ->
                                        buildModel.problems.reportMultipleDesktopPlatformsSpecified(it)
                                }
                            }
                            platforms.forEach { platform ->
                                when (platform) {
                                    DesktopPlatform.linux -> definition.linuxPlatform.configurePlatform()
                                    DesktopPlatform.macos -> definition.macosPlatform.configurePlatform()
                                    DesktopPlatform.windows -> definition.windowsPlatform.configurePlatform()
                                }
                            }
                        }
                    }
                }
            }
        }

        context(desktopDistributions: JvmApplicationDistributions)
        private inline fun <reified P, T : PlatformPackagingExtension<P, *>> T.configurePlatform(
            action: T.() -> Unit
        ) where P : DesktopPlatformDistribution, P : Enum<P> {
            desktopDistributions.targetFormats += distributions.getOrElse(enumEntries<P>())
                .ifEmpty { enumEntries<P>() }
                .mapTo(mutableSetOf(), DesktopPlatformDistribution::format)
            action()
        }

        context(desktopDistributions: JvmApplicationDistributions)
        private fun LinuxPackagingExtension.configurePlatform() =
            configurePlatform {
                desktopDistributions.linux.iconFile.convention(icon)
                desktopDistributions.linux.shortcut = createShortcut.getOrElse(false)
                desktopDistributions.linux.appCategory = category.orNull
                desktopDistributions.linux.menuGroup = menuGroup.orNull
            }

        context(desktopDistributions: JvmApplicationDistributions)
        private fun MacosPackagingExtension.configurePlatform() =
            configurePlatform {
                desktopDistributions.macOS.iconFile.convention(icon)
                desktopDistributions.macOS.bundleID = project.group.toString()
                desktopDistributions.macOS.minimumSystemVersion = minimumMacosVersion.orNull
                desktopDistributions.macOS.appCategory = category.orNull?.rawName
                desktopDistributions.macOS.signing {
                    it.sign.convention(signing.enable.orElse(false))
                    it.identity.convention(signing.identity)
                    it.keychain.convention(signing.keychainPath)

                    // Enabling macOS notarization must be handled after the tasks have been registered
                    project.afterEvaluate { project ->
                        // Disable notarization tasks for non-macOS platforms
                        val notarize = HostManager.hostIsMac && signing.notarize.getOrElse(false)
                        distributions.orNull?.forEach { distribution ->
                            val formatName = distribution.format.name.replaceFirstChar(Char::uppercase)
                            // Configure the `default` build type task
                            project.tasks.named<AbstractNotarizationTask>("notarize$formatName").configure { task ->
                                task.enabled = notarize
                            }
                            // Configure the `release` build type task
                            project.tasks.named<AbstractNotarizationTask>("notarizeRelease$formatName").configure { task ->
                                task.enabled = notarize
                            }
                        }
                    }
                }
            }

        context(desktopDistributions: JvmApplicationDistributions)
        private fun WindowsPackagingExtension.configurePlatform() =
            configurePlatform {
                desktopDistributions.windows.iconFile.convention(icon)
                desktopDistributions.windows.shortcut = createShortcut.getOrElse(false)
                desktopDistributions.windows.console = runWithConsole.getOrElse(false)
                desktopDistributions.windows.dirChooser = chooseInstallDirectory.getOrElse(false)
                desktopDistributions.windows.perUserInstall = localUserInstallation.getOrElse(false)
                desktopDistributions.windows.menuGroup = menuGroup.orNull
            }

        private inline fun withJvm(crossinline action: KotlinJvmExtension.() -> Unit) =
            pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
                project.extensions.getByType(KotlinJvmExtension::class.java).action()
            }

        private inline fun withComposeMultiplatform(crossinline action: ComposeExtension.() -> Unit) =
            pluginManager.withPlugin("org.jetbrains.compose") {
                project.extensions.getByType(ComposeExtension::class.java).action()
            }

        private inline fun ComposeExtension.withDesktop(crossinline action: DesktopExtension.() -> Unit) =
            extensions.getByType(DesktopExtension::class.java).action()
    }
}