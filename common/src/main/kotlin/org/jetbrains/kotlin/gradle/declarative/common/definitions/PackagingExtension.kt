package org.jetbrains.kotlin.gradle.declarative.common.definitions

import org.gradle.features.binding.BuildModel
import org.gradle.features.binding.Definition

/**
 * Describes how the application should be packaged.
 */
@Suppress("UnstableApiUsage")
public interface PackagingExtension<B : BuildModel> : Definition<B>

@Suppress("UnstableApiUsage")
public interface CommonPackagingExtension : PackagingExtension<BuildModel.None>