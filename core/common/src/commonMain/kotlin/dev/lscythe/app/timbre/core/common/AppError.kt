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

package dev.lscythe.app.timbre.core.common

sealed interface AppError {
    val message: String
    val cause: Throwable?
        get() = null

    sealed interface Storage : AppError {
        data class DatabaseFailure(
            override val message: String,
            override val cause: Throwable? = null,
        ) : Storage

        data class PreferencesCorrupted(
            override val message: String,
            override val cause: Throwable? = null,
        ) : Storage

        data class CredentialStoreFailure(
            override val message: String,
            override val cause: Throwable? = null,
        ) : Storage
    }

    sealed interface Playback : AppError {
        data class UnsupportedCodec(
            val codec: String,
            val sampleRateHz: Int?,
            override val message: String,
        ) : Playback

        data class StreamUnavailable(
            override val message: String,
        ) : Playback

        data class AllProvidersExhausted(
            val trackTitle: String,
            val attemptedSourceIds: List<String>,
            val failures: List<AppError>,
            override val message: String,
        ) : Playback
    }

    sealed interface Source : AppError {
        data class NotFound(
            val sourceId: String,
            override val message: String,
        ) : Source

        data class ProviderFailure(
            val sourceId: String,
            override val message: String,
            override val cause: Throwable? = null,
            val isAuthorizationRequired: Boolean = false,
            val isContentMissing: Boolean = false,
        ) : Source

        data class ConnectionBlocked(
            val sourceId: String,
            override val message: String,
        ) : Source
    }

    data class Unexpected(
        override val message: String,
        override val cause: Throwable? = null,
    ) : AppError
}
