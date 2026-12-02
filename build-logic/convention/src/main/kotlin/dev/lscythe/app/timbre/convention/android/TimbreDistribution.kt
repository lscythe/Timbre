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

package dev.lscythe.app.timbre.convention.android

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

enum class FlavorDimension(val dimensionName: String) {
    DISTRIBUTION("distribution"),
}

enum class TimbreDistribution(
    val flavorName: String,
    val dimension: FlavorDimension = FlavorDimension.DISTRIBUTION,
    val applicationIdSuffix: String? = null,
    val versionNameSuffix: String? = null,
    val isFoss: Boolean,
) {
    PLAYSTORE(
        flavorName = "playstore",
        isFoss = false,
    ),
    FOSS(
        flavorName = "foss",
        applicationIdSuffix = ".foss",
        versionNameSuffix = "-foss",
        isFoss = true,
    ),
}

internal fun Project.configureAndroidFlavors() {
    pluginManager.withPlugin("com.android.application") {
        extensions.configure<ApplicationExtension> {
            buildFeatures.buildConfig = true
            flavorDimensions += FlavorDimension.DISTRIBUTION.dimensionName

            productFlavors {
                TimbreDistribution.entries.forEach { distribution ->
                    register(distribution.flavorName) {
                        dimension = distribution.dimension.dimensionName
                        distribution.applicationIdSuffix?.let { applicationIdSuffix = it }
                        distribution.versionNameSuffix?.let { versionNameSuffix = it }
                        buildConfigField("boolean", "IS_FOSS", distribution.isFoss.toString())
                        buildConfigField("String", "DISTRIBUTION", "\"${distribution.flavorName}\"")
                    }
                }
            }
        }
    }
}
