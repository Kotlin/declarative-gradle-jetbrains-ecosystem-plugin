package org.jetbrains.kotlin.gradle.declarative.xcode.plist

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import java.io.File

@Serializable
internal data class Info(
    @SerialName("CFBundleDevelopmentRegion")
    val developmentLanguage: String = "$(DEVELOPMENT_LANGUAGE)",

    @SerialName("CFBundleExecutable")
    val executable: String = "$(EXECUTABLE_NAME)",

    @SerialName("CFBundleIdentifier")
    val identifier: String = "$(PRODUCT_BUNDLE_IDENTIFIER)",

    @SerialName("CFBundleInfoDictionaryVersion")
    val infoDictionaryVersion: String = "6.0",

    @SerialName("CFBundleName")
    val name: String = "$(PRODUCT_NAME)",

    @SerialName("CFBundlePackageType")
    val packageType: String = "APPL",

    @SerialName("CFBundleShortVersionString")
    val shortVersion: String = "$(MARKETING_VERSION)",

    @SerialName("CFBundleVersion")
    val version: String = "$(CURRENT_PROJECT_VERSION)",

    @SerialName("UILaunchScreen")
    val launchScreen: Map<String, String> = emptyMap(),

    @SerialName("UIApplicationSupportsIndirectInputEvents")
    val supportsIndirectInputEvents: Boolean = true,

    @SerialName("UISupportedInterfaceOrientations")
    val supportedInterfaceOrientations: List<String> = listOf(
        "UIInterfaceOrientationPortrait",
        "UIInterfaceOrientationLandscapeLeft",
        "UIInterfaceOrientationLandscapeRight",
    ),

    @SerialName("UISupportedInterfaceOrientations~ipad")
    val supportedInterfaceOrientationsIpad: List<String> = listOf(
        "UIInterfaceOrientationPortrait",
        "UIInterfaceOrientationPortraitUpsideDown",
        "UIInterfaceOrientationLandscapeLeft",
        "UIInterfaceOrientationLandscapeRight",
    ),

    @SerialName("CADisableMinimumFrameDurationOnPhone")
    val disableMinimumFrameDurationOnPhone: Boolean = true
)

internal inline fun <reified T> File.readFromPlistFile(): T {
    // Drop XML version marker, and Plist version markers
    val value = readLines(Charsets.UTF_8).drop(2).dropLast(1).asSequence().toPlistValue()
    return decodeFromPlistValue(Plist.serializersModule.serializer(), value)
}

internal inline fun <reified T> File.writeToPlistFile(info: T) {
    val value = encodeToPlistValue(Plist.serializersModule.serializer(), info)
    val plistXml = sequence {
        yield("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
        yield("<plist version=\"1.0\">")
        value.toXmlString().forEach { line ->
            yield("    $line")
        }
        yield("</plist>")
    }.joinToString("\n")
    writeText(plistXml)
}