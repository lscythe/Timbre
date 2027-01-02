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

import arrow.core.Either
import arrow.core.getOrElse
import dev.lscythe.app.timbre.core.model.Lyrics
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.data.lyrics.online.LyricsProvider
import dev.lscythe.app.timbre.data.lyrics.online.ProviderLyrics
import dev.lscythe.app.timbre.data.lyrics.online.lyricsQueryOf
import dev.lscythe.app.timbre.domain.lyrics.LyricsResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class LyricsLookup(
    private val sources: LyricsSources,
    private val storage: LyricsStorage,
    private val scope: CoroutineScope,
) {
    private val providers = sources.providers.associateBy(LyricsProvider::source)
    private val cache = storage.cache

    fun request(track: Track, cached: CachedTrack, source: LyricsSource) {
        val previous =
            cached.results.getAndUpdate { results ->
                if (source in results) results else results + (source to LyricsResult.Loading)
            }
        if (source in previous) return
        val _ = scope.launch {
            val startedAt = cache.generation()
            if (source.isOnline) {
                lookUp(track, cached, source, startedAt)
            } else {
                cached.put(source, ownLyrics(track))
            }
        }
    }

    suspend fun checkSavedUnison(track: Track, cached: CachedTrack) {
        val saved = cached.savedUnison ?: return
        val provider = providers[LyricsSource.UNISON] ?: return
        val query = lyricsQueryOf(track) ?: return
        if (!cache.claimCheck(track.id)) return
        val _ = scope.launch {
            val startedAt = cache.generation()
            val answer = provider.fetch(query, saved.etag).getOrNull() ?: return@launch
            cache.publish(startedAt) { apply(track, cached, answer) }
        }
    }

    private suspend fun apply(track: Track, cached: CachedTrack, answer: ProviderLyrics) {
        val source = LyricsSource.UNISON
        when (answer) {
            is ProviderLyrics.Found -> {
                val result = answer.toResult(source)
                if (result is LyricsResult.Found) {
                    save(track, source, answer)
                    cached.put(source, result)
                }
            }
            ProviderLyrics.NotFound -> {
                val _ = Either.catch { storage.store.delete(track.id, source) }
                cached.savedUnison = null
                cached.put(source, LyricsResult.NotFound)
            }
            ProviderLyrics.Instrumental,
            ProviderLyrics.NotModified -> {}
        }
    }

    private suspend fun lookUp(
        track: Track,
        cached: CachedTrack,
        source: LyricsSource,
        startedAt: Int,
    ) {
        val query = lyricsQueryOf(track)
        val provider = providers[source]
        if (query == null || provider == null) return cached.put(source, LyricsResult.NotFound)
        val answer = provider.fetch(query)
        cache.publish(startedAt) {
            val result =
                answer
                    .map { lyrics -> accept(track, source, lyrics) }
                    .getOrElse(LyricsResult::Failed)
            cached.put(source, result)
        }
    }

    private suspend fun accept(
        track: Track,
        source: LyricsSource,
        lyrics: ProviderLyrics,
    ): LyricsResult =
        when (lyrics) {
            is ProviderLyrics.Found -> {
                val result = lyrics.toResult(source)
                if (result is LyricsResult.Found) save(track, source, lyrics)
                result
            }
            ProviderLyrics.Instrumental -> {
                LyricsResult.Instrumental
            }
            ProviderLyrics.NotFound,
            ProviderLyrics.NotModified -> {
                LyricsResult.NotFound
            }
        }

    private suspend fun save(track: Track, source: LyricsSource, lyrics: ProviderLyrics.Found) {
        val _ = Either.catch { storage.store.save(track.id, source, lyrics) }
        if (source == LyricsSource.UNISON) cache.markChecked(track.id)
    }

    private suspend fun ownLyrics(track: Track): LyricsResult {
        val uri = track.sources.firstOrNull(sources.isLocal)?.uri
        val text = uri?.let { Either.catch { sources.readOwnLyrics(uri) }.getOrNull() }
        val lines = text?.let { parseLyrics(detectLyricsFormat(text), text) }.orEmpty()
        return if (lines.isEmpty()) {
            LyricsResult.NotFound
        } else {
            LyricsResult.Found(Lyrics(LyricsSource.OWN, lines))
        }
    }

    private fun CachedTrack.put(source: LyricsSource, result: LyricsResult) {
        results.update { results -> results + (source to result) }
    }
}
