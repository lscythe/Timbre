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

package dev.lscythe.app.timbre.core.ui.model

import androidx.compose.runtime.Immutable
import dev.lscythe.app.timbre.core.model.AudioCodecCatalog
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.DecoderKind
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.StreamInfoTokenFormatter

/**
 * Compose-stable UI model for the active playback stream, shared across the Now Playing pill chip,
 * Options sheet trailing badge, Audio Details sheet, and compact badges.
 */
@Immutable
data class AudioStreamUi(
    val codec: String,
    val isLossless: Boolean,
    val quality: AudioQuality,
    val decoderKind: DecoderKind,
    val sourceId: SourceId,
    val containerFormat: String? = null,
    val sampleRateHz: Int? = null,
    val bitDepth: Int? = null,
    val channelCount: Int? = null,
    val averageBitrateKbps: Int? = null,
    val liveBitrateKbps: Int? = null,
    val isVariableBitrate: Boolean = false,
    val fileSizeBytes: Long? = null,
    val chipLabel: String,
    val compactLabel: String,
    val formattedTemplateLabel: String = chipLabel,
) {
    val activeBitrateKbps: Int?
        get() = liveBitrateKbps ?: averageBitrateKbps
}

/**
 * Maps a domain [AudioStreamInfo] to a Compose-stable [AudioStreamUi], enforcing lossless-only bit
 * depth and consistent chip/compact labels across every UI surface.
 */
fun AudioStreamInfo.toUi(badgeTemplate: String? = null): AudioStreamUi {
    val normalizedCodec = codec.trim().uppercase()
    val chipLabel = AudioCodecCatalog.formatChipLabel(this)
    val compactLabel = AudioCodecCatalog.formatCompactSummary(this)
    val templateLabel =
        badgeTemplate?.let { template -> StreamInfoTokenFormatter.format(template, this) }
            ?: chipLabel

    return AudioStreamUi(
        codec = normalizedCodec,
        isLossless = isLossless,
        quality = quality,
        decoderKind = decoderKind,
        sourceId = sourceId,
        containerFormat = containerFormat?.takeIf(String::isNotBlank)?.uppercase(),
        sampleRateHz = sampleRateHz?.takeIf { it > 0 },
        bitDepth = effectiveBitDepth,
        channelCount = channelCount?.takeIf { it > 0 },
        averageBitrateKbps = bitrateKbps?.takeIf { it > 0 },
        liveBitrateKbps = liveBitrateKbps?.takeIf { it > 0 },
        isVariableBitrate = isVariableBitrate || AudioCodecCatalog.isVariableBitrateCodec(codec),
        fileSizeBytes = fileSizeBytes?.takeIf { it > 0L },
        chipLabel = chipLabel,
        compactLabel = compactLabel,
        formattedTemplateLabel = templateLabel,
    )
}
