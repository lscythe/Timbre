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

package dev.lscythe.app.timbre.feature.player

import dev.lscythe.app.timbre.core.common.AppError

fun AppError.Playback.toUserMessage(): String =
    when (this) {
        is AppError.Playback.AllProvidersExhausted ->
            "Couldn't play “$trackTitle”. ${failures.firstOrNull()?.reason() ?: NO_SOURCE_REASON}"
        is AppError.Playback.StreamUnavailable,
        is AppError.Playback.UnsupportedCodec -> "Couldn't play this track. ${reason()}"
    }

private fun AppError.reason(): String =
    when (this) {
        is AppError.Source.ProviderFailure ->
            when {
                isContentMissing -> "The file is missing or its storage isn't connected."
                isAuthorizationRequired -> "Timbre doesn't have access to it."
                else -> "Its source couldn't be reached."
            }
        is AppError.Source.NotFound -> "Its source isn't installed."
        is AppError.Playback.UnsupportedCodec -> "Its format isn't supported on this device."
        is AppError.Playback.StreamUnavailable -> "The audio couldn't be read."
        is AppError.Playback.AllProvidersExhausted,
        is AppError.Storage,
        is AppError.Unexpected -> "Something went wrong."
    }

private const val NO_SOURCE_REASON = "It has no playable source."
