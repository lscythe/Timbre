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

package dev.lscythe.app.timbre.source.opensubsonic

import io.ktor.http.decodeURLPart
import io.ktor.http.encodeURLParameter

object OpenSubsonicArtworkUri {
    const val SCHEME: String = "timbre-subsonic"
    private const val PREFIX = "$SCHEME://"
    private const val COVER_SEGMENT = "cover"
    private const val EXPECTED_SEGMENT_COUNT = 3

    fun encode(accountId: String, coverArtId: String): String {
        val encodedAccount = accountId.encodeURLParameter(spaceToPlus = false)
        val encodedCoverArt = coverArtId.encodeURLParameter(spaceToPlus = false)
        return "$PREFIX$encodedAccount/$COVER_SEGMENT/$encodedCoverArt"
    }

    fun parse(uri: String): ParsedCoverArtUri? {
        if (!uri.startsWith(PREFIX)) {
            return null
        }
        val segments = uri.removePrefix(PREFIX).split('/')
        if (segments.size != EXPECTED_SEGMENT_COUNT || segments[1] != COVER_SEGMENT) {
            return null
        }
        val encodedAccount = segments[0]
        val encodedCoverArt = segments[2]
        if (encodedAccount.isEmpty() || encodedCoverArt.isEmpty()) {
            return null
        }
        val accountId = decodeOrNull(encodedAccount) ?: return null
        val coverArtId = decodeOrNull(encodedCoverArt) ?: return null
        return if (accountId.isBlank() || coverArtId.isBlank()) {
            null
        } else {
            ParsedCoverArtUri(accountId = accountId, coverArtId = coverArtId)
        }
    }

    private fun decodeOrNull(segment: String): String? = runCatching {
        segment.decodeURLPart()
    }
        .getOrNull()
}

data class ParsedCoverArtUri(
    val accountId: String,
    val coverArtId: String,
)
