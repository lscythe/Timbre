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

import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.domain.lyrics.LyricsResult
import dev.lscythe.app.timbre.domain.lyrics.TrackLyrics

internal data class LyricsWalk(val lyrics: TrackLyrics, val pending: Set<LyricsSource>)

internal fun walkSources(
    settings: LyricsSettings,
    availableSources: Set<LyricsSource>,
    choice: LyricsChoice,
    results: Map<LyricsSource, LyricsResult>,
): LyricsWalk {
    val order =
        settings.orderedSources(availableSources).filterNot(settings.disabledSources::contains)
    val candidates = listOfNotNull(choice.source?.takeIf(order::contains)) + order
    val stop = candidates.firstOrNull { source ->
        val result = results[source]
        result is LyricsResult.Found ||
            settings.isUsable(source) && (result == null || result == LyricsResult.Loading)
    }
    val shown =
        candidates
            .firstOrNull { source -> results[source] is LyricsResult.Found }
            ?.takeIf { found -> found == stop || stop?.isOnline == true }
    val wanted =
        when {
            stop == null || results[stop] is LyricsResult.Found -> emptyList()
            stop.isOnline -> order.filter(settings::isUsable)
            else -> listOf(stop)
        }
    val pending = wanted.filterNot(results::containsKey).toSet()
    val visible =
        order.mapNotNull { source -> visibleResult(settings, source, pending, results) }.toMap()
    return LyricsWalk(TrackLyrics(visible, shown, choice.offsetMs), pending)
}

private fun visibleResult(
    settings: LyricsSettings,
    source: LyricsSource,
    pending: Set<LyricsSource>,
    results: Map<LyricsSource, LyricsResult>,
): Pair<LyricsSource, LyricsResult>? {
    val result = if (source in pending) LyricsResult.Loading else results[source]
    return result
        ?.takeIf { it is LyricsResult.Found || settings.isUsable(source) }
        ?.let { source to it }
}
