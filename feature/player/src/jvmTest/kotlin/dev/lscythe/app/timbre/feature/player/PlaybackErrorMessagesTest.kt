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
import dev.lscythe.app.timbre.core.i18n.player_error_reason_missing_file
import dev.lscythe.app.timbre.core.i18n.player_error_reason_no_access
import dev.lscythe.app.timbre.core.i18n.player_error_reason_no_source
import dev.lscythe.app.timbre.core.i18n.player_error_reason_source_not_installed
import dev.lscythe.app.timbre.core.i18n.player_error_reason_source_unreachable
import dev.lscythe.app.timbre.core.i18n.player_error_reason_unreadable_audio
import dev.lscythe.app.timbre.core.i18n.player_error_reason_unsupported_format
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class PlaybackErrorMessagesTest :
    FunSpec({
        val trackTitle = "I'll Be Home for Christmas"

        fun exhausted(vararg failures: AppError) =
            AppError.Playback.AllProvidersExhausted(
                trackTitle = trackTitle,
                attemptedSourceIds = listOf("local"),
                failures = failures.toList(),
                message = "All providers failed",
            )

        test("names the track and explains a missing file") {
            exhausted(
                    AppError.Source.ProviderFailure(
                        sourceId = "local",
                        message = "Local track '1000113051' not found.",
                        isContentMissing = true,
                    ),
                )
                .toUserMessage() shouldBe
                UiText.Resource(
                    I18nRes.string.player_error_could_not_play_track,
                    trackTitle,
                    UiText.Resource(I18nRes.string.player_error_reason_missing_file),
                )
        }

        test("explains an unreadable stream instead of the engine's message") {
            exhausted(AppError.Playback.StreamUnavailable(message = "Source error"))
                .toUserMessage() shouldBe
                UiText.Resource(
                    I18nRes.string.player_error_could_not_play_track,
                    trackTitle,
                    UiText.Resource(I18nRes.string.player_error_reason_unreadable_audio),
                )
        }

        test("explains the first failure when several sources failed") {
            exhausted(
                    AppError.Playback.UnsupportedCodec(
                        codec = "ALAC",
                        sampleRateHz = null,
                        message = "No decoder available for ALAC (audio/alac)",
                    ),
                    AppError.Source.NotFound(sourceId = "remote", message = "Not registered"),
                )
                .toUserMessage() shouldBe
                UiText.Resource(
                    I18nRes.string.player_error_could_not_play_track,
                    trackTitle,
                    UiText.Resource(I18nRes.string.player_error_reason_unsupported_format),
                )
        }

        test("explains source failures by kind") {
            exhausted(
                    AppError.Source.ProviderFailure(
                        sourceId = "local",
                        message = "Storage permission denied",
                        isAuthorizationRequired = true,
                    ),
                )
                .toUserMessage() shouldBe
                UiText.Resource(
                    I18nRes.string.player_error_could_not_play_track,
                    trackTitle,
                    UiText.Resource(I18nRes.string.player_error_reason_no_access),
                )
            exhausted(AppError.Source.ProviderFailure(sourceId = "remote", message = "Timeout"))
                .toUserMessage() shouldBe
                UiText.Resource(
                    I18nRes.string.player_error_could_not_play_track,
                    trackTitle,
                    UiText.Resource(I18nRes.string.player_error_reason_source_unreachable),
                )
            exhausted(AppError.Source.NotFound(sourceId = "remote", message = "Not registered"))
                .toUserMessage() shouldBe
                UiText.Resource(
                    I18nRes.string.player_error_could_not_play_track,
                    trackTitle,
                    UiText.Resource(I18nRes.string.player_error_reason_source_not_installed),
                )
        }

        test("explains a track without sources") {
            exhausted().toUserMessage() shouldBe
                UiText.Resource(
                    I18nRes.string.player_error_could_not_play_track,
                    trackTitle,
                    UiText.Resource(I18nRes.string.player_error_reason_no_source),
                )
        }

        test("refers to the current track when an error happens during playback") {
            AppError.Playback.StreamUnavailable(message = "Source error").toUserMessage() shouldBe
                UiText.Resource(
                    I18nRes.string.player_error_could_not_play_current,
                    UiText.Resource(I18nRes.string.player_error_reason_unreadable_audio),
                )
        }
    })
