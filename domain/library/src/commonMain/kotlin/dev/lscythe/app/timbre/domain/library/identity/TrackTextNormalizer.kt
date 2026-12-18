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

package dev.lscythe.app.timbre.domain.library.identity

internal object TrackTextNormalizer {
    private val featuredInBrackets = Regex("""[(\[][^)\]]*\b(feat|ft|featuring)\b[^)\]]*[)\]]""")
    private val featuredTrailing = Regex("""\s+(feat|ft|featuring)\b.*$""")
    private val remasterInBrackets = Regex("""[(\[][^)\]]*\bremaster(ed)?\b[^)\]]*[)\]]""")
    private val remasterTrailing = Regex("""\s+[-–]\s*[^-–]*\bremaster(ed)?\b.*$""")
    private val editionInBrackets =
        Regex("""[(\[][^)\]]*\b(deluxe|expanded|anniversary|edition|remaster(ed)?)\b[^)\]]*[)\]]""")
    private val editionTrailing =
        Regex("""\s+[-–]\s*[^-–]*\b(deluxe|expanded|anniversary|edition|remaster(ed)?)\b.*$""")
    private val artistSeparator = Regex("""\s+(feat|ft|featuring)\b|[;,/]""")
    private val nonAlphanumeric = Regex("""[^\p{L}\p{N}]+""")
    private val leadingArticle = Regex("""^the\s+""")

    private val foldedCharacters: Map<Char, String> = buildMap {
        fun fold(letters: String, replacement: String) {
            letters.forEach { put(it, replacement) }
        }
        fold("àáâãäåāăą", "a")
        fold("çćč", "c")
        fold("ďđ", "d")
        fold("èéêëēėęě", "e")
        fold("ğ", "g")
        fold("ìíîïīı", "i")
        fold("ł", "l")
        fold("ñńň", "n")
        fold("òóôõöøō", "o")
        fold("ř", "r")
        fold("śš", "s")
        fold("ť", "t")
        fold("ùúûüūů", "u")
        fold("ýÿ", "y")
        fold("źżž", "z")
        put('ß', "ss")
        put('æ', "ae")
        put('œ', "oe")
    }

    fun title(raw: String): String =
        collapse(
            raw.lowercaseFolded()
                .replace(featuredInBrackets, " ")
                .replace(remasterInBrackets, " ")
                .replace(remasterTrailing, " ")
                .replace(featuredTrailing, " "),
        )

    fun album(raw: String): String =
        collapse(
            raw.lowercaseFolded().replace(editionInBrackets, " ").replace(editionTrailing, " "),
        )

    fun primaryArtist(raw: String): String {
        val primary = artistSeparator.split(raw.lowercaseFolded(), limit = 2).first()
        return collapse(primary).replace(leadingArticle, "")
    }

    fun isrc(raw: String): String = raw.filter(Char::isLetterOrDigit).uppercase()

    private fun collapse(value: String): String = value.replace(nonAlphanumeric, " ").trim()

    private fun String.lowercaseFolded(): String =
        buildString(length) {
            for (character in this@lowercaseFolded.lowercase()) {
                append(foldedCharacters[character] ?: character)
            }
        }
}
