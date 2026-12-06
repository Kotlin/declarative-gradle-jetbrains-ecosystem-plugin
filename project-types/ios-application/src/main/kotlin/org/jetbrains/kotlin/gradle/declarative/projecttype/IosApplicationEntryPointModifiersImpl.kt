package org.jetbrains.kotlin.gradle.declarative.projecttype

internal sealed class IosApplicationEntryPointImpl : IosApplicationEntryPoint {

    data object Auto : IosApplicationEntryPointImpl(), IosApplicationEntryPoint.Auto

    data class Reference(override val qualifiedReference: String) : IosApplicationEntryPointImpl(), IosApplicationEntryPoint.Reference
}

internal abstract class IosApplicationEntryPointModifiersImpl : IosApplicationEntryPointModifiers {

    override val auto: IosApplicationEntryPoint.Auto = IosApplicationEntryPointImpl.Auto

    override fun reference(qualifiedRefence: String) = IosApplicationEntryPointImpl.Reference(qualifiedRefence)
}