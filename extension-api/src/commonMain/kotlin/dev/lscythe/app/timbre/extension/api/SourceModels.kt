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

package dev.lscythe.app.timbre.extension.api

import kotlinx.serialization.Serializable

@Serializable
enum class SourceAudioQuality {
    AUTO,
    LOW,
    MEDIUM,
    HIGH,
    LOSSLESS,
    HI_RES_LOSSLESS,
    DOLBY_ATMOS,
}

@Serializable
data class SourceTrack(
    val providerTrackId: String,
    val title: String,
    val artistName: String,
    val albumTitle: String? = null,
    val albumArtistName: String? = null,
    val trackNumber: Int? = null,
    val discNumber: Int? = null,
    val durationMs: Long,
    val releaseYear: Int? = null,
    val artworkUri: String? = null,
    val genres: List<String> = emptyList(),
    val uri: String? = null,
    val mimeType: String? = null,
    val sampleRateHz: Int? = null,
    val bitrateKbps: Int? = null,
    val bitDepth: Int? = null,
    val fileSizeBytes: Long? = null,
    val recordingMbid: String? = null,
    val isrc: String? = null,
)

@Serializable
data class StreamCandidate(
    val url: String,
    val codec: String,
    val mimeType: String,
    val sampleRateHz: Int? = null,
    val bitrateKbps: Int? = null,
    val bitDepth: Int? = null,
    val channelCount: Int? = null,
    val containerFormat: String? = null,
    val fileSizeBytes: Long? = null,
    val quality: SourceAudioQuality,
    val headers: Map<String, String> = emptyMap(),
    val isDrmProtected: Boolean = false,
)
