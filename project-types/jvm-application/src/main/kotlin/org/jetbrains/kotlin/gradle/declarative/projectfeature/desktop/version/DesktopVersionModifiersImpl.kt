package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.version

import org.gradle.api.model.ObjectFactory

internal abstract class DesktopVersionModifiersImpl : DesktopVersionModifiers {
    override fun version(majorVersion: Int, minorVersion: Int?, patch: Int?): DesktopVersion =
        DesktopVersionImpl(majorVersion, minorVersion, patch)
}

internal fun ObjectFactory.newDesktopVersionModifiers(): DesktopVersionModifiers =
    newInstance(DesktopVersionModifiersImpl::class.java)