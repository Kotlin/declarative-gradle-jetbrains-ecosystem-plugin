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
import org.jetbrains.compose.desktop.application.dsl.JvmMacOSPlatformSettings
import org.jetbrains.compose.desktop.application.dsl.LinuxPlatformSettings
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.compose.desktop.application.dsl.WindowsPlatformSettings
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
                        val targetFormats = mutableSetOf<TargetFormat>()
                        context(targetFormats) {
                            buildModel.enabledPlatforms.getOrElse(emptySet()).forEach { platform ->
                                when (platform) {
                                    DesktopPlatform.linux -> definition.linuxPlatform.configurePlatform(distributions.linux)
                                    DesktopPlatform.macos -> definition.macosPlatform.configurePlatform(distributions.macOS)
                                    DesktopPlatform.windows -> definition.windowsPlatform.configurePlatform(distributions.windows)
                                }
                            }
                        }
                        distributions.targetFormats = targetFormats
                    }
                }
            }
        }

        context(targetFormats: MutableSet<TargetFormat>)
        private inline fun <reified P, T : PlatformPackagingExtension<P, *>> T.configurePlatform(
            action: T.() -> Unit
        ) where P : DesktopPlatformDistribution, P : Enum<P> {
            distributions.getOrElse(enumEntries<P>())
                .ifEmpty { enumEntries<P>() }
                .forEach { targetFormats += it.format }
            action()
        }

        context(targetFormats: MutableSet<TargetFormat>)
        private fun LinuxPackagingExtension.configurePlatform(settings: LinuxPlatformSettings) =
            configurePlatform {
                settings.iconFile.convention(icon)
                settings.shortcut = createShortcut.getOrElse(false)
                settings.appCategory = category.orNull
                settings.menuGroup = menuGroup.orNull
            }

        context(targetFormats: MutableSet<TargetFormat>)
        private fun MacosPackagingExtension.configurePlatform(settings: JvmMacOSPlatformSettings) =
            configurePlatform {
                settings.iconFile.convention(icon)
                settings.bundleID = project.group.toString()
                settings.minimumSystemVersion = minimumMacosVersion.orNull
                settings.appCategory = category.orNull?.rawName
                settings.signing {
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

        context(targetFormats: MutableSet<TargetFormat>)
        private fun WindowsPackagingExtension.configurePlatform(settings: WindowsPlatformSettings) =
            configurePlatform {
                settings.iconFile.convention(icon)
                settings.shortcut = createShortcut.getOrElse(false)
                settings.console = runWithConsole.getOrElse(false)
                settings.dirChooser = chooseInstallDirectory.getOrElse(false)
                settings.perUserInstall = localUserInstallation.getOrElse(false)
                settings.menuGroup = menuGroup.orNull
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