package org.jetbrains.kotlin.gradle.declarative.projecttype

import org.gradle.api.model.ObjectFactory
import javax.inject.Inject

internal abstract class DefaultXcodeProjectIntegrationExtension
@Inject constructor(objectFactory: ObjectFactory) :
    XcodeProjectIntegrationExtension,
    IosApplicationEntryPointModifiers by objectFactory.newIosApplicationEntryPointModifiers()