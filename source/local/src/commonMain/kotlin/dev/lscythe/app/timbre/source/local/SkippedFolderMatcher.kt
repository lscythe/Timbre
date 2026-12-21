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

package dev.lscythe.app.timbre.source.local

internal class SkippedFolderMatcher(rules: List<String>) {
    private val segmentRules: Set<String>
    private val pathRules: List<List<String>>

    init {
        val normalized = rules.map { rule -> rule.trim().replace('\\', '/').trimEnd('/') }
        val (withSlash, withoutSlash) = normalized.partition { rule -> '/' in rule }
        pathRules = withSlash.map(::pathSegments).filter(List<String>::isNotEmpty)
        segmentRules = withoutSlash.flatMap(::pathSegments).toSet()
    }

    fun isSkipped(directory: String, scanRoot: String = ""): Boolean {
        val segments = pathSegments(directory)
        val belowRoot = segments.drop(pathSegments(scanRoot).size)
        return belowRoot.any { segment -> segment in segmentRules } ||
            pathRules.any { rule -> segments.startsWith(rule) }
    }
}

internal fun pathSegments(path: String): List<String> =
    path
        .replace('\\', '/')
        .split('/')
        .map { segment -> segment.trim().lowercase() }
        .filter { segment ->
            segment.isNotEmpty()
        }

internal fun List<String>.startsWith(prefix: List<String>): Boolean =
    size >= prefix.size && take(prefix.size) == prefix
