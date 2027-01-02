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

package dev.lscythe.app.timbre.feature.player.lyrics

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_failed
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_instrumental
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_looking
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_lrclib
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_none
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_own
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_unison
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_unison_by
import dev.lscythe.app.timbre.core.i18n.lyrics_detail_unofficial
import dev.lscythe.app.timbre.core.i18n.lyrics_source_better
import dev.lscythe.app.timbre.core.i18n.lyrics_source_lrclib
import dev.lscythe.app.timbre.core.i18n.lyrics_source_own
import dev.lscythe.app.timbre.core.i18n.lyrics_source_unison
import dev.lscythe.app.timbre.core.i18n.lyrics_sync_line
import dev.lscythe.app.timbre.core.i18n.lyrics_sync_plain
import dev.lscythe.app.timbre.core.i18n.lyrics_sync_word
import dev.lscythe.app.timbre.core.model.Lyrics
import dev.lscythe.app.timbre.core.model.LyricsCredit
import dev.lscythe.app.timbre.core.model.LyricsLine
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.LyricsSync
import dev.lscythe.app.timbre.domain.lyrics.LyricsResult
import dev.lscythe.app.timbre.domain.lyrics.TrackLyrics
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.compose.resources.StringResource

@Immutable
data class LyricsUiState(
    val title: String = "",
    val artist: String = "",
    val artworkUri: String? = null,
    val content: LyricsContent = LyricsContent.Loading,
    val sourceRows: ImmutableList<LyricsSourceRowUi> = persistentListOf(),
    val offsetMs: Long = 0L,
)

@Immutable
sealed interface LyricsContent {
    data object Loading : LyricsContent

    @Immutable
    data class Found(
        val source: LyricsSource,
        val sync: LyricsSync,
        val lines: ImmutableList<LyricsLine>,
        val credit: LyricsCredit,
    ) : LyricsContent

    data object Instrumental : LyricsContent

    data class NotFound(val isLookupOffered: Boolean) : LyricsContent

    data object Failed : LyricsContent

    data class Consent(val services: ImmutableList<LyricsSource>) : LyricsContent
}

@Immutable
data class LyricsSourceRowUi(
    val source: LyricsSource,
    val detail: UiText,
    val sync: LyricsSync?,
    val isSelected: Boolean,
) {
    val isSelectable: Boolean
        get() = sync != null
}

@Immutable
data class LyricsPlaybackUi(
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
)

internal val LyricsSource.titleRes: StringResource
    get() =
        when (this) {
            LyricsSource.OWN -> I18nRes.string.lyrics_source_own
            LyricsSource.UNISON -> I18nRes.string.lyrics_source_unison
            LyricsSource.LRCLIB -> I18nRes.string.lyrics_source_lrclib
            LyricsSource.BETTER_LYRICS -> I18nRes.string.lyrics_source_better
        }

internal val LyricsSync.labelRes: StringResource
    get() =
        when (this) {
            LyricsSync.WORD -> I18nRes.string.lyrics_sync_word
            LyricsSync.LINE -> I18nRes.string.lyrics_sync_line
            LyricsSync.NONE -> I18nRes.string.lyrics_sync_plain
        }

internal fun lyricsContent(
    lyrics: TrackLyrics?,
    settings: LyricsSettings?,
    availableSources: Set<LyricsSource>,
): LyricsContent {
    if (lyrics == null || settings == null) return LyricsContent.Loading
    lyrics.shown?.let { shown ->
        return shown.toContent()
    }
    val services =
        settings.orderedSources(availableSources).filter { source ->
            source.isOnline && source !in settings.disabledSources
        }
    return when {
        lyrics.shownSource?.let(lyrics.results::get) == LyricsResult.Instrumental ->
            LyricsContent.Instrumental
        lyrics.isLoading -> LyricsContent.Loading
        settings.isOnlineLookupEnabled == null && services.isNotEmpty() ->
            LyricsContent.Consent(services.toImmutableList())
        else ->
            missingContent(
                results = lyrics.results.values,
                isLookupOffered = settings.isOnlineLookupEnabled != true && services.isNotEmpty(),
            )
    }
}

private fun missingContent(
    results: Collection<LyricsResult>,
    isLookupOffered: Boolean,
): LyricsContent =
    when {
        LyricsResult.Instrumental in results -> LyricsContent.Instrumental
        results.any { result -> result is LyricsResult.Failed } -> LyricsContent.Failed
        else -> LyricsContent.NotFound(isLookupOffered)
    }

private fun Lyrics.toContent(): LyricsContent.Found =
    LyricsContent.Found(
        source = source,
        sync = sync,
        lines =
            if (sync == LyricsSync.NONE) {
                lines.toImmutableList()
            } else {
                withBreaks(lines.sortedBy { line -> line.startMs ?: 0L }).toImmutableList()
            },
        credit = credit,
    )

internal fun lyricsSourceRows(
    lyrics: TrackLyrics?,
    settings: LyricsSettings?,
    availableSources: Set<LyricsSource>,
): ImmutableList<LyricsSourceRowUi> {
    if (settings == null) return persistentListOf()
    return settings
        .orderedSources(availableSources)
        .filter(settings::isUsable)
        .map { source ->
            val result = lyrics?.results?.get(source)
            LyricsSourceRowUi(
                source = source,
                detail = sourceDetail(source, result),
                sync = (result as? LyricsResult.Found)?.lyrics?.sync,
                isSelected = lyrics?.shownSource == source,
            )
        }
        .toImmutableList()
}

private fun sourceDetail(source: LyricsSource, result: LyricsResult?): UiText =
    when (result) {
        is LyricsResult.Found -> creditDetail(source, result.lyrics.credit)
        LyricsResult.Instrumental -> UiText.Resource(I18nRes.string.lyrics_detail_instrumental)
        LyricsResult.NotFound -> UiText.Resource(I18nRes.string.lyrics_detail_none)
        is LyricsResult.Failed -> UiText.Resource(I18nRes.string.lyrics_detail_failed)
        LyricsResult.Loading,
        null -> UiText.Resource(I18nRes.string.lyrics_detail_looking)
    }

private fun creditDetail(source: LyricsSource, credit: LyricsCredit): UiText {
    val submitter = credit.submitterName
    return when (source) {
        LyricsSource.OWN -> UiText.Resource(I18nRes.string.lyrics_detail_own)
        LyricsSource.UNISON ->
            if (submitter == null) {
                UiText.Resource(I18nRes.string.lyrics_detail_unison)
            } else {
                UiText.Resource(I18nRes.string.lyrics_detail_unison_by, submitter)
            }
        LyricsSource.LRCLIB -> UiText.Resource(I18nRes.string.lyrics_detail_lrclib)
        LyricsSource.BETTER_LYRICS -> UiText.Resource(I18nRes.string.lyrics_detail_unofficial)
    }
}
