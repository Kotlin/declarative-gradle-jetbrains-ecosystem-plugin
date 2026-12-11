package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.version

public interface DesktopVersionModifiers {

    public fun version(majorVersion: Int, minorVersion: Int? = null, patch: Int? = null): DesktopVersion
}