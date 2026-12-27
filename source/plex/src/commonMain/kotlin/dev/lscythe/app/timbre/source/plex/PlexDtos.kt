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

package dev.lscythe.app.timbre.source.plex

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class PlexPingInfo(
    val serverName: String?,
    val serverVersion: String?,
    val username: String?,
)

@Serializable
internal data class PlexTvSignInResponse(
    @SerialName("username") val username: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("authToken") val authToken: String = "",
)

@Serializable
internal data class PlexResourceDto(
    @SerialName("name") val name: String = "",
    @SerialName("product") val product: String? = null,
    @SerialName("productVersion") val productVersion: String? = null,
    @SerialName("provides") val provides: String = "",
    @SerialName("accessToken") val accessToken: String? = null,
    @SerialName("connections") val connections: List<PlexConnectionDto> = emptyList(),
)

@Serializable
internal data class PlexConnectionDto(
    @SerialName("protocol") val protocol: String = "https",
    @SerialName("uri") val uri: String = "",
    @SerialName("local") val isLocal: Boolean = false,
    @SerialName("relay") val isRelay: Boolean = false,
)

@Serializable
internal data class PlexIdentityEnvelope(
    @SerialName("MediaContainer") val mediaContainer: PlexIdentityContainer? = null,
)

@Serializable
internal data class PlexIdentityContainer(
    @SerialName("friendlyName") val friendlyName: String? = null,
    @SerialName("version") val version: String? = null,
    @SerialName("platform") val platform: String? = null,
    @SerialName("machineIdentifier") val machineIdentifier: String? = null,
)

@Serializable
internal data class PlexSectionsEnvelope(
    @SerialName("MediaContainer") val mediaContainer: PlexSectionsContainer? = null,
)

@Serializable
internal data class PlexSectionsContainer(
    @SerialName("Directory") val directory: List<PlexSectionDto> = emptyList(),
)

@Serializable
data class PlexSectionDto(
    @SerialName("key") val key: String = "",
    @SerialName("type") val type: String = "",
    @SerialName("title") val title: String = "",
)

@Serializable
internal data class PlexTracksEnvelope(
    @SerialName("MediaContainer") val mediaContainer: PlexTracksContainer? = null,
)

@Serializable
data class PlexTracksContainer(
    @SerialName("totalSize") val totalSize: Int = 0,
    @SerialName("size") val size: Int = 0,
    @SerialName("Metadata") val metadata: List<PlexTrackDto> = emptyList(),
)

@Serializable
data class PlexTrackDto(
    @SerialName("ratingKey") val ratingKey: String = "",
    @SerialName("title") val title: String? = null,
    @SerialName("grandparentTitle") val grandparentTitle: String? = null,
    @SerialName("parentTitle") val parentTitle: String? = null,
    @SerialName("originalTitle") val originalTitle: String? = null,
    @SerialName("index") val index: Int? = null,
    @SerialName("parentIndex") val parentIndex: Int? = null,
    @SerialName("duration") val durationMs: Long? = null,
    @SerialName("parentYear") val parentYear: Int? = null,
    @SerialName("year") val year: Int? = null,
    @SerialName("thumb") val thumb: String? = null,
    @SerialName("parentThumb") val parentThumb: String? = null,
    @SerialName("Media") val media: List<PlexMediaDto> = emptyList(),
)

@Serializable
data class PlexMediaDto(
    @SerialName("bitrate") val bitrateKbps: Int? = null,
    @SerialName("audioChannels") val audioChannels: Int? = null,
    @SerialName("audioCodec") val audioCodec: String? = null,
    @SerialName("container") val container: String? = null,
    @SerialName("Part") val parts: List<PlexPartDto> = emptyList(),
)

@Serializable
data class PlexPartDto(
    @SerialName("id") val id: Long? = null,
    @SerialName("key") val key: String = "",
    @SerialName("size") val sizeBytes: Long? = null,
    @SerialName("container") val container: String? = null,
    @SerialName("Stream") val streams: List<PlexAudioStreamDto> = emptyList(),
)

@Serializable
data class PlexAudioStreamDto(
    @SerialName("streamType") val streamType: Int? = null,
    @SerialName("codec") val codec: String? = null,
    @SerialName("samplingRate") val samplingRateHz: Int? = null,
    @SerialName("bitDepth") val bitDepth: Int? = null,
    @SerialName("bitrate") val bitrateKbps: Int? = null,
    @SerialName("channels") val channels: Int? = null,
)
