package org.jetbrains.kotlin.gradle.declarative.compiler.annotations

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
annotation class IosApplicationEntryPoint(val applicationName: String = "")
