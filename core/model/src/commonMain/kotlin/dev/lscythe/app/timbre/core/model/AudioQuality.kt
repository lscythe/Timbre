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
enum class AudioQuality(val displayLabel: String) {
    AUTO("Auto"),
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    LOSSLESS("Lossless"),
    HI_RES_LOSSLESS("Hi-Res Lossless"),
    DOLBY_ATMOS("Dolby Atmos"),
}

@Serializable
enum class DecoderKind {
    PLATFORM_NATIVE,
    BUILTIN_FFMPEG,
    THIRD_PARTY_MODULE,
}

@Serializable
enum class SongPreference {
    LIST_ORDER,
    BEST_QUALITY,
    ON_PHONE,
}

@Serializable
data class AudioQualitySettings(
    val streamingQuality: AudioQuality = AudioQuality.LOSSLESS,
    val downloadQuality: AudioQuality = AudioQuality.LOSSLESS,
    val isDataSaverEnabled: Boolean = false,
    val isDolbyAtmosPreferred: Boolean = false,
    val providerOrder: List<SourceId> = emptyList(),
    val songPreference: SongPreference = SongPreference.ON_PHONE,
)

@Serializable
data class AudioDeviceCapabilities(
    val nativeCodecs: Set<String>,
    val maxNativeSampleRateHz: Int,
    val isDolbyAtmosSupported: Boolean = false,
    val isBuiltinFfmpegAvailable: Boolean = true,
    val thirdPartyDecoderCodecs: Set<String> = emptySet(),
)

@Serializable
data class StreamFormat(
    val codec: String,
    val mimeType: String,
    val sampleRateHz: Int? = null,
    val isDolbyAtmos: Boolean = false,
)

@Serializable
data class UnsupportedStreamFormat(
    val codec: String,
    val mimeType: String,
    val sampleRateHz: Int? = null,
)
