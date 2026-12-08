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

package dev.lscythe.app.timbre.core.model

import kotlinx.serialization.Serializable

@Serializable
data class AudioStreamInfo(
    val codec: String,
    val sampleRateHz: Int? = null,
    val bitrateKbps: Int? = null,
    val liveBitrateKbps: Int? = null,
    val isVariableBitrate: Boolean = false,
    val bitDepth: Int? = null,
    val fileSizeBytes: Long? = null,
    val quality: AudioQuality,
    val decoderKind: DecoderKind,
    val sourceId: SourceId,
    val containerFormat: String? = null,
    val channelCount: Int? = null,
    val diagnostics: String? = null,
) {
    val isLossless: Boolean
        get() = AudioCodecCatalog.isLosslessCodec(codec)

    val effectiveBitDepth: Int?
        get() = AudioCodecCatalog.effectiveBitDepth(codec, bitDepth)

    val activeBitrateKbps: Int?
        get() = liveBitrateKbps ?: bitrateKbps
}
