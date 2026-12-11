package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

import org.gradle.api.provider.Property
import org.gradle.features.binding.BuildModel
import org.gradle.features.binding.Definition

@Suppress("UnstableApiUsage")
public interface MacosSigningExtension : Definition<BuildModel.None> {

    public val enable: Property<Boolean>

    public val identity: Property<String>

    public val keychainPath: Property<String>

    public val notarize: Property<Boolean>
}