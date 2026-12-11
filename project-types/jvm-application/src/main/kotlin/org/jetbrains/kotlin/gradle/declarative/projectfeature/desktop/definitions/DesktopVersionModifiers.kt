package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

public sealed interface DesktopVersionModifiers {

    public fun version(majorVersion: Int, minorVersion: Int? = null, patch: Int? = null): DesktopVersion
}

internal abstract class DesktopVersionModifiersImpl : DesktopVersionModifiers {
    override fun version(majorVersion: Int, minorVersion: Int?, patch: Int?): DesktopVersion =
        DesktopVersionImpl(majorVersion, minorVersion, patch)
}