@file:Suppress("INVISIBLE_REFERENCE")
package org.jetbrains.kotlin.gradle.declarative.common.utils

import org.gradle.api.GradleException
import org.gradle.api.problems.ProblemId
import kotlin.reflect.jvm.internal.useK1Implementation
import org.gradle.api.problems.ProblemReporter

public inline fun whenAGPAvailable(action: () -> Unit) {
    try {
        Class.forName("com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension")
        action()
    } catch (_: ClassNotFoundException) {

    }
}

/**
 * Due to `kotlin-reflect` moving away from K1 descriptor API, it is not currently possible to resolve declarative
 * definitions from the Android ecosystem plugin with the new K2 semantics. Therefore, it is MANDATORY to enable K1
 * semantics when using our ecosystem plugin in conjunction with the Android ecosystem plugin.
 */
@Suppress("UnstableApiUsage")
public fun ProblemReporter.assertAndroidEcosystemDeclarativeDslResolutionPossible(problemId: ProblemId) {
    // Because DCL resolution relies on `kotlin-reflect`, we cannot set the (system) property directly programmatically
    // as `kotlin.reflect.jvm.internal.SystemPropertiesKt` class is already loaded. Moreover, we cannot set the
    // internal flag to `true` programmatically, as the earliest entry point to do so is during our ecosystem plugin
    // application to Gradle settings. At that point, the `settings.gradle.dcl` was interpreted and resolved, some
    // classes/fields/methods were resolved by `kotlin-reflect` using new (K2) compiler semantics, so switching to
    // K1 implementation is unsafe and the subsequent DCL resolution.
    //
    // The best we can do is to ensure the user has set the flag in `gradle.properties`, otherwise we report a
    // diagnostic.
    if (!useK1Implementation) {
        throw throwing(
            GradleException("Missing `-Dkotlin.reflect.jvm.useK1Implementation=true` JVM argument in Gradle daemon process when `com.android.ecosystem` plugin is applied!"),
            problemId
        ) {
            it.details("""
                From Gradle 9.9.0 and onwards, Android ecosystem declarative definitions cannot resolve properly without using K1 implementation in `kotlin-reflect`.
            """.trimIndent())
            it.solution("""
                Add `org.gradle.jvmargs=-Dkotlin.reflect.jvm.useK1Implementation=true` to `gradle.properties` of your (root) project if you are using the Android ecosystem plugin.
            """.trimIndent())
        }
    }
}