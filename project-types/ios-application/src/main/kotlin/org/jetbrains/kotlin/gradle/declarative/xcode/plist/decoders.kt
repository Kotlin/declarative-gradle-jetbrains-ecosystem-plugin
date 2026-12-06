package org.jetbrains.kotlin.gradle.declarative.xcode.plist

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.StructureKind
import kotlinx.serialization.encoding.CompositeDecoder
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule
import org.jetbrains.kotlin.utils.addToStdlib.nextOrNull
import kotlin.collections.getOrNull

internal fun <T> decodeFromPlistValue(deserializer: DeserializationStrategy<T>, value: PlistValue): T =
    PlistValueDecoder(value).run { deserializer.deserialize(this) }

@OptIn(ExperimentalSerializationApi::class)
private abstract class PlistDecoder : Decoder, CompositeDecoder {
    override val serializersModule: SerializersModule = EmptySerializersModule()

    protected abstract val value: PlistValue

    abstract fun currentValueFor(descriptor: SerialDescriptor): PlistValue

    protected inline fun <reified V : PlistValue> PlistValue.safeValue(): V =
        this as? V ?: throw SerializationException("Cannot cast $value to ${V::class.simpleName}!")

    override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder =
        when (descriptor.kind) {
            StructureKind.LIST -> PlistArrayDecoder(currentValueFor(descriptor).safeValue())
            StructureKind.MAP -> PlistMapDecoder(currentValueFor(descriptor).safeValue())
            StructureKind.CLASS, StructureKind.OBJECT -> PlistClassDecoder(descriptor, currentValueFor(descriptor).safeValue())
            else -> throw SerializationException("Unsupported structure descriptor kind ${descriptor.kind}")
        }

    override fun endStructure(descriptor: SerialDescriptor) = Unit

    @ExperimentalSerializationApi
    override fun decodeNotNullMark(): Boolean = true

    @ExperimentalSerializationApi
    override fun decodeNull(): Nothing? = throw SerializationException("'null' decoding is not supported!")

    override fun decodeBoolean(): Boolean = throw SerializationException("Direct boolean decoding is not supported!")

    override fun decodeByte(): Byte = throw SerializationException("Direct byte decoding is not supported!")

    override fun decodeShort(): Short = throw SerializationException("Direct short decoding is not supported!")

    override fun decodeChar(): Char = throw SerializationException("Direct char decoding is not supported!")

    override fun decodeInt(): Int = throw SerializationException("Direct int decoding is not supported!")

    override fun decodeLong(): Long = throw SerializationException("Direct long decoding is not supported!")

    override fun decodeFloat(): Float = throw SerializationException("Direct float decoding is not supported!")

    override fun decodeDouble(): Double = throw SerializationException("Direct double decoding is not supported!")

    override fun decodeString(): String = throw SerializationException("Direct string decoding is not supported!")

    override fun <T> decodeSerializableValue(deserializer: DeserializationStrategy<T>): T {
        val descriptor = deserializer.descriptor
        return when (descriptor.kind) {
            // Base case: boolean/string serialization
            PrimitiveKind.BOOLEAN -> PlistBooleanDecoder(currentValueFor(descriptor).safeValue()).run {
                deserializer.deserialize(this)
            }
            is PrimitiveKind -> PlistStringDecoder(currentValueFor(descriptor).safeValue()).run {
                deserializer.deserialize(this)
            }
            // Inductive case: array/dictionary serialization
            else -> deserializer.deserialize(this)
        }
    }

    override fun decodeBooleanElement(descriptor: SerialDescriptor, index: Int): Boolean =
        PlistBooleanDecoder(currentValueFor(descriptor).safeValue()).run { decodeBoolean() }

    override fun decodeByteElement(descriptor: SerialDescriptor, index: Int): Byte =
        PlistStringDecoder(currentValueFor(descriptor).safeValue()).run { decodeByte() }

    override fun decodeShortElement(descriptor: SerialDescriptor, index: Int): Short =
        PlistStringDecoder(currentValueFor(descriptor).safeValue()).run { decodeShort() }

    override fun decodeIntElement(descriptor: SerialDescriptor, index: Int): Int =
        PlistStringDecoder(currentValueFor(descriptor).safeValue()).run { decodeInt() }

    override fun decodeLongElement(descriptor: SerialDescriptor, index: Int): Long =
        PlistStringDecoder(currentValueFor(descriptor).safeValue()).run { decodeLong() }

    override fun decodeFloatElement(descriptor: SerialDescriptor, index: Int): Float =
        PlistStringDecoder(currentValueFor(descriptor).safeValue()).run { decodeFloat() }

    override fun decodeDoubleElement(descriptor: SerialDescriptor, index: Int): Double =
        PlistStringDecoder(currentValueFor(descriptor).safeValue()).run { decodeDouble() }

    override fun decodeCharElement(descriptor: SerialDescriptor, index: Int): Char =
        PlistStringDecoder(currentValueFor(descriptor).safeValue()).run { decodeChar() }

    override fun decodeStringElement(descriptor: SerialDescriptor, index: Int): String =
        PlistStringDecoder(currentValueFor(descriptor).safeValue()).run { decodeString() }

    override fun decodeInlineElement(
        descriptor: SerialDescriptor,
        index: Int
    ): Decoder {
        TODO("Not yet implemented")
    }

    override fun <T> decodeSerializableElement(
        descriptor: SerialDescriptor,
        index: Int,
        deserializer: DeserializationStrategy<T>,
        previousValue: T?
    ): T = decodeSerializableValue(deserializer)

    @ExperimentalSerializationApi
    override fun <T : Any> decodeNullableSerializableElement(
        descriptor: SerialDescriptor,
        index: Int,
        deserializer: DeserializationStrategy<T?>,
        previousValue: T?
    ): T? = throw SerializationException("'null' decoding is not supported!")

    override fun decodeEnum(enumDescriptor: SerialDescriptor): Int =
        PlistStringDecoder(currentValueFor(enumDescriptor).safeValue()).run { decodeEnum(enumDescriptor) }

    override fun decodeInline(descriptor: SerialDescriptor): Decoder =
        when (descriptor.kind) {
            PrimitiveKind.BOOLEAN -> PlistBooleanDecoder(currentValueFor(descriptor).safeValue())
            is PrimitiveKind -> PlistStringDecoder(currentValueFor(descriptor).safeValue())
            StructureKind.LIST -> PlistArrayDecoder(currentValueFor(descriptor).safeValue())
            StructureKind.MAP -> PlistMapDecoder(currentValueFor(descriptor).safeValue())
            StructureKind.CLASS, StructureKind.OBJECT -> PlistClassDecoder(descriptor, currentValueFor(descriptor).safeValue())
            else -> throw SerializationException("Unsupported descriptor kind ${descriptor.kind}")
        }
}

private class PlistValueDecoder(override val value: PlistValue) : PlistDecoder() {
    override fun currentValueFor(descriptor: SerialDescriptor): PlistValue = value

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int = CompositeDecoder.DECODE_DONE
}

private abstract class PlistPrimitiveDecoder<V : PlistPrimitiveValue> : PlistDecoder() {
    abstract override val value: V

    override fun currentValueFor(descriptor: SerialDescriptor): PlistValue = value

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int = 0

    override fun beginStructure(descriptor: SerialDescriptor): CompositeDecoder =
        throw SerializationException("PlistPrimitiveDecoder does not support structure decoding!")
}

private class PlistBooleanDecoder(override val value: PlistBoolean) : PlistPrimitiveDecoder<PlistBoolean>() {
    override fun decodeBoolean(): Boolean = value.value
}

private class PlistStringDecoder(override val value: PlistString) : PlistPrimitiveDecoder<PlistString>() {

    override fun decodeBoolean(): Boolean =
        throw SerializationException("PlistStringDecoder does not support boolean decoding!")

    override fun decodeByte(): Byte =
        value.value.toByteOrNull() ?: throw SerializationException("Unable to decode ${value.value} to a byte!")

    override fun decodeShort(): Short =
        value.value.toShortOrNull() ?: throw SerializationException("Unable to decode ${value.value} to a short!")
    override fun decodeInt(): Int =
        value.value.toIntOrNull() ?: throw SerializationException("Unable to decode ${value.value} to an int!")

    override fun decodeLong(): Long =
        value.value.toLongOrNull() ?: throw SerializationException("Unable to decode ${value.value} to a long!")

    override fun decodeFloat(): Float =
        value.value.toFloatOrNull() ?: throw SerializationException("Unable to decode ${value.value} to a float!")

    override fun decodeDouble(): Double =
        value.value.toDoubleOrNull() ?: throw SerializationException("Unable to decode ${value.value} to a double!")

    override fun decodeChar(): Char =
        value.value.singleOrNull() ?: throw SerializationException("Unable to decode ${value.value} to a char!")

    override fun decodeString(): String = value.value

    override fun decodeEnum(enumDescriptor: SerialDescriptor): Int =
        when (val ordinal = enumDescriptor.getElementIndex(value.value)) {
            CompositeDecoder.UNKNOWN_NAME -> throw SerializationException("${enumDescriptor.serialName} does not contain an element with name ${value.value}!")
            else -> ordinal
        }
}

private class PlistArrayDecoder(override val value: PlistArray) : PlistDecoder() {
    private var currentIndex = -1

    override fun currentValueFor(descriptor: SerialDescriptor): PlistValue =
        value.getOrNull(currentIndex) ?: throw SerializationException("An array element for ${descriptor.serialName} does not exist at ${currentIndex}!")

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int {
        while (currentIndex < value.size - 1) {
            currentIndex++
            return currentIndex
        }
        return CompositeDecoder.DECODE_DONE
    }
}

private class PlistMapDecoder(override val value: PlistDictionary) : PlistDecoder() {
    private val keys = value.keys.toList()
    private val size = keys.size * 2

    private var currentIndex: Int = -1

    override fun currentValueFor(descriptor: SerialDescriptor): PlistValue =
        when (currentIndex % 2 == 0) {
            true -> {
                val key = keys.getOrNull(currentIndex / 2) ?: throw SerializationException("A dictionary key for ${descriptor.serialName} does not exist at $currentIndex!")
                PlistString(key)
            }
            false -> {
                val key = keys.getOrNull(currentIndex / 2 - 1) ?: throw SerializationException("A dictionary key for ${descriptor.serialName} does not exist at $currentIndex when decoding a value!")
                val value = value[key] ?: throw SerializationException("A dictionary value for ${descriptor.serialName} does not exist at $currentIndex for key $key!")
                value
            }
        }

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int {
        while (currentIndex < size - 1) {
            currentIndex++
            return currentIndex
        }
        return CompositeDecoder.DECODE_DONE
    }
}

@ExperimentalSerializationApi
private class PlistClassDecoder(val descriptor: SerialDescriptor, override val value: PlistDictionary) : PlistDecoder() {
    private val entries = value.entries.toList()
    private val entriesIterator = entries.iterator()

    // Sequential decoding
    private val size = value.size
    private var currentIndex: Int? = null // If it is `null`, the decoding is out of order, otherwise it's sequential

    // Out-of-order decoding
    private lateinit var currentElementName: String

    override fun decodeSequentially(): Boolean {
        if (currentIndex == null) currentIndex = 0
        return true
    }

    override fun currentValueFor(descriptor: SerialDescriptor): PlistValue =
        when (val index = currentIndex) {
            size -> throw SerializationException("During sequential encoding, all available elements have been decoded!")
            null -> {
                require(::currentElementName.isInitialized) { "During out-of-order decoding, the current element name must be initialized!" }
                value[currentElementName] ?: throw SerializationException("During out-of-order decoding, a dictionary value for ${descriptor.serialName} does not exist for key $currentElementName!")
            }
            else -> {
                currentIndex = index + 1
                entries.getOrNull(index)?.value ?: throw SerializationException("During sequential decoding, an array element for ${descriptor.serialName} does not exist at $index!")
            }
        }

    override fun decodeElementIndex(descriptor: SerialDescriptor): Int {
        val entry = entriesIterator.nextOrNull() ?: return CompositeDecoder.DECODE_DONE
        val key = entry.key
        val index = descriptor.getElementIndex(key)
        // TODO: coerce default values
        when (index) {
            CompositeDecoder.UNKNOWN_NAME -> throw SerializationException("During out-of-order decoding, found an unknown name $key!")
            else -> currentElementName = key
        }
        return index
    }
}