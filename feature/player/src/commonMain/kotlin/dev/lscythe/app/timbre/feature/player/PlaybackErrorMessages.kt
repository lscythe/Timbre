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
import dev.lscythe.app.timbre.core.i18n.I18nRes
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.i18n.player_error_could_not_play_current
import dev.lscythe.app.timbre.core.i18n.player_error_could_not_play_track
import dev.lscythe.app.timbre.core.i18n.player_error_reason_generic
import dev.lscythe.app.timbre.core.i18n.player_error_reason_missing_file
import dev.lscythe.app.timbre.core.i18n.player_error_reason_no_access
import dev.lscythe.app.timbre.core.i18n.player_error_reason_no_source
import dev.lscythe.app.timbre.core.i18n.player_error_reason_source_not_installed
import dev.lscythe.app.timbre.core.i18n.player_error_reason_source_unreachable
import dev.lscythe.app.timbre.core.i18n.player_error_reason_unreadable_audio
import dev.lscythe.app.timbre.core.i18n.player_error_reason_unsupported_format

fun AppError.Playback.toUserMessage(): UiText =
    when (this) {
        is AppError.Playback.AllProvidersExhausted ->
            UiText.Resource(
                I18nRes.string.player_error_could_not_play_track,
                trackTitle,
                failures.firstOrNull()?.reason() ?: NoSourceReason,
            )
        is AppError.Playback.StreamUnavailable,
        is AppError.Playback.UnsupportedCodec ->
            UiText.Resource(I18nRes.string.player_error_could_not_play_current, reason())
    }

private fun AppError.reason(): UiText =
    when (this) {
        is AppError.Source.ProviderFailure ->
            when {
                isContentMissing -> UiText.Resource(I18nRes.string.player_error_reason_missing_file)
                isAuthorizationRequired ->
                    UiText.Resource(I18nRes.string.player_error_reason_no_access)
                else -> UiText.Resource(I18nRes.string.player_error_reason_source_unreachable)
            }
        is AppError.Source.ConnectionBlocked ->
            UiText.Resource(I18nRes.string.player_error_reason_no_access)
        is AppError.Source.NotFound ->
            UiText.Resource(I18nRes.string.player_error_reason_source_not_installed)
        is AppError.Playback.UnsupportedCodec ->
            UiText.Resource(I18nRes.string.player_error_reason_unsupported_format)
        is AppError.Playback.StreamUnavailable ->
            UiText.Resource(I18nRes.string.player_error_reason_unreadable_audio)
        is AppError.Playback.AllProvidersExhausted,
        is AppError.Storage,
        is AppError.Unexpected -> UiText.Resource(I18nRes.string.player_error_reason_generic)
    }

private val NoSourceReason: UiText = UiText.Resource(I18nRes.string.player_error_reason_no_source)
