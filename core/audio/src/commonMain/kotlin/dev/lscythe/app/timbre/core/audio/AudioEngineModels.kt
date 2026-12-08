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

package dev.lscythe.app.timbre.core.audio

import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioStreamInfo
import dev.lscythe.app.timbre.core.model.Track

data class ResolvedAudioStream(
    val track: Track,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val streamInfo: AudioStreamInfo,
)

sealed interface AudioEngineEvent {
    data object Buffering : AudioEngineEvent

    data object Playing : AudioEngineEvent

    data object Paused : AudioEngineEvent

    data object Ended : AudioEngineEvent

    data class PositionUpdated(val positionMs: Long, val durationMs: Long) : AudioEngineEvent

    data class StreamTelemetryUpdated(
        val codec: String? = null,
        val sampleRateHz: Int? = null,
        val bitDepth: Int? = null,
        val channelCount: Int? = null,
        val bitrateKbps: Int? = null,
        val liveBitrateKbps: Int? = null,
        val containerFormat: String? = null,
    ) : AudioEngineEvent

    data class Error(val error: AppError.Playback) : AudioEngineEvent
}
