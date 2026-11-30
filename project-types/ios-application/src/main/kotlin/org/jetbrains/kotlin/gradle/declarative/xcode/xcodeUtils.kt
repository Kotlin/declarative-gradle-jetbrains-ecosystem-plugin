package org.jetbrains.kotlin.gradle.declarative.xcode

import com.apple.xcode.project.format.XCSchema
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.Exec
import org.gradle.api.tasks.TaskProvider
import org.jetbrains.kotlin.gradle.declarative.IosApplicationBuildModel
import org.jetbrains.kotlin.gradle.declarative.XcodeProjectGenerationExtension
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.CompileSourcesBuildPhase
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.Configuration
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.FileReference
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.Folder
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.FrameworksBuildPhase
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.Group
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.Project
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.ProjectLocalizationInfo
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.ResourcesBuildPhase
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.ScriptBuildPhase
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asAbbreviatedProductTypeId
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asConfigurationName
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asFileTypeId
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asLanguage
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asLocalTargetReference
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asProductsFilePath
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asProjectFilePath
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.defaultNativeTargetBuildSettings
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.defaultProjectBuildSettings
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.nativeTarget
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.randomObjectId
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinMetadataTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinSharedNativeCompilation
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile
import org.jetbrains.kotlin.konan.target.Family
import org.jetbrains.kotlin.library.components.metadata
import org.jetbrains.kotlin.library.loader.KlibLoader
import org.jetbrains.kotlin.library.metadata.parsePackageFragment
import org.jetbrains.kotlin.metadata.ProtoBuf
import org.jetbrains.kotlin.metadata.deserialization.NameResolverImpl
import org.jetbrains.kotlin.serialization.deserialization.getClassId
import java.io.File

context(buildModel: IosApplicationBuildModel)
private val emptyXcodeProject: XCSchema.Project get() =
    Project(
        defaultConfigurationName = "Release".asConfigurationName,
        configurations = listOf(
            Configuration("Release".asConfigurationName),
            Configuration("Debug".asConfigurationName)
        ),
        localizationInfo = ProjectLocalizationInfo(
            development = "en".asLanguage,
            supported = setOf("Base".asLanguage)
        ),
        files = listOf(
            Group(
                name = "Products",
                path = "".asProductsFilePath,
                children = listOf(
                    FileReference(
                        path = buildModel.productName.get().asProductsFilePath,
                        objectID = randomObjectId,
                        explicitFileType = "wrapper.application".asFileTypeId,
                        includeInIndex = false
                    )
                )
            ),
//            FileReference(
//                path = "src/Info.plist".asRawFilePath,
//                textEncoding = XCSchema.TextEncoding.getUtf8()
//            ),
            Folder(
                path = "src".asProjectFilePath,
                targets = setOf("app".asLocalTargetReference),
//                membershipExceptions = listOf(
//                    TargetExceptionSet(
//                        target = "app".asLocalTargetReference,
//                        sense = XCSchema.ExceptionSetSense.exclusions(),
//                        membershipExceptions = setOf("Info.plist".asFolderMemberId)
//                    )
//                )
            )
        ),
        targets = listOf(
            nativeTarget(
                name = "app",
                product = null, // TODO
                productTypeId = "application".asAbbreviatedProductTypeId,
                buildPhases = listOf(
                    CompileSourcesBuildPhase(),
                    FrameworksBuildPhase(),
                    ResourcesBuildPhase(),
                    ScriptBuildPhase(
                        name = "Build Kotlin",
                        logEnvironmentVariables = true,
                        runOnEveryBuild = true,
                        script = $$"""
                            if [ \"YES\" = \"$OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED\" ]; then
                                echo \"Skipping Gradle build task invocation due to OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED environment variable set to \\\"YES\\\"\"
                                exit 0
                            fi
                            $GRADLEW_PATH -p $SRCROOT :embedAndSignAppleFrameworkForXcode
                        """.trimIndent()
                    )
                ),
                buildSettings = mutableMapOf<String, XCSchema.BuildSetting>().apply { defaultNativeTargetBuildSettings }
            )
        ),
        buildSettings = mutableMapOf<String, XCSchema.BuildSetting>().apply { defaultProjectBuildSettings }
    )


private val Project.compileIosTasks: Sequence<TaskProvider<KotlinNativeCompile>> get() = sequence {
    val kmpExtension = extensions.getByType(KotlinMultiplatformExtension::class.java)
    kmpExtension.targets.forEach { target ->
        if (target is KotlinMetadataTarget) {
            target.compilations.forEach { compilation ->
                if (compilation !is KotlinSharedNativeCompilation) return@forEach
                if (compilation.konanTargets.any { it.family != Family.IOS }) return@forEach
                yield(compilation.compileTaskProvider)
            }
        }
    }
}

context(buildModel: IosApplicationBuildModel)
private fun List<Provider<File>>.collectIosApplicationEntryPointsFromKlibs(): List<String> {
    val result = KlibLoader {
        forEach { klib ->
            libraryPaths(klib.get())
        }
    }.load()

    return buildList {
        result.librariesStdlibFirst.forEach { library ->
            val metadata = library.metadata
            metadata.getPackageNames().forEach { packageFqName ->
                metadata.getPackageFragmentNames(packageFqName).forEach { fragmentName ->
                    val fragment = parsePackageFragment(metadata.getPackageFragment(packageFqName, fragmentName))
                    val resolver = NameResolverImpl(fragment.strings, fragment.qualifiedNames)
                    fragment.`package`.functionList.forEach { function ->
                        val entryPointAnnotation = function.annotationList.find { annotation ->
                            resolver.getClassId(annotation.id).asSingleFqName().asString().endsWith("IosApplicationEntryPoint")
                        } ?: return@forEach
                        val argumentMapping = entryPointAnnotation.argumentList.associateBy(
                            keySelector = { resolver.getString(it.nameId) },
                            valueTransform = ProtoBuf.Annotation.Argument::getValue
                        )
                        val applicationName = argumentMapping["applicationName"]?.stringValue?.let(resolver::getString) ?: ""
                        val swiftReference = argumentMapping["swiftReference"]?.stringValue?.let(resolver::getString) ?: return@forEach
                        if (applicationName.isEmpty() || applicationName == buildModel.productName.get()) {
                            add(swiftReference)
                        }
                    }
                }
            }
        }
    }
}

context(buildModel: IosApplicationBuildModel)
private fun Project.registerFindIosApplicationEntryPointTask(xcodeProjectDir: File) = tasks.register("findIosApplicationEntryPoint") {
    val compiledKlibs = compileIosTasks.map { compileTask ->
        it.dependsOn(compileTask)
        compileTask.flatMap(KotlinNativeCompile::klibOutput)
    }.toList()

    it.outputs.upToDateWhen { xcodeProjectDir.exists() }
    it.doLast { task ->
        compiledKlibs.collectIosApplicationEntryPointsFromKlibs().forEach { entryPoint ->
            task.logger.lifecycle("Found entry point: $entryPoint")
        }
    }
}

context(buildModel: IosApplicationBuildModel)
internal fun XcodeProjectGenerationExtension.registerXcodeProjectGenerationTasks(project: Project) {
    val xcodeProjectDir = project.projectDir.resolve("${buildModel.productName.get()}.xcodeproj")

    val findIosApplicationEntryPointTask = project.registerFindIosApplicationEntryPointTask(xcodeProjectDir)

    val generateEmptyXcodeProject = project.tasks.register("generateEmptyXcodeProject") {
        it.dependsOn(findIosApplicationEntryPointTask)
        it.outputs.dir(xcodeProjectDir)
        it.outputs.upToDateWhen { xcodeProjectDir.exists() }

        it.doLast {
            xcodeProjectDir.mkdir()
            val xcproj = xcodeProjectDir.resolve("project.xcproj")
            xcproj.writeText(emptyXcodeProject.jsonRepresentation().toByteArray().toString(Charsets.UTF_8))
        }
    }

    val buildIosApplication = project.tasks.register("buildIosApplication", Exec::class.java) { task ->
        task.dependsOn(generateEmptyXcodeProject)

        task.environment("GRADLEW_PATH", System.getenv("GRADLEW_PATH") ?: task.project.projectDir.absolutePath)
        task.commandLine = listOf("xcodebuild", "build", "CODE_SIGNING_REQUIRED=NO", "CODE_SIGNING_ALLOWED=NO")
    }

    project.tasks.matching { it.name == "build" }.configureEach { task ->
        task.dependsOn(buildIosApplication)
    }
}