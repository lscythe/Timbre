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

package dev.lscythe.app.timbre.feature.detail.common

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.detail_release_kind_album
import dev.lscythe.app.timbre.core.i18n.detail_release_kind_ep
import dev.lscythe.app.timbre.core.i18n.detail_release_kind_single
import dev.lscythe.app.timbre.core.model.AlbumId
import dev.lscythe.app.timbre.core.model.SourceId
import org.jetbrains.compose.resources.StringResource

private const val SINGLE_TRACK_LIMIT = 3
private const val EP_TRACK_LIMIT = 5
private const val COMPACT_THOUSAND = 1_000
private const val COMPACT_MILLION = 1_000_000
private const val COMPACT_TENTHS_SCALE = 10

val DetailDefaultLocalSourceId: SourceId = SourceId("builtin.local")

enum class ArtistReleaseKind {
    ALBUM,
    EP,
    SINGLE,
}

fun ArtistReleaseKind.labelRes(): StringResource =
    when (this) {
        ArtistReleaseKind.ALBUM -> I18nRes.string.detail_release_kind_album
        ArtistReleaseKind.EP -> I18nRes.string.detail_release_kind_ep
        ArtistReleaseKind.SINGLE -> I18nRes.string.detail_release_kind_single
    }

@Immutable
data class ArtistReleaseUi(
    val id: AlbumId,
    val title: String,
    val kind: ArtistReleaseKind,
    val releaseYear: Int?,
    val trackCount: Int,
    val artworkUri: String?,
    val metaLine: UiText,
)

internal fun classifyDetailReleaseKind(trackCount: Int): ArtistReleaseKind =
    when {
        trackCount <= SINGLE_TRACK_LIMIT -> ArtistReleaseKind.SINGLE
        trackCount <= EP_TRACK_LIMIT -> ArtistReleaseKind.EP
        else -> ArtistReleaseKind.ALBUM
    }

internal fun formatCompactCount(count: Int): String =
    when {
        count >= COMPACT_MILLION -> formatScaledCount(count, COMPACT_MILLION, "M")
        count >= COMPACT_THOUSAND -> formatScaledCount(count, COMPACT_THOUSAND, "K")
        else -> count.toString()
    }

private fun formatScaledCount(count: Int, unit: Int, suffix: String): String {
    val scaled = count.toLong() * COMPACT_TENTHS_SCALE / unit
    val whole = scaled / COMPACT_TENTHS_SCALE
    val tenths = scaled % COMPACT_TENTHS_SCALE
    return if (tenths == 0L) "$whole$suffix" else "$whole.$tenths$suffix"
}
