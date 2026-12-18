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

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SubsonicEnvelope(
    @SerialName("subsonic-response") val response: SubsonicResponseDto,
)

@Serializable
internal data class SubsonicResponseDto(
    val status: String? = null,
    val version: String? = null,
    val type: String? = null,
    val serverVersion: String? = null,
    @SerialName("openSubsonic") val isOpenSubsonic: Boolean? = null,
    val error: SubsonicErrorDto? = null,
    val openSubsonicExtensions: List<OpenSubsonicExtensionDto>? = null,
    val albumList2: SubsonicAlbumList2Dto? = null,
    val album: SubsonicAlbumWithSongsDto? = null,
    val song: SubsonicSongDto? = null,
    val searchResult3: SubsonicSearchResult3Dto? = null,
)

@Serializable
internal data class SubsonicErrorDto(
    val code: Int = 0,
    val message: String? = null,
)

@Serializable
internal data class OpenSubsonicExtensionDto(
    val name: String,
    val versions: List<Int>? = null,
)

@Serializable
internal data class SubsonicAlbumList2Dto(
    val album: List<SubsonicAlbumSummaryDto>? = null,
)

@Serializable
internal data class SubsonicSearchResult3Dto(
    val song: List<SubsonicSongDto>? = null,
)

@Serializable
data class SubsonicGenreDto(
    val name: String,
)

@Serializable
data class SubsonicAlbumSummaryDto(
    val id: String,
    val name: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val coverArt: String? = null,
    val songCount: Int? = null,
)

@Serializable
data class SubsonicAlbumWithSongsDto(
    val id: String,
    val name: String? = null,
    val title: String? = null,
    val artist: String? = null,
    val coverArt: String? = null,
    val year: Int? = null,
    val genre: String? = null,
    val genres: List<SubsonicGenreDto>? = null,
    val song: List<SubsonicSongDto>? = null,
)

@Serializable
data class SubsonicSongDto(
    val id: String,
    val title: String? = null,
    val album: String? = null,
    val artist: String? = null,
    val displayArtist: String? = null,
    val albumArtist: String? = null,
    val displayAlbumArtist: String? = null,
    val track: Int? = null,
    val discNumber: Int? = null,
    val year: Int? = null,
    val genre: String? = null,
    val genres: List<SubsonicGenreDto>? = null,
    val coverArt: String? = null,
    val size: Long? = null,
    val contentType: String? = null,
    val suffix: String? = null,
    val duration: Int? = null,
    val bitRate: Int? = null,
    val bitDepth: Int? = null,
    val samplingRate: Int? = null,
    val channelCount: Int? = null,
    val path: String? = null,
    val musicBrainzId: String? = null,
    val isrc: List<String>? = null,
)
