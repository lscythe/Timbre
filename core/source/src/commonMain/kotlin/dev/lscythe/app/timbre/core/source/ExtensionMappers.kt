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

package dev.lscythe.app.timbre.core.source

import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.UnsupportedStreamFormat
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality

fun AudioQuality.toSourceQuality(): SourceAudioQuality =
    when (this) {
        AudioQuality.AUTO -> SourceAudioQuality.AUTO
        AudioQuality.LOW -> SourceAudioQuality.LOW
        AudioQuality.MEDIUM -> SourceAudioQuality.MEDIUM
        AudioQuality.HIGH -> SourceAudioQuality.HIGH
        AudioQuality.LOSSLESS -> SourceAudioQuality.LOSSLESS
        AudioQuality.HI_RES_LOSSLESS -> SourceAudioQuality.HI_RES_LOSSLESS
        AudioQuality.DOLBY_ATMOS -> SourceAudioQuality.DOLBY_ATMOS
    }

fun SourceAudioQuality.toDomainQuality(): AudioQuality =
    when (this) {
        SourceAudioQuality.AUTO -> AudioQuality.AUTO
        SourceAudioQuality.LOW -> AudioQuality.LOW
        SourceAudioQuality.MEDIUM -> AudioQuality.MEDIUM
        SourceAudioQuality.HIGH -> AudioQuality.HIGH
        SourceAudioQuality.LOSSLESS -> AudioQuality.LOSSLESS
        SourceAudioQuality.HI_RES_LOSSLESS -> AudioQuality.HI_RES_LOSSLESS
        SourceAudioQuality.DOLBY_ATMOS -> AudioQuality.DOLBY_ATMOS
    }

fun ExtensionError.toAppError(sourceId: SourceId): AppError.Source.ProviderFailure =
    AppError.Source.ProviderFailure(
        sourceId = sourceId.value,
        message = message,
        cause = cause,
        isAuthorizationRequired = this is ExtensionError.Unauthorized,
        isContentMissing = this is ExtensionError.NotFound,
    )

fun UnsupportedStreamFormat.toAppError(): AppError.Playback.UnsupportedCodec =
    AppError.Playback.UnsupportedCodec(
        codec = codec,
        sampleRateHz = sampleRateHz,
        message = "No decoder available for $codec ($mimeType)",
    )
