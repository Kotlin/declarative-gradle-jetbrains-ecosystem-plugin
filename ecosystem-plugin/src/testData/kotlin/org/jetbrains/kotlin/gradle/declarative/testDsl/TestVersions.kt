package org.jetbrains.kotlin.gradle.declarative.testDsl

interface TestVersions {
    object Gradle {
        const val G_9_9 = "9.9.3"

        const val MIN_SUPPORTED = G_9_9
        const val MAX_SUPPORTED = G_9_9
    }

    object Kotlin {
        const val CURRENT = "2.5.0"
    }

    object Dependencies {
        const val COROUTINES = "1.11.0"
        const val DATETIME = "0.8.0"
    }

    object Android {
        const val NIGHTLY_BUILD = "16752335"
        const val ECOSYSTEM_PLUGIN = "9.6.0-dev"
    }

    object Compose {
        const val CURRENT = "1.13.0"

        const val MATERIAL_3 = "1.5.0"
    }
}
