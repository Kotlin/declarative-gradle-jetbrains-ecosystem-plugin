@file:Suppress("INVISIBLE_REFERENCE")
package org.jetbrains.kotlin.gradle.declarative.xcode

import com.apple.xcode.project.format.XCSchema
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.jsonPrimitive
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.FileCollection
import org.gradle.api.problems.Problems
import org.gradle.api.provider.Property
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.*
import org.jetbrains.kotlin.gradle.declarative.problems.IosApplicationProblems
import org.jetbrains.kotlin.gradle.declarative.projecttype.IosApplicationBuildModel
import org.jetbrains.kotlin.gradle.declarative.projecttype.IosApplicationEntryPoint
import org.jetbrains.kotlin.gradle.declarative.projecttype.IosApplicationEntryPoint.Companion.qualifiedReference
import org.jetbrains.kotlin.gradle.declarative.projecttype.XcodeProjectIntegrationExtension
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
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.TargetExceptionSet
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asAbbreviatedProductTypeId
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asConfigurationName
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asFileTypeId
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asFolderMemberId
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asLanguage
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asLocalTargetReference
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asProductsFilePath
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.asProjectFilePath
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.defaultNativeTargetBuildSettings
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.defaultProjectBuildSettings
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.nativeTarget
import org.jetbrains.kotlin.gradle.declarative.xcode.XCSchema.randomObjectId
import org.jetbrains.kotlin.gradle.declarative.xcode.plist.Info
import org.jetbrains.kotlin.gradle.declarative.xcode.plist.writeToPlistFile
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile
import org.jetbrains.kotlin.gradle.tasks.dependsOn
import org.jetbrains.kotlin.konan.target.Family
import org.jetbrains.kotlin.library.components.metadata
import org.jetbrains.kotlin.library.loader.KlibLoader
import org.jetbrains.kotlin.library.metadata.parsePackageFragment
import org.jetbrains.kotlin.name.FqName
import java.io.ByteArrayInputStream
import javax.inject.Inject

private const val COMPILER_PLUGIN_ID: String = "org.jetbrains.kotlin.gradle.declarative.compiler"

internal val String.pascalCase: String get() =
    split("-", "_").joinToString("") { it.replaceFirstChar(Char::uppercase) }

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
            FileReference(
                path = "src/xcode/Info.plist".asProjectFilePath,
                textEncoding = XCSchema.TextEncoding.getUtf8()
            ),
            Folder(
                path = "src/xcode".asProjectFilePath,
                targets = setOf("app".asLocalTargetReference),
                membershipExceptions = listOf(
                    TargetExceptionSet(
                        target = "app".asLocalTargetReference,
                        sense = XCSchema.ExceptionSetSense.exclusions(),
                        membershipExceptions = setOf("Info.plist".asFolderMemberId)
                    )
                )
            )
        ),
        targets = listOf(
            nativeTarget(
                name = "app",
                product = null, // XCSchema.GroupTreeReference.namePath("Products/${buildModel.productName.get()}.app".asNamePath)
                productTypeId = "application".asAbbreviatedProductTypeId,
                buildPhases = listOf(
                    ScriptBuildPhase(
                        name = "Build Kotlin",
                        logEnvironmentVariables = true,
                        runOnEveryBuild = true,
                        script =
                            //language=sh
                            $$"""
                            |if [ \"YES\" = \"$OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED\" ]; then
                            |    echo \"Skipping Gradle build task invocation due to OVERRIDE_KOTLIN_BUILD_IDE_SUPPORTED environment variable set to \\\"YES\\\"\"
                            |    exit 0
                            |fi
                            |$GRADLEW_PATH -p $SRCROOT $${
                                when (buildModel.usesObjectiveCInterop.getOrElse(false)) {
                                    true -> ":embedAndSignAppleFrameworkForXcode"
                                    false -> ":embedSwiftExportForXcode"
                                }
                            }
                            """.trimMargin()
                    ),
                    CompileSourcesBuildPhase(),
                    FrameworksBuildPhase(),
                    ResourcesBuildPhase(),
                ),
                buildSettings = mutableMapOf<String, XCSchema.BuildSetting>().apply { defaultNativeTargetBuildSettings }
            )
        ),
        buildSettings = mutableMapOf<String, XCSchema.BuildSetting>().apply { defaultProjectBuildSettings }
    )

private val Project.iosCompileTasks: Sequence<TaskProvider<KotlinNativeCompile>> get() = sequence {
    val kmpExtension = extensions.getByType(KotlinMultiplatformExtension::class.java)
    kmpExtension.targets.forEach { target ->
        if (target is KotlinNativeTarget) {
            target.compilations.forEach { compilation ->
                if (compilation.konanTarget.family != Family.IOS) return@forEach
                yield(compilation.compileTaskProvider)
            }
        }
    }
}

internal abstract class IosApplicationEntryPointService : BuildService<BuildServiceParameters.None> {
    lateinit var entryPoint: CollectedEntryPoint
}

@Suppress("UnstableApiUsage")
internal abstract class FindIosApplicationEntryPointTask : DefaultTask() {

    @get:Inject
    abstract val problems: Problems

    @get:ServiceReference("iosApplicationEntryPoint")
    abstract val entryPointService: Property<IosApplicationEntryPointService>

    @get:Internal
    abstract val buildModel: Property<IosApplicationBuildModel>

    @Internal
    val referencedEntryPoint: Property<IosApplicationEntryPoint> = project.objects
        .property(IosApplicationEntryPoint::class.java)

    @get:InputFiles
    abstract val compiledKlibs: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val xcodeProjectDir: DirectoryProperty

    init {
        onlyIf { xcodeProjectDir.isPresent && !compiledKlibs.isEmpty }
        outputs.upToDateWhen { xcodeProjectDir.asFile.get().exists() }
    }

    @TaskAction
    fun findEntryPoint() {
        val entryPointService = entryPointService.get()
        val entryPoints = compiledKlibs.collectIosApplicationEntryPointsFromKlibs()
        entryPointService.entryPoint = entryPoints.mostRelevantEntryPoint(referencedEntryPoint.orNull?.qualifiedReference)
            ?: throw problems.reporter.throwing(
                GradleException("Unable to find an iOS application entry point!"),
                IosApplicationProblems.NO_ENTRY_POINT_FOUND
            ) {
                it.details("An entry point function (annotated with '@IosApplicationEntryPoint') is missing in the project sources and/or dependencies.")
                    .solution("Declare a public top-level function annotated with `@IosApplicationEntryPoint' in the project, or import a dependency that declares one.")
            }
    }

    @OptIn(ExperimentalSerializationApi::class)
    private fun FileCollection.collectIosApplicationEntryPointsFromKlibs(): Set<CollectedEntryPoint> {
        val result = KlibLoader { forEach(::libraryPaths) }.load()
        return mutableSetOf<CollectedEntryPoint>().apply {
            result.librariesStdlibFirst.forEach { library ->
                val metadata = library.metadata
                metadata.getPackageNames().forEach { packageFqName ->
                    metadata.getPackageFragmentNames(packageFqName).forEach { fragmentName ->
                        val fragment = parsePackageFragment(metadata.getPackageFragment(packageFqName, fragmentName))
                        fragment.`package`.functionList.forEach { function ->
                            val entryPointMetadata = function.compilerPluginDataList.find { data ->
                                data.hasPluginId() && fragment.strings.getString(data.pluginId) == COMPILER_PLUGIN_ID
                            } ?: return@forEach
                            val jsonData = ByteArrayInputStream(entryPointMetadata.data.toByteArray()).use {
                                Json.decodeFromStream<JsonObject>(it)
                            }
                            val applicationName = jsonData["applicationName"]?.jsonPrimitive?.contentOrNull ?: ""
                            val kotlinReference = jsonData["kotlinReference"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                            val swiftReference = jsonData["swiftReference"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                            val specifiesApplicationName = applicationName == buildModel.flatMap(IosApplicationBuildModel::productName).get()
                            if (applicationName.isEmpty() || specifiesApplicationName) {
                                this += CollectedEntryPoint(
                                    kotlinReference = FqName(kotlinReference),
                                    swiftReference = when (buildModel.flatMap(IosApplicationBuildModel::usesObjectiveCInterop).getOrElse(false)) {
                                        true -> swiftReference
                                        // @ObjCName(swiftName = "...") still renames Swift declarations in Swift export
                                        // Reference: https://kotlinlang.org/docs/native-swift-export-migration-guide.html#:~:text=@ObjCName(swiftName%20=%20%22...%22)%20still%20renames%20them
                                        else -> "$packageFqName.${swiftReference.split(".").last()}"
                                    },
                                    specifiesApplicationName = specifiesApplicationName,
                                    fromExternalDependency = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal abstract class GenerateEmptyXcodeProjectTask : DefaultTask() {

    @get:ServiceReference("iosApplicationEntryPoint")
    abstract val entryPointService: Property<IosApplicationEntryPointService>

    @get:Input
    abstract val buildModel: Property<IosApplicationBuildModel>

    @get:OutputDirectory
    abstract val xcodeProjectDir: DirectoryProperty

    @get:OutputDirectory
    abstract val xcodeSrcDir: DirectoryProperty

    init {
        onlyIf { xcodeProjectDir.isPresent && xcodeSrcDir.isPresent }
        outputs.upToDateWhen {
            xcodeProjectDir.get().asFile.exists() && xcodeSrcDir.get().asFile.exists()
        }
    }

    @TaskAction
    fun findEntryPoint() {
        val buildModel = buildModel.get()
        val applicationName = buildModel.productName.get()
        val swiftApplicationName = applicationName.pascalCase

        val xcodeProjectDir = xcodeProjectDir.get().asFile
        val xcodeSrcDir = xcodeSrcDir.get().asFile

        val entryPointService = entryPointService.get()

        xcodeProjectDir.mkdir()

        val projectFile = xcodeProjectDir.resolve("project.xcproj")
        val projectFileData = context(buildModel) {
            emptyXcodeProject.jsonRepresentation().toByteArray().toString(Charsets.UTF_8)
        }
        println(projectFileData)
        projectFile.writeText(projectFileData)

        xcodeSrcDir.mkdir()

        val infoPlistFile = xcodeSrcDir.resolve("Info.plist")
        infoPlistFile.writeToPlistFile(Info())

        val mainSwiftFile = xcodeSrcDir.resolve("$applicationName.swift")
        mainSwiftFile.writeText(
            //language=swift
            """
            |import SwiftUI
            |import UIKit
            |import $swiftApplicationName
            |
            |struct ComposeView: UIViewControllerRepresentable {
            |    func makeUIViewController(context: Context) -> some UIViewController {
            |        ${entryPointService.entryPoint.swiftReference}()
            |    }
            |    func updateUIViewController(_ uiViewController: UIViewControllerType, context: Context) {}
            |}
            |struct ContentView: View {
            |    var body: some View {
            |        ComposeView().ignoresSafeArea()
            |    }
            |}
            |
            |@main
            |struct $swiftApplicationName: App {
            |    var body: some Scene {
            |        WindowGroup {
            |            ContentView()
            |        }
            |    }
            |}
            """.trimMargin()
        )
    }
}

private fun Project.registerBuildIosApplicationTask() =
    tasks.register("buildIosApplication", Exec::class.java) { task ->
        task.environment("GRADLEW_PATH", System.getenv("GRADLEW_PATH") ?: task.project.projectDir.absolutePath)
        task.commandLine = listOf("xcodebuild", "build", "CODE_SIGNING_REQUIRED=NO", "CODE_SIGNING_ALLOWED=NO")
    }

context(buildModel: IosApplicationBuildModel)
internal fun XcodeProjectIntegrationExtension.registerXcodeProjectIntegrationTasks(project: Project) {
    val xcodeProjectDir = project.layout.dir(project.provider {
        project.projectDir.resolve("${project.name}.xcodeproj")
    })
    val xcodeSrcDir = project.layout.dir(project.provider {
        project.projectDir.resolve("src/xcode")
    })
    project.gradle.sharedServices.registerIfAbsent("iosApplicationEntryPoint", IosApplicationEntryPointService::class.java)

    val findIosApplicationEntryPointTask = project.tasks.register(
        "findIosApplicationEntryPoint",
        FindIosApplicationEntryPointTask::class.java
    ) { task ->
        task.buildModel.value(buildModel)
        task.referencedEntryPoint.value(entryPoint)
        project.iosCompileTasks.forEach { compileTask ->
            task.dependsOn(compileTask)
            task.compiledKlibs.from += compileTask.flatMap(KotlinNativeCompile::klibOutput)
        }
        task.xcodeProjectDir.value(xcodeProjectDir)
    }

    val generateEmptyXcodeProject = project.tasks.register(
        "generateEmptyXcodeProject",
        GenerateEmptyXcodeProjectTask::class.java
    ) { task ->
        task.dependsOn(findIosApplicationEntryPointTask)
        task.buildModel.value(buildModel)
        task.xcodeProjectDir.value(xcodeProjectDir)
        task.xcodeSrcDir.value(xcodeSrcDir)
    }

    val buildIosApplication = project.registerBuildIosApplicationTask()
    buildIosApplication.dependsOn(generateEmptyXcodeProject)

    project.tasks.matching { it.name == "build" }.configureEach { task ->
        task.dependsOn(buildIosApplication)
    }
}