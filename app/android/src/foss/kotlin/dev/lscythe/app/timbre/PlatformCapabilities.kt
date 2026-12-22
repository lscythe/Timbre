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
import dev.lscythe.app.timbre.extension.api.MusicSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal object PlatformCapabilities {
    val buildCapabilities: BuildCapabilities =
        BuildCapabilities(
            distribution = DistributionChannel.FOSS,
            isFoss = true,
            isExternalExtensionsSupported = true,
            isGoogleCastSupported = false,
            isDlnaCastSupported = true,
            isCrashReportingSupported = false,
            appVersion = BuildConfig.VERSION_NAME,
            appBuild = BuildConfig.VERSION_CODE.toString(),
        )

    fun createExternalExtensionLoader(): ExternalExtensionLoader = FossExternalExtensionLoader()
}

private class FossExternalExtensionLoader : ExternalExtensionLoader {
    override val isSupported: Boolean = true
    override val externalSources: StateFlow<List<MusicSource>> = MutableStateFlow(emptyList())
}
