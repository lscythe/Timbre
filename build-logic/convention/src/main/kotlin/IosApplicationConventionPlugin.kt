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

import dev.lscythe.app.timbre.convention.compose.configureMultiplatformCompose
import dev.lscythe.app.timbre.convention.kotlin.configureIosApplication
import dev.lscythe.app.timbre.convention.kotlin.configureKotlinToolchain
import dev.lscythe.app.timbre.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project

class IosApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.plugins.kotlinMultiplatform.get().pluginId)
            pluginManager.apply(libs.plugins.timbre.quality.get().pluginId)

            configureKotlinToolchain()
            configureIosApplication()
            configureMultiplatformCompose()
        }
}
