package org.jetbrains.kotlin.gradle.declarative.xcode.plist

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.encoding.AbstractEncoder
import kotlinx.serialization.encoding.CompositeEncoder
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule

internal fun <T> encodeToPlistValue(serializer: SerializationStrategy<T>, value: T): PlistValue =
    PlistValueEncoder().apply { encodeSerializableValue(serializer, value) }.currentValue

@OptIn(ExperimentalSerializationApi::class)
private abstract class PlistEncoder<V : PlistValue>(val delegate: PlistDelegatingEncoder<*>? = null) : AbstractEncoder() {
    override val serializersModule: SerializersModule = EmptySerializersModule()

    abstract val currentValue: V

    override fun endStructure(descriptor: SerialDescriptor) = delegate?.propagateEncodedValue(currentValue) ?: Unit
}

private class PlistValueEncoder : PlistDelegatingEncoder<PlistValue>() {
    override lateinit var currentValue: PlistValue
        private set

    override fun propagateEncodedValue(childValue: PlistValue) {
        require(!::currentValue.isInitialized) { "The value was already encoded!" }
        currentValue = childValue
    }
}

private abstract class PlistDelegatingEncoder<V : PlistValue>(delegate: PlistDelegatingEncoder<*>? = null) : PlistEncoder<V>(delegate) {

    // Used for propagating encoded values from child encoders
    abstract fun propagateEncodedValue(childValue: PlistValue)

    override fun beginStructure(descriptor: SerialDescriptor): CompositeEncoder {
        return when (descriptor.kind) {
            StructureKind.LIST -> PlistArrayEncoder(this)
            StructureKind.MAP -> PlistMapEncoder(this)
            StructureKind.CLASS, StructureKind.OBJECT -> PlistClassEncoder(descriptor, this)
            else -> throw SerializationException("Unsupported structure descriptor kind ${descriptor.kind}")
        }
    }


    override fun <T> encodeSerializableValue(serializer: SerializationStrategy<T>, value: T) =
        when (serializer.descriptor.kind) {
            // Base case: boolean/string serialization
            is PrimitiveKind -> PlistPrimitiveEncoder(this).run {
                serializer.serialize(this, value)
            }
            // Inductive case: array/dictionary serialization
            else -> super.encodeSerializableValue(serializer, value)
        }

    override fun encodeValue(value: Any) = PlistPrimitiveEncoder(this).run {
        encodeValue(value)
    }
}

private class PlistPrimitiveEncoder(delegate: PlistDelegatingEncoder<*>? = null) : PlistEncoder<PlistPrimitiveValue>(delegate) {

    override lateinit var currentValue: PlistPrimitiveValue
        private set

    override fun encodeEnum(enumDescriptor: SerialDescriptor, index: Int) =
        encodeValue(enumDescriptor.getElementName(index))

    override fun encodeValue(value: Any) {
        require(!::currentValue.isInitialized) { "The primitive value was already encoded!" }
        currentValue = if (value is Boolean) PlistBoolean(value) else PlistString(value.toString())
        delegate?.propagateEncodedValue(currentValue)
    }

    override fun beginStructure(descriptor: SerialDescriptor): CompositeEncoder =
        throw SerializationException("PlistPrimitiveEncoder does not support structure encoding.")
}

private class PlistArrayEncoder(delegate: PlistDelegatingEncoder<*>? = null) : PlistDelegatingEncoder<PlistArray>(delegate) {

    private val elements = mutableListOf<PlistValue>()

    override val currentValue: PlistArray = PlistArray(elements)

    override fun propagateEncodedValue(childValue: PlistValue) {
        elements += childValue
    }
}

private abstract class PlistDictionaryEncoder(delegate: PlistDelegatingEncoder<*>? = null) : PlistDelegatingEncoder<PlistDictionary>(delegate) {
    protected val entries = mutableMapOf<String, PlistValue>()
    override val currentValue: PlistDictionary = PlistDictionary(entries)
}

private class PlistMapEncoder(delegate: PlistDelegatingEncoder<*>? = null) : PlistDictionaryEncoder(delegate) {

    private var currentKey: String? = null

    override fun propagateEncodedValue(childValue: PlistValue) =
        when (val key = currentKey) {
            null -> {
                require(childValue is PlistString) { "Key must be encoded as a PlistString, got ${childValue::class.simpleName}." }
                currentKey = childValue.value
            }
            else -> {
                entries[key] = childValue
                currentKey = null
            }
        }
}

private class PlistClassEncoder(val descriptor: SerialDescriptor, delegate: PlistDelegatingEncoder<*>? = null) : PlistDictionaryEncoder(delegate) {
    private var currentIndex: Int = 0

    override fun propagateEncodedValue(childValue: PlistValue) {
        entries[descriptor.getElementName(currentIndex++)] = childValue
    }
}