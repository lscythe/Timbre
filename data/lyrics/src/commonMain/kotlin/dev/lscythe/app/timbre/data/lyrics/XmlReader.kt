/*
 * Copyright (C) 2026 Lscythe
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.lscythe.app.timbre.data.lyrics

private const val MAX_DEPTH = 64
private const val SUPPLEMENTARY_START = 0x10000
private const val LAST_CODE_POINT = 0x10FFFF
private const val HIGH_SURROGATE_START = 0xD800
private const val LOW_SURROGATE_START = 0xDC00
private const val SURROGATE_BITS = 10
private const val SURROGATE_MASK = 0x3FF
private const val HEX_RADIX = 16
private const val DECIMAL_RADIX = 10

private val Attribute = Regex("""([^\s=/]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
private val Entity = Regex("""&(#x[0-9a-fA-F]{1,6}|#\d{1,7}|\w{1,8});""")
private val NamedEntities =
    mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'")

internal sealed interface XmlNode {
    class Text(val value: String) : XmlNode

    class Element(val name: String, val attributes: Map<String, String>) : XmlNode {
        val children = mutableListOf<XmlNode>()

        val localName
            get() = name.substringAfter(':')
    }
}

internal fun parseXml(source: String): XmlNode.Element? = XmlReader(source).read()

private class XmlReader(private val source: String) {
    private val open = mutableListOf(XmlNode.Element("", emptyMap()))
    private var position = 0

    fun read(): XmlNode.Element? {
        var isWellFormed = true
        while (isWellFormed && position < source.length) {
            isWellFormed =
                when {
                    source[position] != '<' -> readText()
                    source.startsWith("<!--", position) -> skipPast("-->") != null
                    source.startsWith("<![CDATA[", position) -> readCharacterData()
                    source.startsWith("<?", position) -> skipPast("?>") != null
                    source.startsWith("<!", position) -> skipPast(">") != null
                    source.startsWith("</", position) -> readEndTag()
                    else -> readStartTag()
                }
        }
        return open.singleOrNull().takeIf { isWellFormed }
    }

    private fun skipPast(terminator: String): String? {
        val end = source.indexOf(terminator, position + 2)
        if (end < 0) return null
        val skipped = source.substring(position, end)
        position = end + terminator.length
        return skipped
    }

    private fun readText(): Boolean {
        val end = source.indexOf('<', position).takeIf { it >= 0 } ?: source.length
        append(XmlNode.Text(decodeEntities(source.substring(position, end))))
        position = end
        return true
    }

    private fun readCharacterData(): Boolean {
        val data = skipPast("]]>") ?: return false
        append(XmlNode.Text(data.removePrefix("<![CDATA[")))
        return true
    }

    private fun readEndTag(): Boolean {
        val name = skipPast(">")?.removePrefix("</")?.trim() ?: return false
        val isMatching = open.size > 1 && open.last().name == name
        if (isMatching) open.removeAt(open.lastIndex)
        return isMatching
    }

    private fun readStartTag(): Boolean {
        val end = tagEnd() ?: return false
        val tag = source.substring(position + 1, end)
        val body = tag.removeSuffix("/")
        val name = body.takeWhile { !it.isWhitespace() }
        val attributes =
            Attribute.findAll(body.drop(name.length)).associate { match ->
                val [key, doubleQuoted, singleQuoted] = match.destructured
                key to decodeEntities(doubleQuoted + singleQuoted)
            }
        val element = XmlNode.Element(name, attributes)
        append(element)
        if (body == tag) open.add(element)
        position = end + 1
        return name.isNotEmpty() && open.size <= MAX_DEPTH
    }

    private fun tagEnd(): Int? {
        var quote: Char? = null
        for (index in position + 1..<source.length) {
            val char = source[index]
            when {
                quote != null -> if (char == quote) quote = null
                char == '"' || char == '\'' -> quote = char
                char == '>' -> return index
                char == '<' -> return null
            }
        }
        return null
    }

    private fun append(node: XmlNode) {
        open.last().children.add(node)
    }
}

private fun decodeEntities(text: String): String =
    Entity.replace(text) { match ->
        val entity = match.groupValues[1]
        val codePoint =
            when {
                entity.startsWith("#x") -> entity.drop(2).toIntOrNull(HEX_RADIX)
                entity.startsWith("#") -> entity.drop(1).toIntOrNull(DECIMAL_RADIX)
                else -> null
            }
        codePoint?.let(::characterOf) ?: NamedEntities[entity] ?: match.value
    }

private fun characterOf(codePoint: Int): String? =
    when (codePoint) {
        in 0..<SUPPLEMENTARY_START -> {
            codePoint.toChar().toString()
        }
        in SUPPLEMENTARY_START..LAST_CODE_POINT -> {
            val offset = codePoint - SUPPLEMENTARY_START
            val high = (HIGH_SURROGATE_START + (offset shr SURROGATE_BITS)).toChar()
            val low = (LOW_SURROGATE_START + (offset and SURROGATE_MASK)).toChar()
            charArrayOf(high, low).concatToString()
        }
        else -> {
            null
        }
    }
