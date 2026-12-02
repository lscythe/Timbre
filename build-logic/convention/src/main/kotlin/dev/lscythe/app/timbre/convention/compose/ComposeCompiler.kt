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

package dev.lscythe.app.timbre.convention.compose

import org.gradle.api.Project
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.compose.compiler.gradle.ComposeCompilerGradlePluginExtension

internal fun Project.configureComposeCompiler() {
    val enableMetrics =
        providers
            .gradleProperty("enableComposeCompilerMetrics")
            .map(String::toBoolean)
            .getOrElse(false)
    val enableReports =
        providers
            .gradleProperty("enableComposeCompilerReports")
            .map(String::toBoolean)
            .getOrElse(false)
    val relativePath = projectDir.toRelativeString(rootDir)
    val rootBuildDir = rootProject.layout.buildDirectory
    val stabilityConfig =
        rootProject.layout.projectDirectory.file("config/compose/compose_compiler_config.conf")

    extensions.configure<ComposeCompilerGradlePluginExtension> {
        if (enableMetrics) {
            metricsDestination = rootBuildDir.dir("compose-metrics/$relativePath")
        }
        if (enableReports) {
            reportsDestination = rootBuildDir.dir("compose-reports/$relativePath")
        }
        if (stabilityConfig.asFile.exists()) {
            stabilityConfigurationFiles.add(stabilityConfig)
        }
    }
}
