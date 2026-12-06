package org.jetbrains.kotlin.gradle.declarative.xcode.plist

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationStrategy
import kotlinx.serialization.StringFormat
import kotlinx.serialization.modules.EmptySerializersModule
import kotlinx.serialization.modules.SerializersModule

@Serializable
internal sealed interface PlistValue

@Serializable
internal sealed interface PlistPrimitiveValue : PlistValue

@Serializable
@JvmInline
internal value class PlistBoolean(val value: Boolean): PlistPrimitiveValue

@Serializable
@JvmInline
internal value class PlistString(val value: String): PlistPrimitiveValue

@Serializable
@JvmInline
internal value class PlistArray(val value: List<PlistValue> = emptyList()): PlistValue, List<PlistValue> by value

@Serializable
@JvmInline
internal value class PlistDictionary(val value: Map<String, PlistValue> = emptyMap()): PlistValue, Map<String, PlistValue> by value

internal sealed class Plist(override val serializersModule: SerializersModule) : StringFormat {
    override fun <T> decodeFromString(
        deserializer: DeserializationStrategy<T>,
        string: String
    ): T = decodeFromPlistValue(deserializer, string.lineSequence().toPlistValue())

    override fun <T> encodeToString(
        serializer: SerializationStrategy<T>,
        value: T
    ): String = encodeToPlistValue(serializer, value).toXmlString().joinToString("\n")

    companion object Default : Plist(EmptySerializersModule())
}