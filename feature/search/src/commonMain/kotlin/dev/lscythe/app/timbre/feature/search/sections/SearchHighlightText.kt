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

package dev.lscythe.app.timbre.feature.search.sections

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import dev.lscythe.app.timbre.domain.library.search.LibrarySearchEngine
import kotlinx.collections.immutable.ImmutableList

/** Builds an [AnnotatedString] highlighting matched [terms] with a solid accent pill background. */
internal fun buildHighlightedText(
    text: String,
    terms: ImmutableList<String>,
    highlightBackground: Color,
    highlightForeground: Color,
): AnnotatedString {
    val ranges = LibrarySearchEngine.findMatchRanges(text, terms)
    if (ranges.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        ranges.forEach { range ->
            addStyle(
                style =
                    SpanStyle(
                        background = highlightBackground,
                        color = highlightForeground,
                        fontWeight = FontWeight.SemiBold,
                    ),
                start = range.first,
                end = (range.last + 1).coerceAtMost(text.length),
            )
        }
    }
}

/** Builds an [AnnotatedString] bolding the matched [query] substring for typeahead rows/chips. */
internal fun buildPrefixBoldText(
    text: String,
    query: String,
    matchColor: Color,
    restColor: Color,
): AnnotatedString {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return AnnotatedString(text)
    val start = text.lowercase().indexOf(trimmed.lowercase())
    if (start < 0) return AnnotatedString(text)
    val end = (start + trimmed.length).coerceAtMost(text.length)
    return buildAnnotatedString {
        append(text)
        addStyle(
            style = SpanStyle(color = restColor, fontWeight = FontWeight.Normal),
            start = 0,
            end = text.length,
        )
        addStyle(
            style = SpanStyle(color = matchColor, fontWeight = FontWeight.Bold),
            start = start,
            end = end,
        )
    }
}
