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

package dev.lscythe.app.timbre.feature.detail.artist.helper

import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.common_song_count
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_intro_genres
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_intro_local
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_intro_releases_genres
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_intro_releases_local
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_latest_release
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_local_collection
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_source_caption
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_two_genres
import dev.lscythe.app.timbre.core.i18n.detail_artist_bio_years_span
import dev.lscythe.app.timbre.core.i18n.detail_release_count
import dev.lscythe.app.timbre.core.model.Artist
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.feature.detail.artist.ArtistBiographyUi
import dev.lscythe.app.timbre.feature.detail.common.ArtistReleaseUi
import kotlinx.collections.immutable.toImmutableList

internal fun buildArtistBiography(
    artist: Artist,
    artistTracks: List<Track>,
    releases: List<ArtistReleaseUi>,
    genres: List<String>,
    totalPlays: Int,
): ArtistBiographyUi {
    val activeYearsLabel = formatActiveYearsLabel(releases, artistTracks)
    val introSentence =
        buildBiographyIntroSentence(
            artistName = artist.name,
            songCount = artistTracks.size,
            releaseCount = releases.size,
            genres = genres,
        )
    val sentences = buildList {
        add(introSentence)
        if (activeYearsLabel != null) {
            add(UiText.Resource(I18nRes.string.detail_artist_bio_years_span, activeYearsLabel))
        }
        val latest = releases.firstOrNull()
        if (latest != null) {
            add(UiText.Resource(I18nRes.string.detail_artist_bio_latest_release, latest.title))
        }
    }

    return ArtistBiographyUi(
        summaryText = UiText.Joined(parts = sentences.toImmutableList(), separator = " "),
        sourceCaption = UiText.Resource(I18nRes.string.detail_artist_bio_source_caption),
        songCount = artistTracks.size,
        albumCount = releases.size,
        totalPlays = totalPlays,
        activeYearsLabel = activeYearsLabel,
    )
}

private fun formatActiveYearsLabel(
    releases: List<ArtistReleaseUi>,
    artistTracks: List<Track>,
): String? {
    val years =
        (releases.mapNotNull(ArtistReleaseUi::releaseYear) +
                artistTracks.mapNotNull(Track::releaseYear))
            .distinct()
            .sorted()
    return when {
        years.isEmpty() -> null
        years.size == 1 -> years.first().toString()
        else -> "${years.first()}–${years.last()}"
    }
}

private fun buildBiographyIntroSentence(
    artistName: String,
    songCount: Int,
    releaseCount: Int,
    genres: List<String>,
): UiText {
    val genrePhrase: UiText =
        when (genres.size) {
            0 -> UiText.Resource(I18nRes.string.detail_artist_bio_local_collection)
            1 -> UiText.Dynamic(genres.first())
            else ->
                UiText.Resource(I18nRes.string.detail_artist_bio_two_genres, genres[0], genres[1])
        }
    val songCountText = UiText.Plural(I18nRes.plurals.common_song_count, songCount, songCount)
    val releaseCountText =
        UiText.Plural(I18nRes.plurals.detail_release_count, releaseCount, releaseCount)
    return when {
        releaseCount > 0 && genres.isNotEmpty() ->
            UiText.Resource(
                I18nRes.string.detail_artist_bio_intro_releases_genres,
                artistName,
                songCountText,
                releaseCountText,
                genrePhrase,
            )
        releaseCount > 0 ->
            UiText.Resource(
                I18nRes.string.detail_artist_bio_intro_releases_local,
                artistName,
                songCountText,
                releaseCountText,
                genrePhrase,
            )
        genres.isNotEmpty() ->
            UiText.Resource(
                I18nRes.string.detail_artist_bio_intro_genres,
                artistName,
                songCountText,
                genrePhrase,
            )
        else ->
            UiText.Resource(
                I18nRes.string.detail_artist_bio_intro_local,
                artistName,
                songCountText,
                genrePhrase,
            )
    }
}
