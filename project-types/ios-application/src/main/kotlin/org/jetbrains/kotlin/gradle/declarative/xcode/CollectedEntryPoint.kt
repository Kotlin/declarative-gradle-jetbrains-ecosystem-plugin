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
// Rule #1: Entry points that match the requested reference (if exists) are prioritized over those that do not
// Rule #2: Entry points that specify the target application name are prioritized over those that do not
// Rule #3: Entry points that are extracted from the current project sources are prioritized over those from external dependencies
internal fun Iterable<CollectedEntryPoint>.mostRelevantEntryPoint(referencedEntryPoint: FqName? = null): CollectedEntryPoint? {
    val defaultSelectors = arrayOf<(CollectedEntryPoint) -> Boolean>(
        // Rule #2
        { entryPoint -> entryPoint.specifiesApplicationName },
        // Rule #3
        { entryPoint -> !entryPoint.fromExternalDependency }
    )
    val comparator = when (referencedEntryPoint) {
        null -> compareBy(*defaultSelectors)
        else -> compareBy(
            // Rule #1
            { entryPoint -> referencedEntryPoint == entryPoint.kotlinReference },
            *defaultSelectors
        )
    }
    return sortedWith(comparator).firstOrNull()
}