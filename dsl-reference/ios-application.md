# iOS Application DSL Reference

```kotlin
iosApplication {
    subplatforms = listOf(iosArm64, iosSimulatorArm64, iosX64)

    kotlin { // Kotlin/Native compilation configuration
        compilerOptions { // Compiler arguments to apply for all Kotlin/Native compilations
            // KotlinNativeCompilerOptions members are available here, see more at:
            // https://kotlinlang.org/api/kotlin-gradle-plugin/kotlin-gradle-plugin-api/org.jetbrains.kotlin.gradle.dsl/-kotlin-native-compiler-options/
        }
    }

    dependencies {
        api("...") // Additionally, the dependency is automatically exported to Xcode
        implementation("...")
    }

    publishing { // Publishing configuration
        group = "com.example" // Publication group; alternatively, following Apple convention: packageIdentifier
        version = "1.0.0"   // Publication version
        xcodeIntegration { // Configures how the Kotlin application code should be integrated into the Xcode project
            // By default, the sources are integrated using Swift export
            // Determines which @IosApplicationEntryPoint function is used as an entry point of the Xcode iOS app located in the project's Kotlin sources or its dependencies
            // The entry point can be specified using the following options:
            // - `auto` which finds an entry point automatically
            // - `reference("<qualified-reference>")` which finds an entry point whose qualified reference in Kotlin code exactly matches the provided `<qualified-reference>` (supports public namespaces from external dependencies)
            // By default, this option is set to `auto`
            entryPoint = auto | reference("...")
            withObjectiveCInterop = true // Enables Objective-C interop instead of Swift export, by default this option is set to `false`
        }
    }
}
```