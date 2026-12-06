package org.jetbrains.kotlin.gradle.declarative.projecttype

import org.gradle.api.provider.Property
import org.gradle.features.binding.BuildModel
import org.gradle.features.binding.Definition
import org.jetbrains.kotlin.name.FqName

@Suppress("UnstableApiUsage")
public interface XcodeProjectIntegrationExtension : Definition<BuildModel.None>, IosApplicationEntryPointModifiers {

    public val entryPoint: Property<IosApplicationEntryPoint>

    public val withObjectiveCInterop: Property<Boolean>
}

public sealed interface IosApplicationEntryPoint {

    public sealed interface Auto : IosApplicationEntryPoint

    public sealed interface Reference : IosApplicationEntryPoint {
        public val qualifiedReference: String
    }

    public companion object {
        public val IosApplicationEntryPoint.qualifiedReference: FqName? get() =
            when (this) {
                is Auto -> null
                is Reference -> FqName(qualifiedReference)
            }
    }
}