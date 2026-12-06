package org.jetbrains.kotlin.gradle.declarative.projecttype

import org.gradle.api.provider.ListProperty
import org.gradle.api.tasks.Nested
import org.gradle.features.binding.Definition
import org.jetbrains.kotlin.gradle.declarative.common.definitions.compilation.KotlinNativeCompilationExtension
import org.jetbrains.kotlin.gradle.declarative.common.definitions.ecosystem.ios.IosSubplatform

@Suppress("UnstableApiUsage")
public interface IosApplicationProjectType : Definition<IosApplicationBuildModel> {

    public val subplatforms: ListProperty<IosSubplatform>

    @get:Nested
    public val kotlin: KotlinNativeCompilationExtension

    @get:Nested
    public val dependencies: IosApplicationDependenciesExtension

    @get:Nested
    public val publishing: IosApplicationPublishingExtension
}