package org.jetbrains.kotlin.gradle.declarative.projectfeature.compose.utils

import org.gradle.api.Project
import org.gradle.api.Transformer
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ValueSource
import org.gradle.api.provider.ValueSourceParameters
import org.gradle.api.specs.Spec
import java.util.function.BiFunction
import kotlin.reflect.KClass

private abstract class SupplierBackedSource<T : Any> : ValueSource<T, SupplierBackedSource.Parameters<T>> {
    interface Parameters<T : Any> : ValueSourceParameters {
        val supplier: Property<() -> T?>
    }

    override fun obtain(): T? {
        return parameters.supplier.orNull?.invoke()
    }
}

private fun <T : Any> Project.changing(supplier: () -> T?): Provider<T> {
    @Suppress("UNCHECKED_CAST")
    val sourceClass = SupplierBackedSource::class as KClass<SupplierBackedSource<T>>
    return providers.of(sourceClass.java) { source ->
        source.parameters {
            it.supplier.set(supplier)
        }
    }
}

internal inline fun <reified T : Any> Project.propertyFromNullableVar(
    displayName: String,
    crossinline getter: () -> T?,
    crossinline setter: (T?) -> Unit
): Property<T> = object : Property<T> {
    private val convention: Property<T> = objects.property(T::class.java)
    private var provider: Provider<out T>? = null

    private val delegate: Provider<T> =
        changing { checkFinalizeOnRead(); provider }.flatMap { it }
            .orElse(changing { checkFinalizeOnRead(); getter() })
            .orElse(convention)

    private var isFinalized: Boolean = false
    private var finalizeOnRead: Boolean = false

    private fun assertCanMutate() =
        require(!isFinalized) { "The value for $displayName is final and cannot be changed any further." }

    private fun checkFinalizeOnRead() = if (finalizeOnRead && !isFinalized) finalizeValue() else Unit

    override fun set(value: T?) {
        assertCanMutate()
        setter(value)
        provider = null
    }

    override fun set(provider: Provider<out T>) {
        assertCanMutate()
        setter(null)
        this.provider = provider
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
        convention.set(value)
        return this
    }

    override fun convention(provider: Provider<out T>): Property<T> {
        assertCanMutate()
        convention.set(provider)
        return this
    }

    override fun unsetConvention(): Property<T> {
        assertCanMutate()
        convention.unset()
        return this
    }

    override fun finalizeValue() {
        isFinalized = true
    }

    override fun get(): T = delegate.get()

    override fun getOrNull(): T? = delegate.orNull

    override fun getOrElse(defaultValue: T): T = delegate.getOrElse(defaultValue)

    override fun <S : Any> map(transformer: Transformer<out S?, in T>): Provider<S> = delegate.map(transformer)

    @Suppress("UnstableApiUsage")
    override fun filter(spec: Spec<in T>): Provider<T> = delegate.filter(spec)

    override fun <S : Any> flatMap(transformer: Transformer<out Provider<out S>?, in T>): Provider<S> =
        delegate.flatMap(transformer)

    override fun isPresent(): Boolean = delegate.isPresent

    override fun orElse(value: T): Provider<T> = delegate.orElse(value)

    override fun orElse(provider: Provider<out T>): Provider<T> = delegate.orElse(provider)

    override fun <U : Any, R : Any> zip(right: Provider<U>, combiner: BiFunction<in T, in U, out R?>): Provider<R> =
        delegate.zip(right, combiner)


    override fun finalizeValueOnRead() {
        finalizeOnRead = true
    }

    override fun disallowChanges() {
        isFinalized = true
    }

    // Unsafe reads are allowed
    override fun disallowUnsafeRead() = Unit
}

internal inline fun <reified T : Any> Project.propertyFromVar(
    displayName: String,
    crossinline getter: () -> T,
    crossinline setter: Project.(T) -> Unit
): Property<T> = propertyFromNullableVar(displayName, getter) { it?.let { setter(it) } ?: Unit }