package org.jetbrains.kotlin.gradle.declarative.common.utils

import org.gradle.api.Project
import org.jetbrains.compose.ComposeExtension
import org.jetbrains.compose.desktop.DesktopExtension

public fun Project.isComposeDesktopApplicationConfigured(): Boolean {
    if (!pluginManager.hasPlugin("org.jetbrains.compose")) return false
    return extensions.findByType(ComposeExtension::class.java)?.let {
        @Suppress("INVISIBLE_REFERENCE")
        it.extensions.findByType(DesktopExtension::class.java)?._isJvmApplicationInitialized ?: false
    } ?: false
}

