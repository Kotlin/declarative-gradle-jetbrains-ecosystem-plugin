package org.jetbrains.kotlin.gradle.declarative.projecttype

import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.features.binding.BuildModel
import org.jetbrains.kotlin.gradle.declarative.common.definitions.ecosystem.ios.IosSubplatform

@Suppress("UnstableApiUsage")
public interface IosApplicationBuildModel : BuildModel {

    public val enabledSubplatforms: SetProperty<IosSubplatform>

    public val productName: Property<String>

    public val productBundleIdentifier: Property<String>

    public val marketingVersion: Property<String>

    public val usesObjectiveCInterop: Property<Boolean>
}