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

package dev.lscythe.app.timbre.source.jellyfin

import io.ktor.http.decodeURLPart
import io.ktor.http.encodeURLParameter

object JellyfinArtworkUri {
    const val SCHEME: String = "timbre-jellyfin"
    private const val PREFIX = "$SCHEME://"
    private const val TAG_QUERY = "tag="
    private const val EXPECTED_SEGMENT_COUNT = 2

    fun encode(accountId: String, itemId: String, tag: String? = null): String {
        val encodedAccount = accountId.encodeURLParameter(spaceToPlus = false)
        val encodedItem = itemId.encodeURLParameter(spaceToPlus = false)
        val cleanTag = tag?.trim()?.takeIf(String::isNotEmpty)
        return if (cleanTag != null) {
            val encodedTag = cleanTag.encodeURLParameter(spaceToPlus = false)
            "$PREFIX$encodedAccount/$encodedItem?$TAG_QUERY$encodedTag"
        } else {
            "$PREFIX$encodedAccount/$encodedItem"
        }
    }

    fun parse(uri: String): ParsedJellyfinArtworkUri? {
        if (!uri.startsWith(PREFIX)) {
            return null
        }
        val body = uri.removePrefix(PREFIX)
        val pathPart = body.substringBefore('?')
        val queryPart = body.substringAfter('?', missingDelimiterValue = "")
        val segments = pathPart.split('/')
        if (segments.size != EXPECTED_SEGMENT_COUNT) {
            return null
        }
        val accountId = decodeOrNull(segments[0])?.takeIf(String::isNotBlank) ?: return null
        val itemId = decodeOrNull(segments[1])?.takeIf(String::isNotBlank) ?: return null
        val tag =
            queryPart
                .split('&')
                .firstOrNull { param -> param.startsWith(TAG_QUERY) }
                ?.removePrefix(TAG_QUERY)
                ?.let(::decodeOrNull)
                ?.takeIf(String::isNotBlank)
        return ParsedJellyfinArtworkUri(accountId = accountId, itemId = itemId, tag = tag)
    }

    private fun decodeOrNull(segment: String): String? = runCatching {
        segment.decodeURLPart()
    }
        .getOrNull()
}

data class ParsedJellyfinArtworkUri(
    val accountId: String,
    val itemId: String,
    val tag: String?,
) {
    fun toCoverArtToken(): String = if (tag != null) "$itemId|$tag" else itemId
}
