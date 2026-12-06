plugins {
    alias(libs.plugins.kotlin.jvm)
    id("common-publishing")
}

kotlin {
    explicitApi()
}

dependencies {
    api(gradleApi())
    implementation(libs.kotlinx.serialization.json)
    compileOnly(libs.kotlin.compiler)
}

commonPublishing {
    configureDefaultJvmPublication()
}