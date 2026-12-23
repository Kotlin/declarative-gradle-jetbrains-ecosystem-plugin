package org.jetbrains.kotlin.gradle.declarative.testDsl

import org.gradle.api.logging.Logging
import org.gradle.tooling.internal.consumer.ConnectorServices
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.extension.AfterTestExecutionCallback
import org.junit.jupiter.api.extension.RegisterExtension
import org.junit.jupiter.api.io.TempDir
import org.slf4j.Logger
import java.nio.file.Path

/**
 * Base class for all plugin integration tests.
 */
@Tag("JUnit5")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
abstract class BaseTest {
    open val defaultBuildOptions = BuildOptions()

    @TempDir
    lateinit var workingDir: Path

    val logger: Logger = Logging.getLogger(this::class.java)

    @RegisterExtension
    private val afterTestExecutionCallback = AfterTestExecutionCallback { context ->
        logger.debug("Test ${context.displayName} completed. Terminating Gradle daemon...")
        ConnectorServices.reset()
    }
}
