package org.jetbrains.kotlin.gradle.declarative.projecttype

import org.gradle.api.tasks.Nested
import org.gradle.features.binding.Definition
import org.jetbrains.kotlin.gradle.declarative.common.definitions.CommonPackagingExtension
import org.jetbrains.kotlin.gradle.declarative.common.definitions.PackagingExtension
import org.jetbrains.kotlin.gradle.declarative.common.definitions.ecosystem.web.WebEcosystemDefinition

@Suppress("UnstableApiUsage")
public interface WebApplicationProjectType : Definition<WebApplicationBuildModel>, WebEcosystemDefinition {

    @get:Nested
    public val dependencies: WebApplicationDependenciesExtension

    @get:Nested
    public val packaging: CommonPackagingExtension
}