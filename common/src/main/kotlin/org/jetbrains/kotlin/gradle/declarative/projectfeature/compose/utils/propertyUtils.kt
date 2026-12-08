package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose.utils

import org.gradle.api.Project
import org.gradle.api.Transformer
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.specs.Spec
import java.util.function.BiFunction

internal inline fun <T : Any> Project.propertyFromNullableVar(
    displayName: String,
    crossinline getter: () -> T?,
    crossinline setter: (T?) -> Unit
): Property<T> = object : Property<T> {
    // Convention
    private var defaultValue: T? = getter()

    private var defaultDelegate: Provider<out T>? = null

    private inline val default: T? get() = defaultDelegate?.orNull ?: defaultValue

    private inline val defaultProvider: Provider<T> get() =
        defaultDelegate?.map { it } ?: provider { defaultValue }

    // Value
    private inline var actualValue: T?
        get() = getter()
        set(value) = setter(value)

    private var actualDelegate: Provider<out T>? = null

    private inline val actual: T? get() = actualDelegate?.orNull ?: actualValue

    private inline val actualProvider: Provider<T> get() =
        actualDelegate?.map { it } ?: provider { actualValue }

    private var isFinalized: Boolean = false
    private var finalizeOnRead: Boolean = false

    private fun assertCanMutate() =
        require(!isFinalized) { "The value for $displayName is final and cannot be changed any further." }

    override fun set(value: T?) {
        assertCanMutate()
        actualValue = value
        actualDelegate = null
    }

    override fun set(provider: Provider<out T>) {
        assertCanMutate()
        actualValue = null
        actualDelegate = provider
    }

    override fun value(value: T?): Property<T> {
        set(value)
        return this
    }

    override fun value(provider: Provider<out T>): Property<T> {
        set(provider)
        return this
    }

    override fun unset(): Property<T> {
        set(null)
        return this
    }

    override fun convention(value: T?): Property<T> {
        assertCanMutate()
        defaultValue = value
        defaultDelegate = null
        return this
    }

    override fun convention(provider: Provider<out T>): Property<T> {
        assertCanMutate()
        defaultValue = null
        defaultDelegate = provider
        return this
    }

    override fun unsetConvention(): Property<T> {
        assertCanMutate()
        defaultValue = null
        defaultDelegate = null
        return this
    }

    override fun finalizeValue() {
        isFinalized = true
    }

    override fun get(): T = orNull ?: throw IllegalStateException("Cannot query the value of $displayName because it has no value available.")

    override fun getOrNull(): T? {
        if (finalizeOnRead && !isFinalized) finalizeValue()
        return actual ?: default
    }

    override fun getOrElse(defaultValue: T): T = orNull ?: defaultValue

    override fun <S : Any> map(transformer: Transformer<out S?, in T>): Provider<S> = provider {
        orNull?.let(transformer::transform)
    }

    @Suppress("UnstableApiUsage")
    override fun filter(spec: Spec<in T>): Provider<T> = provider {
        orNull?.takeIf { spec.isSatisfiedBy(it) }
    }

    override fun <S : Any> flatMap(transformer: Transformer<out Provider<out S>?, in T>): Provider<S> =
        orNull?.let(transformer::transform)?.map { it } ?: provider { null }

    override fun isPresent(): Boolean = orNull != null

    override fun orElse(value: T): Provider<T> = actualProvider.orElse(defaultProvider).orElse(value)

    override fun orElse(provider: Provider<out T>): Provider<T> = actualProvider.orElse(defaultProvider).orElse(provider)

    override fun <U : Any, R : Any> zip(right: Provider<U>, combiner: BiFunction<in T, in U, out R?>): Provider<R> =
        actualProvider.orElse(defaultProvider).zip(right, combiner)


    override fun finalizeValueOnRead() {
        finalizeOnRead = true
    }

    override fun disallowChanges() {
        isFinalized = true
    }

    // Unsafe reads are ignored
    override fun disallowUnsafeRead() = Unit
}

internal inline fun <T : Any> Project.propertyFromVar(
    displayName: String,
    crossinline getter: () -> T,
    crossinline setter: Project.(T) -> Unit
): Property<T> = propertyFromNullableVar(displayName, getter) { it?.let { setter(it) } ?: Unit }