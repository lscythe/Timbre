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

import dev.detekt.gradle.Detekt
import dev.detekt.gradle.extensions.DetektExtension
import dev.lscythe.app.timbre.convention.jvmTargetVersion
import dev.lscythe.app.timbre.convention.libs
import org.gradle.api.Project
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.withType

internal fun Project.configureDetekt() {
    pluginManager.apply(libs.plugins.detekt.get().pluginId)

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig = true
        parallel = true
        basePath = rootProject.layout.projectDirectory
        val detektConfig = rootProject.file("config/detekt/detekt.yml")
        if (detektConfig.exists()) {
            config.setFrom(detektConfig)
        }
    }

    dependencies {
        add("detektPlugins", libs.detekt.compose.rules)
    }

    tasks.withType<Detekt>().configureEach {
        jvmTarget = jvmTargetVersion.toString()
        exclude { element ->
            val path = element.file.invariantSeparatorsPath
            path.contains("/build/") ||
                path.contains("/generated/") ||
                path.contains("/composeResources/")
        }
        reports {
            html.required = true
            sarif.required = true
        }
    }

    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        tasks.named("detekt").configure {
            dependsOn(tasks.withType<Detekt>().matching { it.name.endsWith("SourceSet") })
        }
    }
}
