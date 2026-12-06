package org.jetbrains.kotlin.gradle.declarative.projecttype

import org.gradle.api.model.ObjectFactory
import javax.inject.Inject

internal abstract class DefaultIosApplicationProjectType
@Inject constructor(objectFactory: ObjectFactory) : IosApplicationProjectType {

    override val publishing: IosApplicationPublishingExtension =
        objectFactory.newInstance(DefaultIosApplicationPublishingExtension::class.java)
}