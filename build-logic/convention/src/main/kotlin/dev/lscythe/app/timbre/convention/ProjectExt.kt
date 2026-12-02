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

package dev.lscythe.app.timbre.convention

import org.gradle.accessors.dm.LibrariesForLibs
import org.gradle.api.Project
import org.gradle.kotlin.dsl.the

internal val Project.libs: LibrariesForLibs
    get() = the<LibrariesForLibs>()

internal fun Project.warningsAsErrors(): Boolean =
    providers.gradleProperty("warningsAsErrors").map(String::toBoolean).getOrElse(false)

internal fun Project.defaultNamespace(): String {
    val suffix =
        path
            .removePrefix(":")
            .replace(':', '.')
            .replace('-', '_')
            .lowercase()
    return if (suffix.isEmpty()) {
        TimbreBuildConfig.BASE_PACKAGE
    } else {
        "${TimbreBuildConfig.BASE_PACKAGE}.$suffix"
    }
}
