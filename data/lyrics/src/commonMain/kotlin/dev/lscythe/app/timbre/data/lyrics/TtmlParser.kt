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

import dev.lscythe.app.timbre.core.model.LyricsLine

private val Whitespace = Regex("""\s+""")
private val SkippedRoles = setOf("x-translation", "x-roman", "x-romanization")

private class Vocal(element: XmlNode.Element, private val isBackground: Boolean) {
    private val startMs = element.clock("begin")
    private val endMs = element.clock("end")
    private val words = mutableListOf<TimedText>()
    private var unspanned = ""

    fun addText(text: String) {
        val last = words.lastOrNull()
        if (last == null) {
            unspanned += text
        } else {
            words[words.lastIndex] = last.copy(text = last.text + text)
        }
    }

    fun addWord(text: String, startMs: Long, endMs: Long?) {
        if (text.isBlank()) return addText(text)
        if (text.first().isWhitespace()) addText(" ")
        words.add(TimedText(unspanned + text.trimStart(), startMs, endMs))
        unspanned = ""
    }

    fun toLine(): LyricsLine? {
        val timed =
            words
                .map { word -> word.copy(text = word.text.replace(Whitespace, " ")) }
                .toWords(endMs)
        val text =
            if (timed.isEmpty()) unspanned.replace(Whitespace, " ").trim() else timed.joinedText()
        if (text.isEmpty()) return null
        return LyricsLine(
            text = text,
            startMs = startMs ?: timed.firstOrNull()?.startMs,
            endMs = endMs ?: timed.lastOrNull()?.endMs,
            words = timed,
            isBackground = isBackground,
        )
    }
}

internal fun parseTtml(text: String): List<LyricsLine> {
    val body = parseXml(text)?.descendants("body")?.firstOrNull() ?: return emptyList()
    return body.descendants("p").flatMap(::linesOf)
}

private fun linesOf(paragraph: XmlNode.Element): List<LyricsLine> {
    val main = Vocal(paragraph, isBackground = false)
    val background = mutableListOf<Vocal>()
    collect(paragraph, main, background)
    return (listOf(main) + background).mapNotNull(Vocal::toLine)
}

private fun collect(element: XmlNode.Element, vocal: Vocal, background: MutableList<Vocal>) {
    element.children.forEach { child ->
        when {
            child is XmlNode.Text -> vocal.addText(child.value.replace(Whitespace, " "))
            child !is XmlNode.Element -> Unit
            child.localName == "br" -> vocal.addText(" ")
            child.role() in SkippedRoles -> Unit
            child.role() == "x-bg" ->
                collect(child, Vocal(child, isBackground = true).also(background::add), background)
            else -> collectSpan(child, vocal, background)
        }
    }
}

private fun collectSpan(span: XmlNode.Element, vocal: Vocal, background: MutableList<Vocal>) {
    val startMs = span.clock("begin")
    val isWord = span.children.all { child -> child is XmlNode.Text }
    if (startMs != null && isWord) {
        val text = span.children.filterIsInstance<XmlNode.Text>().joinToString("") { it.value }
        vocal.addWord(text, startMs, span.clock("end"))
    } else {
        collect(span, vocal, background)
    }
}

private fun XmlNode.Element.descendants(localName: String): List<XmlNode.Element> =
    children.filterIsInstance<XmlNode.Element>().flatMap { child ->
        if (child.localName == localName) listOf(child) else child.descendants(localName)
    }

private fun XmlNode.Element.role(): String? =
    attributes.entries.firstOrNull { it.key.substringAfter(':') == "role" }?.value

private fun XmlNode.Element.clock(name: String): Long? = attributes[name]?.let(::parseClockMs)
