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
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class PlaybackErrorMessagesTest :
    FunSpec({
        fun exhausted(vararg failures: AppError) =
            AppError.Playback.AllProvidersExhausted(
                trackTitle = "I'll Be Home for Christmas",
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
                "Couldn't play “I'll Be Home for Christmas”. " +
                    "The file is missing or its storage isn't connected."
        }

        test("explains an unreadable stream instead of the engine's message") {
            exhausted(AppError.Playback.StreamUnavailable(message = "Source error"))
                .toUserMessage() shouldBe
                "Couldn't play “I'll Be Home for Christmas”. The audio couldn't be read."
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
                "Couldn't play “I'll Be Home for Christmas”. " +
                    "Its format isn't supported on this device."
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
                "Couldn't play “I'll Be Home for Christmas”. Timbre doesn't have access to it."
            exhausted(AppError.Source.ProviderFailure(sourceId = "remote", message = "Timeout"))
                .toUserMessage() shouldBe
                "Couldn't play “I'll Be Home for Christmas”. Its source couldn't be reached."
            exhausted(AppError.Source.NotFound(sourceId = "remote", message = "Not registered"))
                .toUserMessage() shouldBe
                "Couldn't play “I'll Be Home for Christmas”. Its source isn't installed."
        }

        test("explains a track without sources") {
            exhausted().toUserMessage() shouldBe
                "Couldn't play “I'll Be Home for Christmas”. It has no playable source."
        }

        test("refers to the current track when an error happens during playback") {
            AppError.Playback.StreamUnavailable(message = "Source error").toUserMessage() shouldBe
                "Couldn't play this track. The audio couldn't be read."
        }
    })
