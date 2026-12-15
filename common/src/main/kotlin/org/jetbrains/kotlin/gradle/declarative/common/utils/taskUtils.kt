package org.jetbrains.kotlin.gradle.declarative.common.utils

import org.gradle.api.Action
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.TaskContainer
import org.gradle.api.tasks.TaskProvider

/**
 * Instantiates a "postponed" task provider for the given task name and task type that allows its configuration BEFORE
 * its registration which happens after the project is evaluated
 *
 * @param project The current project
 * @param taskName The task's name
 * @param skipRegistration A predicate which determines whether to skip the (implicit) eventual registration after
 * the current project is evaluated, e.g. if the user expects the task to be registered at a later point (still) after evaluation
 * @param configureFn The default configuration applied to the task after its registration
 */
public inline fun <reified T : Task> TaskContainer.postponedTaskProvider(
    project: Project,
    taskName: String,
    crossinline skipRegistration: (Project) -> Boolean,
    crossinline configureFn: (T) -> Unit = {}
): TaskProvider<T> =
    object : TaskProvider<T>, Provider<T> by project.changing({ findByName(taskName) as? T }) {
        // Will always contain at most a single task
        private val postponedTaskContainer = withType(T::class.java).matching { it.name == taskName }

        init {
            project.afterEvaluate { project ->
                // Skip if it is already registered
                if (taskName in names) return@afterEvaluate
                // Skip if the skip registration predicate is true
                if (skipRegistration(project)) return@afterEvaluate
                register(taskName, T::class.java) { configureFn(it) }
            }
        }

        override fun configure(action: Action<in T>) {
            postponedTaskContainer.whenTaskAdded(action)
        }

        override fun getName(): String = taskName
    }