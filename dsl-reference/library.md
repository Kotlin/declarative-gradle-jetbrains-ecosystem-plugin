# Library DSL Reference

```dcl
library {
    // Enables platforms library supports
    // Accepted values are LibraryPlatform values: jvm, common, web, ios, android.
    // These are the all platforms supported for now.
    platforms = listOf(common, jvm, web, ios, android)
    
    kotlin { // Kotlin compilation configuration common for all platforms
         compilerOptions { // Compiler arguments to apply for all Kotlin compilations
             // KotlinCommonCompilerOptions members are available here, see more at:
             // https://kotlinlang.org/api/kotlin-gradle-plugin/kotlin-gradle-plugin-api/org.jetbrains.kotlin.gradle.dsl/-kotlin-common-compiler-options/
             // (for example: languageVersion, apiVersion, freeCompilerArgs, etc.)
             freeCompilerArgs = listOf("-Xcollection-literals")
         }

        serialization { // Enables Kotlin serialization compiler plugins
            version = "1.11.0" // Version of kotlinx.serialization dependencies to add into the project, default is 1.11.0 
            // Serialization format dependencies to add
            // Accepted values are "json", "protobuf", "cbor", "hocon", "properties"
            enabledFormats = listOf("json")
        }
    }
    
    java { // Java compilation configuration common for all platforms
        compilerOptions { // Compiler arguments to apply for all Java compilations
            compilerArgs = listOf("-Xlint:deprecation", "-Xlint:unchecked")
        }
    }

    jvmPlatform { // JVM platform specific configurations
        toolchain { // JDK toolchain which is used both for compilation and test tasks
            releaseVersion = 21 // JDK release version
            vendor = ADOPTIUM // JDK vendor
            nativeImageCapable = false // Indicates if the JDK should be native-image capable
        }
        
        kotlin { // Kotlin JVM compilation configuration, overrides common configuration
            compilerOptions { // Compiler arguments to apply for all Kotlin JVM compilations
                // KotlinJvmCompilerOptions members are available here, see more at:
                // https://kotlinlang.org/api/kotlin-gradle-plugin/kotlin-gradle-plugin-api/org.jetbrains.kotlin.gradle.dsl/-kotlin-jvm-compiler-options/
                jvmTarget = JVM_21 // Generated JVM bytecode target version
            }
        }
    }

    webPlatform { // Web platform specific configurations
        // Limits "web" platform to given sub-platforms
        // Accepted values are WebSubplatform values: js, wasmJs.
        // If omitted (or empty), all subplatforms are enabled by default.
        subplatforms = listOf(js, wasmJs)

        kotlin { // Kotlin compilation configuration, overrides common configuration
            compilerOptions {
                // KotlinJsCompilerOptions members are available here, see more at:
                // https://kotlinlang.org/api/kotlin-gradle-plugin/kotlin-gradle-plugin-api/org.jetbrains.kotlin.gradle.dsl/-kotlin-js-compiler-options/
                // (for example: sourceMap, target, etc.)
                sourceMap = true // Generate JS source map
            }
        }
    }

    iosPlatform { // iOS platform specific configurations
        // Limits "ios" platform to given sub-platforms
        // Accepted values are IosSubplatform values: iosArm64, iosSimulatorArm64, iosX64.
        // If omitted (or empty), all iOS subplatforms are enabled by default.
        subplatforms = listOf(iosArm64, iosSimulatorArm64, iosX64)

        kotlin { // Kotlin compilation configuration, overrides common configuration
            compilerOptions {
                // KotlinNativeCompilerOptions members are available here, see more at:
                // https://kotlinlang.org/api/kotlin-gradle-plugin/kotlin-gradle-plugin-api/org.jetbrains.kotlin.gradle.dsl/-kotlin-native-compiler-options/
                moduleName = "library" // Specifies ObjectiveC module name
            }
        }
    }

    androidPlatform { // Android platform specific configurations
        minSdk = release(21) // Minimum Android SDK version the library supports, can be specified by `release(<version>) or `preview(<code-name>)` SDK version
        // Android SDK version to compile the library against
        // Compile SDK version can be specified by `release(<version>, <minor-version> (optional), <extension> (optional))`, `preview(<code-name>)`, `canary(<date>)`, `beta(<version>, <minor-version> (optional), <beta-version> (optional))`, or `addon(<vendor-name>, <addon-name>, <version>)` SDK version
        // Specific SDK package versions can be found in SDK Manager in Android Studio or Intellij (https://developer.android.com/tools/releases/platforms)
        compileSdk = release(37, 1) // In this example, the release version has API level 37 and minor version 1
        namespace = "com.example.library" // The namespace of the generated R and BuildConfig files
    
        kotlin { // Kotlin compilation configuration, overrides common configuration
            compilerOptions { // Compiler arguments to apply for all library's Android (JVM) compilations
                // KotlinJvmCompilerOptions members are available here, see more at:
                // https://kotlinlang.org/api/kotlin-gradle-plugin/kotlin-gradle-plugin-api/org.jetbrains.kotlin.gradle.dsl/-kotlin-jvm-compiler-options/
                jvmTarget = JVM_21 // Generated JVM bytecode target version
                freeCompilerArgs = listOf("-Xexport-kdoc", "-Xno-receiver-assertions") // Additional compiler arguments
            }
        }
    }

    compose { } // Enables Compose Multiplatform plugin and Compose compiler plugin

    dependencies { // Library dependencies
        api(project(":shared")) // Common dependency for all platforms
        implementation("org.jetbrains.kotlinx:kotlinx-html:0.12.0") // Common dependency for all platforms

        jvmPlatform { // JVM specific dependencies
            api("org.jetbrains.kotlinx:kotlinx-serialization-core:1.9.0")
            implementation("org.jetbrains.kotlin:kotlin-reflect")
            compileOnly("org.jspecify:jspecify:1.0.0")
            runtimeOnly("ch.qos.logback:logback-classic:1.5.18")
        }

        webPlatform { // Web specific dependencies
            implementation("org.jetbrains.kotlinx:kotlinx-browser:0.5.0")
        }

        iosPlatform { // iOS specific dependencies
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
        }
    
        androidPlatform { // Android specific dependencies
            implementation("androidx.compose.ui:ui:1.12.1")
        }
    }

    testing { // Library testing configuration
        jvmPlatform { // Testing configuration for JVM platform 
            useJUnitPlatform = true // Enable JUnit5 platform for tests
        }

        webPlatform { // Testing configuration for Web platform
            skip = true // Skip web tests
        }

        androidPlatform { // Testing configuration for Android platform
            hostTest { // Enables users to create `host` tests for the library's Android sources, i.e. tests running on JVM, or unit tests 
                // KotlinMultiplatformAndroidHostTest members are available here, see more at:
                // https://developer.android.com/reference/tools/gradle-api/9.5/com/android/build/api/dsl/KotlinMultiplatformAndroidHostTest
                targetSdk = release(36) // API level that the tests are targeting, can be also specified by `preview(<code-name>)` SDK version
            }

            deviceTest { // Enables users to create `device` tests for the library's Android sources, i.e. tests running on the deployment Android device, or instrumented tests
                // By default, the provided tests are instrumented using the `androidx.test.runner.AndroidJUnitRunner` instrumentation runner (i.e. the device test source set implicitly depends on `androidx.test:runner:+`)
                // KotlinMultiplatformAndroidDeviceTest members are available here, see more at:
                // https://developer.android.com/reference/tools/gradle-api/9.5/com/android/build/api/dsl/KotlinMultiplatformAndroidDeviceTest
                handleProfiling = true // Whether or not the instrumentation runner should automatically decide when to start/stop profiling, default value is `false` (profiling runs all the time)
            }
        }

        dependencies { // Testing dependencies
            implementation("org.jetbrains.kotlin:kotlin-test") // Common testing for all platforms 

            jvmPlatform { // JVM platform testing dependencies
                implementation("org.junit.jupiter:junit-jupiter:5.12.2")
                compileOnly("org.jetbrains:annotations:26.0.2")
                runtimeOnly("org.junit.platform:junit-platform-launcher:1.12.2")

                // test fixtures modifiers are also available here
                implementation(testFixtures(project(":shared")))
            }

            webPlatform { // Web platform testing dependencies
                implementation("org.jetbrains.kotlinx:kotlinx-browser:0.5.0")
            }

            iosPlatform { // iOS platform testing dependencies
                implementation("org.jetbrains.kotlin:kotlin-test")
            }

            androidPlatform { // Android platform testing dependencies
                hostTest { // Host (JVM) testing dependencies
                    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
                }

                deviceTest { // Device testing dependencies
                    implementation("androidx.test:rules:1.7.0")
                }
            }
        }
    }

    publishing { // Publishing configuration
        group = "com.example" // Publication group
        version = "1.0.0" // Publication name

        maven { // Enables Gradle 'maven-publish' plugin and configures publication to Maven
           name = "library" // Publication name
           repositoryUrl = "file:///tmp" // Publication repository url
           withDocs = true // Enable documentation publication
           withSources = true // Enable sources publication
        }

        iosFramework { // Enables publication of the library as an iOS framework
            static = true // Specifies if the framework is linked as a static (binary) library (false by default)
            linkerOpts = listOf("-lld") // Additional options passed to the linker by the Kotlin/Native compiler, see more at: https://gcc.gnu.org/onlinedocs/gcc/Link-Options.html
            export(libs.some.library) // Add a dependency to be exported in the framework
            transitiveExport = true // If dependencies added by the export method are resolved transitively or not
        }
    }
}
```

## Examples

- [examples/idea-wizard/utils/build.gradle.dcl](../examples/idea-wizard/utils/build.gradle.dcl)
- [examples/spring-petklinik/shared/build.gradle.dcl](../examples/spring-petklinik/shared/build.gradle.dcl)
