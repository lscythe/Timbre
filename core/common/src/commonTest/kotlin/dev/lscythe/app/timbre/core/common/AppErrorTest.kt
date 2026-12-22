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

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class AppErrorTest :
    FunSpec({
        test("NoOpCrashReporter accepts errors and exceptions without throwing") {
            NoOpCrashReporter.recordNonFatal(AppError.Unexpected("non-fatal"))
            NoOpCrashReporter.recordException(IllegalStateException("boom"))
        }

        test("BuildCapabilities preserves distribution flags") {
            val capabilities =
                BuildCapabilities(
                    distribution = DistributionChannel.FOSS,
                    isFoss = true,
                    isExternalExtensionsSupported = true,
                    isGoogleCastSupported = false,
                    isDlnaCastSupported = true,
                    isCrashReportingSupported = false,
                    appVersion = "1.0.0",
                    appBuild = "1",
                )

            capabilities.distribution shouldBe DistributionChannel.FOSS
            capabilities.isExternalExtensionsSupported shouldBe true
            capabilities.isGoogleCastSupported shouldBe false
        }
    })
