import org.jetbrains.kotlin.gradle.declarative.xcode.plist.Info
import org.jetbrains.kotlin.gradle.declarative.xcode.plist.Plist
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class PlistSerializationTest {

    @Test
    fun encodingTest() {
        val info = Info()
        //language=xml
        val expected = """
            |<dict>
            |    <key>CFBundleDevelopmentRegion</key>
            |    <string>$(DEVELOPMENT_LANGUAGE)</string>
            |    <key>CFBundleExecutable</key>
            |    <string>$(EXECUTABLE_NAME)</string>
            |    <key>CFBundleIdentifier</key>
            |    <string>$(PRODUCT_BUNDLE_IDENTIFIER)</string>
            |    <key>CFBundleInfoDictionaryVersion</key>
            |    <string>6.0</string>
            |    <key>CFBundleName</key>
            |    <string>$(PRODUCT_NAME)</string>
            |    <key>CFBundlePackageType</key>
            |    <string>APPL</string>
            |    <key>CFBundleShortVersionString</key>
            |    <string>$(MARKETING_VERSION)</string>
            |    <key>CFBundleVersion</key>
            |    <string>$(CURRENT_PROJECT_VERSION)</string>
            |    <key>UILaunchScreen</key>
            |    <dict/>
            |    <key>UIApplicationSupportsIndirectInputEvents</key>
            |    <true/>
            |    <key>UISupportedInterfaceOrientations</key>
            |    <array>
            |        <string>UIInterfaceOrientationPortrait</string>
            |        <string>UIInterfaceOrientationLandscapeLeft</string>
            |        <string>UIInterfaceOrientationLandscapeRight</string>
            |    </array>
            |    <key>UISupportedInterfaceOrientations~ipad</key>
            |    <array>
            |        <string>UIInterfaceOrientationPortrait</string>
            |        <string>UIInterfaceOrientationPortraitUpsideDown</string>
            |        <string>UIInterfaceOrientationLandscapeLeft</string>
            |        <string>UIInterfaceOrientationLandscapeRight</string>
            |    </array>
            |    <key>CADisableMinimumFrameDurationOnPhone</key>
            |    <true/>
            |</dict>
        """.trimMargin()
        val actual = Plist.encodeToString(Info.serializer(), info)
        assertEquals(expected, actual)
    }

    @Test
    fun decodingTest() {
        //language=xml
        val data = """
            |<dict>
            |    <key>CFBundleDevelopmentRegion</key>
            |    <string>$(DEVELOPMENT_LANGUAGE)</string>
            |    <key>CFBundleExecutable</key>
            |    <string>$(EXECUTABLE_NAME)</string>
            |    <key>CFBundleIdentifier</key>
            |    <string>$(PRODUCT_BUNDLE_IDENTIFIER)</string>
            |    <key>CFBundleInfoDictionaryVersion</key>
            |    <string>6.0</string>
            |    <key>CFBundleName</key>
            |    <string>$(PRODUCT_NAME)</string>
            |    <key>CFBundlePackageType</key>
            |    <string>APPL</string>
            |    <key>CFBundleShortVersionString</key>
            |    <string>$(MARKETING_VERSION)</string>
            |    <key>CFBundleVersion</key>
            |    <string>$(CURRENT_PROJECT_VERSION)</string>
            |    <key>UILaunchScreen</key>
            |    <dict/>
            |    <key>UIApplicationSupportsIndirectInputEvents</key>
            |    <true/>
            |    <key>UISupportedInterfaceOrientations</key>
            |    <array>
            |        <string>UIInterfaceOrientationPortrait</string>
            |        <string>UIInterfaceOrientationLandscapeLeft</string>
            |        <string>UIInterfaceOrientationLandscapeRight</string>
            |    </array>
            |    <key>UISupportedInterfaceOrientations~ipad</key>
            |    <array>
            |        <string>UIInterfaceOrientationPortrait</string>
            |        <string>UIInterfaceOrientationPortraitUpsideDown</string>
            |        <string>UIInterfaceOrientationLandscapeLeft</string>
            |        <string>UIInterfaceOrientationLandscapeRight</string>
            |    </array>
            |    <key>CADisableMinimumFrameDurationOnPhone</key>
            |    <true/>
            |</dict>
        """.trimMargin()
        val expected = Info()
        val actual = Plist.decodeFromString(Info.serializer(), data)
        assertEquals(expected, actual)
    }
}