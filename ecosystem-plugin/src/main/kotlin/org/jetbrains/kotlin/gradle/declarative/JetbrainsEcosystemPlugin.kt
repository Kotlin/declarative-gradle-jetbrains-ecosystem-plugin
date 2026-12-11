@file:Suppress("INVISIBLE_REFERENCE")
package org.jetbrains.kotlin.gradle.declarative

import org.gradle.api.Plugin
import org.gradle.api.initialization.Settings
import org.gradle.api.logging.Logging
import org.gradle.api.problems.Problems
import org.gradle.features.annotations.RegistersProjectFeatures
import org.jetbrains.kotlin.gradle.declarative.common.utils.assertAndroidEcosystemDeclarativeDslResolutionPossible
import org.jetbrains.kotlin.gradle.declarative.extensions.ComposeAndroidApplicationProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.androidecosystem.AndroidEcosystemProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.compose.ComposeJvmApplicationProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.compose.ComposeLibraryProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.DesktopPackagingProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.distribution.DistributionProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.iosframework.IosFrameworkPublishingProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.kotlinserialization.KotlinSerializationProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.mavenpublish.MavenPublishProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.resource.ResourceProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projectfeature.spring.SpringProjectFeaturePlugin
import org.jetbrains.kotlin.gradle.declarative.projecttype.JetBrainsJvmApplicationPlugin
import org.jetbrains.kotlin.gradle.declarative.projecttype.JetBrainsLibraryPlugin
import org.jetbrains.kotlin.gradle.declarative.projecttype.WebApplicationPlugin
import javax.inject.Inject

@Suppress("UnstableApiUsage")
@RegistersProjectFeatures(
    JetBrainsJvmApplicationPlugin::class,
    WebApplicationPlugin::class,
    JetBrainsLibraryPlugin::class,
    DistributionProjectFeaturePlugin::class,
    KotlinSerializationProjectFeaturePlugin::class,
    SpringProjectFeaturePlugin::class,
    ResourceProjectFeaturePlugin::class,
    MavenPublishProjectFeaturePlugin::class,
    IosFrameworkPublishingProjectFeaturePlugin::class,
    AndroidEcosystemProjectFeaturePlugin::class,
    ComposeLibraryProjectFeaturePlugin::class,
    ComposeAndroidApplicationProjectFeaturePlugin::class,
    ComposeJvmApplicationProjectFeaturePlugin::class,
    DesktopPackagingProjectFeaturePlugin::class,
)
public abstract class JetbrainsEcosystemPlugin : Plugin<Settings> {

    @get:Inject
    protected abstract val problems: Problems

    private val logger = Logging.getLogger(JetbrainsEcosystemPlugin::class.java)

    private val kotlinReflectWithoutK1Semantics = problems.groups.others
        .group("jetbrains-ecosystem")
        .problemId("kotlin-reflect-without-K1-semantics")

    override fun apply(target: Settings) {
        logger.info("JetbrainsEcosystemPlugin applied to settings")

        // If Android ecosystem plugin is present, we must ensure Gradle can resolve its declarative definitions
        target.pluginManager.withPlugin("com.android.ecosystem") {
            problems.reporter.assertAndroidEcosystemDeclarativeDslResolutionPossible(kotlinReflectWithoutK1Semantics)
        }
    }
}
