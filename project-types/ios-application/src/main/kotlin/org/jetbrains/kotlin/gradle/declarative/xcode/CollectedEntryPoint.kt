package org.jetbrains.kotlin.gradle.declarative.xcode

import org.jetbrains.kotlin.name.FqName
import kotlin.comparisons.compareBy

// Represents the collected entry points that are applicable to this application,
// i.e., the application name matches to this application, or it is empty (applicable to all applications)
internal data class CollectedEntryPoint(
    val kotlinReference: FqName,
    val swiftReference: String,
    val specifiesApplicationName: Boolean,
    val fromExternalDependency: Boolean,
)

// Entry points can be prioritized over each other, given these following rules (in the listed order of priority):
// Rule #1: Entry points that do not match the requested reference (if exists) are filtered out
// Rule #2: Entry points that specify the target application name are prioritized over those that do not
// Rule #3: Entry points that are extracted from the current project sources are prioritized over those from external dependencies
internal fun Iterable<CollectedEntryPoint>.mostRelevantEntryPoint(
    referencedEntryPoint: FqName? = null
): CollectedEntryPoint? =
    sequence {
        // Rule #1
        when (referencedEntryPoint) {
            null -> yieldAll(this@mostRelevantEntryPoint)
            else -> yieldAll(asSequence().filter { referencedEntryPoint == it.kotlinReference })
        }
    }.sortedWith(
        compareBy(
            // Rule #2
            { entryPoint -> entryPoint.specifiesApplicationName },
            // Rule #3
            { entryPoint -> !entryPoint.fromExternalDependency })
    ).firstOrNull()