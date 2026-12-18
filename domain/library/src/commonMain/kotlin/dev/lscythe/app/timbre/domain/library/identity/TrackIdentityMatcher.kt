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

import kotlin.math.abs

object TrackIdentityMatcher {
    private const val KEY_SEPARATOR = "\u0001"
    private const val CLOSE_DURATION_TOLERANCE_MS = 2_000L
    private const val LOOSE_DURATION_TOLERANCE_MS = 5_000L

    private const val BASE_CONFIDENCE = 0.5
    private const val CLOSE_DURATION_BONUS = 0.2
    private const val UNKNOWN_DURATION_BONUS = 0.05
    private const val ALBUM_MATCH_BONUS = 0.2
    private const val ALBUM_MISSING_BONUS = 0.1

    const val POSSIBLE_DUPLICATE_MIN_CONFIDENCE = 0.6

    fun match(first: TrackFingerprint, second: TrackFingerprint): TrackMatch =
        matchByHardKey(first, second) ?: matchByText(first, second)

    fun isPossibleDuplicate(match: TrackMatch): Boolean =
        match is TrackMatch.PossibleDuplicate &&
            match.confidence >= POSSIBLE_DUPLICATE_MIN_CONFIDENCE

    fun normalizedIsrc(raw: String?): String? =
        raw?.let(TrackTextNormalizer::isrc)?.takeIf(String::isNotEmpty)

    fun normalizedRecordingMbid(raw: String?): String? =
        raw?.trim()?.lowercase()?.takeIf(String::isNotEmpty)

    fun matchKey(fingerprint: TrackFingerprint): String? {
        val title = TrackTextNormalizer.title(fingerprint.title)
        val artist = TrackTextNormalizer.primaryArtist(fingerprint.artistName)
        return if (title.isEmpty() || artist.isEmpty()) null else "$title$KEY_SEPARATOR$artist"
    }

    private fun matchByHardKey(first: TrackFingerprint, second: TrackFingerprint): TrackMatch? {
        val firstMbid = normalizedRecordingMbid(first.recordingMbid)
        val secondMbid = normalizedRecordingMbid(second.recordingMbid)
        if (firstMbid != null && secondMbid != null) {
            return if (firstMbid == secondMbid) TrackMatch.Same else TrackMatch.Different
        }
        val firstIsrc = normalizedIsrc(first.isrc)
        val secondIsrc = normalizedIsrc(second.isrc)
        return TrackMatch.Same.takeIf { firstIsrc != null && firstIsrc == secondIsrc }
    }

    private fun matchByText(first: TrackFingerprint, second: TrackFingerprint): TrackMatch {
        val key = matchKey(first)
        if (key == null || key != matchKey(second)) return TrackMatch.Different

        val duration = DurationAgreement.of(first.durationMs, second.durationMs)
        if (duration == DurationAgreement.MISMATCH) return TrackMatch.Different

        val album = AlbumAgreement.of(first.albumTitle, second.albumTitle)
        return if (duration == DurationAgreement.CLOSE && album == AlbumAgreement.SAME) {
            TrackMatch.Same
        } else {
            TrackMatch.PossibleDuplicate(confidence(duration, album))
        }
    }

    private fun confidence(duration: DurationAgreement, album: AlbumAgreement): Double =
        BASE_CONFIDENCE +
            when (duration) {
                DurationAgreement.CLOSE -> CLOSE_DURATION_BONUS
                DurationAgreement.UNKNOWN -> UNKNOWN_DURATION_BONUS
                DurationAgreement.LOOSE,
                DurationAgreement.MISMATCH -> 0.0
            } +
            when (album) {
                AlbumAgreement.SAME -> ALBUM_MATCH_BONUS
                AlbumAgreement.MISSING -> ALBUM_MISSING_BONUS
                AlbumAgreement.DIFFERENT -> 0.0
            }

    private enum class DurationAgreement {
        CLOSE,
        LOOSE,
        UNKNOWN,
        MISMATCH;

        companion object {
            fun of(firstMs: Long, secondMs: Long): DurationAgreement {
                if (firstMs <= 0 || secondMs <= 0) return UNKNOWN
                return when (abs(firstMs - secondMs)) {
                    in 0..CLOSE_DURATION_TOLERANCE_MS -> CLOSE
                    in 0..LOOSE_DURATION_TOLERANCE_MS -> LOOSE
                    else -> MISMATCH
                }
            }
        }
    }

    private enum class AlbumAgreement {
        SAME,
        DIFFERENT,
        MISSING;

        companion object {
            fun of(first: String?, second: String?): AlbumAgreement {
                val firstAlbum = first?.let(TrackTextNormalizer::album)?.takeIf(String::isNotEmpty)
                val secondAlbum =
                    second?.let(TrackTextNormalizer::album)?.takeIf(String::isNotEmpty)
                return when {
                    firstAlbum == null || secondAlbum == null -> MISSING
                    firstAlbum == secondAlbum -> SAME
                    else -> DIFFERENT
                }
            }
        }
    }
}
