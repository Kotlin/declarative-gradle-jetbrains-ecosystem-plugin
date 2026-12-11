package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

import org.gradle.api.model.ObjectFactory
import javax.inject.Inject

@Suppress("UnstableApiUsage")
public fun DesktopPackagingBindingBuilder.withDefaultDesktopPackagingExtensionImplementationType(): DesktopPackagingBindingBuilder =
    withUnsafeDefinitionImplementationType(DefaultDesktopPackagingExtension::class.java)

internal abstract class DefaultDesktopPackagingExtension
@Inject constructor(objectFactory: ObjectFactory) : DesktopPackagingExtension,
    DesktopVersionModifiers by objectFactory.newInstance(DesktopVersionModifiersImpl::class.java)