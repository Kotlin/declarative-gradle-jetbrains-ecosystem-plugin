package org.jetbrains.kotlin.gradle.declarative.projecttype

import org.gradle.api.model.ObjectFactory
import javax.inject.Inject

internal abstract class DefaultIosApplicationPublishingExtension
@Inject constructor(objectFactory: ObjectFactory): IosApplicationPublishingExtension {

    override val xcodeIntegration: XcodeProjectIntegrationExtension =
        objectFactory.newInstance(DefaultXcodeProjectIntegrationExtension::class.java)
}