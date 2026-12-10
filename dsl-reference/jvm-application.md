# JVM Application DSL Reference

```dcl
jvmApplication {
    mainClass = "com.example.app.MainKt" // Application main class
    name = "example-app" // Application name
    moduleName = "com.example.app" // The name of the application's Java module if it should run as a module
    jvmArgs = listOf("-Xmx512m", "-Dfile.encoding=UTF-8") // Application JVM arguments


    toolchain { // JDK toolchain which is used both for compilation and test tasks
        releaseVersion = 21 // JDK release version
        vendor = JvmVendor.ADOPTIUM // JDK vendor
        nativeImageCapable = false // Indicates if the JDK should be native-image capable
    }

    java { // Java compilation configuration
        compilerOptions { // compiler arguments to apply for all Java compilations
            compilerArgs = listOf("-Xlint:deprecation", "-Xlint:unchecked")
        }
    }

    kotlin { // Kotlin compilation configuration
        compilerOptions { // Compiler arguments to apply for all Kotlin compilations
            // KotlinJvmCompilerOptions members are also available here, see more at:
            // https://kotlinlang.org/api/kotlin-gradle-plugin/kotlin-gradle-plugin-api/org.jetbrains.kotlin.gradle.dsl/-kotlin-jvm-compiler-options/
            // (for example: languageVersion, apiVersion, jvmTarget, freeCompilerArgs, etc.)
        }
        
        serialization { // Enables Kotlin serialization compiler plugins
            version = "1.11.0" // Version of kotlinx.serialization dependencies to add into the project, default is 1.11.0 
            // Serialization format dependencies to add
            // Accepted values are "json", "protobuf", "cbor", "hocon", "properties"
            enabledFormats = listOf("json")
        }
    }

    spring { } // Enables Spring framework support by applying "org.springframework.boot" plugin and adding Spring bom to the dependencies
    
    compose { } // Enables Compose Multiplatform support by applying Compose Multiplatform plugin and Compose compiler plugin to the project

    dependencies { // Application dependencies
        implementation(project(":shared"))
        implementation("org.jetbrains.kotlin:kotlin-reflect")
        compileOnly("org.jspecify:jspecify:1.0.0")
        runtimeOnly("org.postgresql:postgresql")

        // It is possible exclude some transtive dependencies
        implementation("org.springframework.boot:spring-boot-starter-webmvc") {
            exclude(mapOf("group" to "org.springframework.boot", "module" to "spring-boot-starter-jackson"))
        }
        
        spring { // Spring specific dependencies, requires jvmApplication.spring {} to be applied
           developmentOnly("org.springframework.boot:spring-boot-docker-compose")
        }
    }

    testing { // Application testing configuration
        useJUnitPlatform = true // Enable JUnit5 platform for tests

        dependencies { // testing dependencies
            implementation("org.junit.jupiter:junit-jupiter:5.12.2")
            compileOnly("org.jetbrains:annotations:26.0.2")
            runtimeOnly("org.junit.platform:junit-platform-launcher:1.12.2")

            // test fixtures modifiers are also available here
            implementation(testFixtures(project(":shared")))
        }
    }

    packaging { // Application packaging configuration
        distribution { // Enables Gradle distribution plugin: https://docs.gradle.org/current/userguide/distribution_plugin.html
           name = "main" // The name of distribution
           classifier = "" // The classifier of the distribution, used as the archive classifier in the archives of this distribution
        }
        
        spring { // Spring specific packaging configuration
           bootBuildImage { // Configures Spring "bootBuildImage" task
               environment += mapOf(
                    "BP_JVM_CDS_ENABLED" to "true",
                    "BP_JVM_VERSION" to "25"
               )
           }
        }
    
        desktop { // Packaging configuration for desktop distribution with Compose, enables Compose Multiplatform support by applying Compose Multiplatform plugin and Compose compiler plugin
            platforms = listOf(linux, macos, windows) // Limits the platforms to distribute the application for, defaults to `linux`, `macos`, and `windows`

            version = version(<major-version>, <minor-version>?, <patch>?) // The application's version
            copyright = "..." // The application's copyright information (optional)
            description = "..." // Optional property for the description of the application (optional)
            vendor = "..." // The application's vendor (optional)
            licence = layout.projectDirectory.file("...") // The application's license file (optional)

            // Additional JVM runtime modules (optional)
            // By default, Compose includes these modules at runtime: "java.base", "java.desktop", "java.logging", "jdk.crypto.ec"
            additionalRuntimeModules += "jdk.unsupported"

            linuxPlatform { // Linux-specific distribution options
                distributions = listOf(deb, rpm) // Limits the distribution formats for the application to packaged into on Linux platform, defaults to `deb` and `rpm`

                icon = layout.projectDirectory.file("path/to/file.png") // The application's icon on Linux platform (.png) (optional)
                createShortcut = true // Enables creating a Linux shortcut upon installation (optional, default is `false`)
                category = "..." // The `Group` value in RPM .spec or `Section` value of DEB control file (optional)
                menuGroup = "..." // The Linux menu group the application is placed in (optional)
            }

            macosPlatform { // macOS-specific distribution options
                distributions = listOf(dmg, pkg) // Limits the distribution formats for the application to packaged into on macOS platform, defaults to `dmg` and `pkg`

                icon = layout.projectDirectory.file("path/to/file.icns") // The application's icon on macOS platform (.icns) (optional)
                minimumMacosVersion = "..." // The minimum macOS system version required to run the application (optional)
                // The category of the app in App Store (see more https://developer.apple.com/documentation/bundleresources/information-property-list/lsapplicationcategorytype) (optional, default is `utilities`)
                // The property will be modelled as enum instead of raw strings in the format "public.app-category.<category>"
                category = utilities
                
                signing { // The signing options for macOS distribution
                    enable = true // Enables signing for declared macOS distribution (default is `false`)
                    identity = "..." // The signing certificate's name
                    keychainPath = "..." // The path to the certificate's keychain
                    notarize = true // Enables the notarization of the application for third-party distribution
                }
            }

            windowsPlatform { // Windows-specific distribution options
                distributions = listOf(exe, msi) // Limits the distribution formats for the application to packaged into on Windows platform, defaults to `msi` and `exe`

                icon = layout.projectDirectory.file("path/to/file.ico") // The application's icon on Windows platform (.ico) (optional)
                createShortcut = true // Enables creating a Windows shortcut upon installation (optional, default is `false`)
                runWithConsole = true // Enables running the application alongside the Windows console (optional, default is `false`)
                chooseInstallDirectory = true // Enables the option for users to choose where to install the application (optional, default is `false`)
                localUserInstallation = true // Enables installation of the application for the current local Windows profile (optional, default is `false`)
                menuGroup = "..." // The group the application belongs to in Windows Start menu (optional; when left unassigned, the application will not be visible in the menu)
            }
        }
        
        resource { } // Expose this assembled Application to another project to consume it as resource
    }
}
```

## Examples

- [examples/idea-wizard/app/build.gradle.dcl](../examples/idea-wizard/app/build.gradle.dcl)
- [examples/spring-petklinik/backend/build.gradle.dcl](../examples/spring-petklinik/backend/build.gradle.dcl)
