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

package dev.lscythe.app.timbre

import dev.lscythe.app.timbre.core.common.DistributionChannel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class PlatformCapabilitiesTest :
    FunSpec({
        test("build capabilities strictly match active Android distribution flavor") {
            val capabilities = PlatformCapabilities.buildCapabilities
            val loader = PlatformCapabilities.createExternalExtensionLoader()

            capabilities.isFoss shouldBe BuildConfig.IS_FOSS
            capabilities.isExternalExtensionsSupported shouldBe BuildConfig.IS_FOSS
            loader.isSupported shouldBe BuildConfig.IS_FOSS
            capabilities.isGoogleCastSupported shouldBe !BuildConfig.IS_FOSS
            capabilities.isCrashReportingSupported shouldBe !BuildConfig.IS_FOSS
            capabilities.isDlnaCastSupported shouldBe true

            if (BuildConfig.IS_FOSS) {
                capabilities.distribution shouldBe DistributionChannel.FOSS
            } else {
                capabilities.distribution shouldBe DistributionChannel.PLAYSTORE
            }
        }
    })
