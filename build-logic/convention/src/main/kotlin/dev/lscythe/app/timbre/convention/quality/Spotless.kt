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

import com.diffplug.gradle.spotless.SpotlessExtension
import dev.lscythe.app.timbre.convention.libs
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

private const val KTS_LICENSE_DELIMITER = "^(?![\\/ ]\\*|\\s*$)"
private const val XML_LICENSE_DELIMITER = "(<[^!?])"

internal fun Project.configureRootSpotless() {
    pluginManager.apply(libs.plugins.spotless.get().pluginId)

    val ktHeader = rootProject.file("config/spotless/copyright.kt")
    val ktsHeader = rootProject.file("config/spotless/copyright.kts")

    extensions.configure<SpotlessExtension> {
        kotlin {
            target("build-logic/**/*.kt")
            targetExclude(
                "build-logic/**/build/**/*.kt",
                "build-logic/**/.gradle/**/*.kt",
            )
            licenseHeaderFile(ktHeader)
        }
        kotlinGradle {
            target("*.kts", "build-logic/**/*.kts")
            targetExclude(
                "build-logic/**/build/**/*.kts",
                "build-logic/**/.gradle/**/*.kts",
            )
            licenseHeaderFile(ktsHeader, KTS_LICENSE_DELIMITER)
        }
    }
}

internal fun Project.configureSpotless() {
    pluginManager.apply(libs.plugins.spotless.get().pluginId)

    val ktHeader = rootProject.file("config/spotless/copyright.kt")
    val ktsHeader = rootProject.file("config/spotless/copyright.kts")
    val xmlHeader = rootProject.file("config/spotless/copyright.xml")

    extensions.configure<SpotlessExtension> {
        kotlin {
            target("src/**/*.kt")
            targetExclude("**/build/**/*.kt")
            licenseHeaderFile(ktHeader)
        }
        kotlinGradle {
            target("*.gradle.kts")
            targetExclude("**/build/**/*.kts")
            licenseHeaderFile(ktsHeader, KTS_LICENSE_DELIMITER)
        }
        format("xml") {
            target("src/**/*.xml")
            targetExclude("**/build/**/*.xml")
            licenseHeaderFile(xmlHeader, XML_LICENSE_DELIMITER)
        }
    }
}
