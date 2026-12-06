package org.jetbrains.kotlin.gradle.declarative.xcode.plist

import kotlinx.serialization.SerializationException
import org.jetbrains.kotlin.gradle.declarative.xcode.plist.XmlParsingResult.Companion.asResult
import org.jetbrains.kotlin.utils.addToStdlib.nextOrNull
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

internal fun Sequence<String>.toPlistValue(): PlistValue = context(iterator()) {
    val result = nextLine { it.parseValue() } ?: XmlParsingResult.Failure
    return result.value ?: throw SerializationException("Unable to parse a value from the input sequence!")
}

internal fun PlistValue.toXmlString(): Sequence<String> = when (this) {
    is PlistBoolean -> sequenceOf("<$value/>")
    is PlistString -> sequenceOf("<string>$value</string>")
    is PlistArray -> when {
        value.isEmpty() -> sequenceOf("<array/>")
        else -> sequence {
            yield("<array>")
            value.forEach { value ->
                value.toXmlString().forEach {
                    yield("    $it")
                }
            }
            yield("</array>")
        }
    }
    is PlistDictionary -> when {
        value.isEmpty() -> sequenceOf("<dict/>")
        else -> sequence {
            yield("<dict>")
            value.forEach { (key, value) ->
                yield("    <key>$key</key>")
                value.toXmlString().forEach {
                    yield("    $it")
                }
            }
            yield("</dict>")
        }
    }
}

private interface XmlParsingResult {
    val value: PlistValue?
    infix fun or(other: XmlParsingResult): XmlParsingResult

    data class Success(override val value: PlistValue) : XmlParsingResult {
        override fun or(other: XmlParsingResult): XmlParsingResult = this
    }
    data object Failure : XmlParsingResult {
        override val value: PlistValue? = null
        override fun or(other: XmlParsingResult): XmlParsingResult = other
    }

    companion object {
        fun PlistValue.asResult(): XmlParsingResult = Success(this).apply { println(this@asResult) }

        @JvmName("asResultFromNullable")
        fun PlistValue?.asResult(): XmlParsingResult = this?.asResult() ?: Failure

        inline fun <R> XmlParsingResult.fold(ifSuccess: (PlistValue) -> R, ifFailure: () -> R): R =
            when (val value = value) {
                null -> ifFailure()
                else -> ifSuccess(value)
            }
    }
}

context(lines: Iterator<String>)
private fun String.parseValue(): XmlParsingResult =
    parseSingleMarkerValue() or parseDoubleMarkerValue() or run {
        when (this) {
            "<array>" -> parseArrayValue()
            "<dict>" -> parseDictionaryValue()
            else -> XmlParsingResult.Failure
        }
    }

private fun String.parseSingleMarkerValue(): XmlParsingResult =
    when (this) {
        "<true/>" -> PlistBoolean(true)
        "<false/>" -> PlistBoolean(false)
        "<array/>" -> PlistArray()
        "<dict/>" -> PlistDictionary()
        else -> null
    }.asResult()

private fun String.parseDoubleMarkerValue(): XmlParsingResult =
    when (val parsed = removeSurrounding("<string>", "</string>")) {
        this -> null
        else -> PlistString(parsed)
    }.asResult()

context(lines: Iterator<String>)
private fun parseArrayValue(): XmlParsingResult {
    val elements = mutableListOf<PlistValue>()
    while (lines.hasNext()) {
        val value = nextLine {
            if (it == "</array>") break
            it.parseValue()
        }?.value ?: return XmlParsingResult.Failure
        elements += value
    }
    return PlistArray(elements).asResult()
}

context(lines: Iterator<String>)
private fun parseDictionaryValue(): XmlParsingResult {
    val entries = mutableMapOf<String, PlistValue>()
    while (lines.hasNext()) {
        val key = nextLine {
            if (it == "</dict>") break
            when (val parsed = it.removeSurrounding("<key>", "</key>")) {
                it -> null
                else -> parsed
            }
        } ?: return XmlParsingResult.Failure
        val value = nextLine { it.parseValue() }?.value ?: return XmlParsingResult.Failure
        entries[key] = value
    }
    return PlistDictionary(entries).asResult()
}

@OptIn(ExperimentalContracts::class)
context(lines: Iterator<String>)
private inline fun <R> nextLine(action: context(Iterator<String>) (line: String) -> R): R? {
    contract { callsInPlace(action, InvocationKind.AT_MOST_ONCE) }
    return lines.nextOrNull()?.trimIndent()?.let { action(it) }
}