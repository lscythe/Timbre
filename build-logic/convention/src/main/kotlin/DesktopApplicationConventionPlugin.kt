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

import dev.lscythe.app.timbre.convention.compose.configureDesktopCompose
import dev.lscythe.app.timbre.convention.implementation
import dev.lscythe.app.timbre.convention.kotlin.configureKotlinToolchain
import dev.lscythe.app.timbre.convention.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.dependencies

class DesktopApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply(libs.plugins.kotlinJvm.get().pluginId)
            pluginManager.apply(libs.plugins.timbre.quality.get().pluginId)

            configureKotlinToolchain()
            configureDesktopCompose()

            dependencies {
                implementation(libs.compose.ui)
                implementation(libs.kotlinx.coroutinesSwing)
                implementation(libs.compose.uiToolingPreview)
            }
        }
}
