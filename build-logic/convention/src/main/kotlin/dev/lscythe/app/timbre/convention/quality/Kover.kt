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

package dev.lscythe.app.timbre.convention.quality

import dev.lscythe.app.timbre.convention.libs
import kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

internal fun Project.configureKover() {
    pluginManager.apply(libs.plugins.kover.get().pluginId)

    extensions.configure<KoverProjectExtension> {
        reports {
            filters {
                excludes {
                    androidGeneratedClasses()
                    packages("timbre.*.generated.resources")
                    classes(
                        "*Preview*",
                        "ComposableSingletons*",
                        "*BuildConfig",
                        "*_Factory*",
                    )
                    annotatedBy(
                        "*Generated*",
                        "androidx.compose.ui.tooling.preview.Preview",
                    )
                }
            }
        }
    }
}
