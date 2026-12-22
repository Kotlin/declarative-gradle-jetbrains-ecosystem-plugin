package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.definitions

public sealed interface DesktopVersion

internal data class DesktopVersionImpl(
    val majorVersion: Int,
    val minorVersion: Int? = null,
    val patch: Int? = null,
) : DesktopVersion {
    override fun toString(): String = "$majorVersion.${minorVersion ?: 0}.${patch ?: 0}"
}