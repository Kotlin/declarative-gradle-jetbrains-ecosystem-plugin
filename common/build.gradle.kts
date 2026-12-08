plugins {
    alias(libs.plugins.kotlin.jvm)
    id("common-publishing")
}

kotlin {
    explicitApi()
}

dependencies {
    api(gradleApi())
    api(libs.kotlin.gradle.plugin)

    implementation(libs.kotlin.gradle.plugin.serialization)
    compileOnly(libs.android.kotlin.multiplatform)
    compileOnly(libs.jetbrains.compose)
    compileOnly(libs.compose.compiler)
}

commonPublishing {
    configureDefaultJvmPublication()
}