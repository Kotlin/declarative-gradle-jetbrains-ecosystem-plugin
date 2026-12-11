package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.version

public sealed interface DesktopVersion {

    public val majorVersion: Int

    public val minorVersion: Int?

    public val patch: Int?
}