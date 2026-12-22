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

import dev.lscythe.app.timbre.core.common.BuildCapabilities
import dev.lscythe.app.timbre.core.common.DistributionChannel
import dev.lscythe.app.timbre.core.source.ExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader

internal object PlatformCapabilities {
    val buildCapabilities: BuildCapabilities =
        BuildCapabilities(
            distribution = DistributionChannel.PLAYSTORE,
            isFoss = false,
            isExternalExtensionsSupported = false,
            isGoogleCastSupported = true,
            isDlnaCastSupported = true,
            isCrashReportingSupported = true,
            appVersion = BuildConfig.VERSION_NAME,
            appBuild = BuildConfig.VERSION_CODE.toString(),
        )

    fun createExternalExtensionLoader(): ExternalExtensionLoader = NoOpExternalExtensionLoader
}
