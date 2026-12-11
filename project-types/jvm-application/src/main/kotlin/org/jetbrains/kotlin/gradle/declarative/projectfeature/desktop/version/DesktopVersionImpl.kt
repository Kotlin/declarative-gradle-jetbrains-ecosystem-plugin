package org.jetbrains.kotlin.gradle.declarative.projectfeature.desktop.version

internal data class DesktopVersionImpl(
    override val majorVersion: Int,
    override val minorVersion: Int? = null,
    override val patch: Int? = null
) : DesktopVersion