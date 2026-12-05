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

package dev.lscythe.app.timbre.core.model

object EffectiveQualityResolver {
    fun resolve(
        settings: AudioQualitySettings,
        capabilities: AudioDeviceCapabilities,
        isMeteredNetwork: Boolean = false,
    ): AudioQuality {
        val baseQuality =
            if (settings.isDolbyAtmosPreferred && capabilities.isDolbyAtmosSupported) {
                AudioQuality.DOLBY_ATMOS
            } else {
                settings.streamingQuality
            }

        val capabilityAdjusted =
            if (baseQuality == AudioQuality.DOLBY_ATMOS && !capabilities.isDolbyAtmosSupported) {
                AudioQuality.LOSSLESS
            } else {
                baseQuality
            }

        val isDataSaverActive = settings.isDataSaverEnabled || isMeteredNetwork
        return if (isDataSaverActive) {
            applyDataSaverCap(capabilityAdjusted)
        } else {
            capabilityAdjusted
        }
    }

    private fun applyDataSaverCap(quality: AudioQuality): AudioQuality =
        when (quality) {
            AudioQuality.LOSSLESS,
            AudioQuality.HI_RES_LOSSLESS,
            AudioQuality.DOLBY_ATMOS -> AudioQuality.HIGH
            AudioQuality.AUTO,
            AudioQuality.LOW,
            AudioQuality.MEDIUM,
            AudioQuality.HIGH -> quality
        }
}
