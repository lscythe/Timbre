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

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import com.android.build.api.dsl.LibraryExtension
import dev.lscythe.app.timbre.convention.libs
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal fun Project.configureAndroidCompose() {
    pluginManager.apply(libs.plugins.composeCompiler.get().pluginId)
    configureComposeCompiler()

    pluginManager.withPlugin("com.android.application") {
        extensions.configure<ApplicationExtension> { buildFeatures.compose = true }
    }
    pluginManager.withPlugin("com.android.library") {
        extensions.configure<LibraryExtension> { buildFeatures.compose = true }
    }

    dependencies {
        add("implementation", libs.compose.uiToolingPreview)
        add("debugImplementation", libs.compose.uiTooling)
    }
}

internal fun Project.configureDesktopCompose() {
    pluginManager.apply(libs.plugins.composeMultiplatform.get().pluginId)
    pluginManager.apply(libs.plugins.composeCompiler.get().pluginId)
    configureComposeCompiler()
}

internal fun Project.configureMultiplatformCompose() {
    pluginManager.apply(libs.plugins.composeMultiplatform.get().pluginId)
    pluginManager.apply(libs.plugins.composeCompiler.get().pluginId)
    configureComposeCompiler()

    extensions.configure<KotlinMultiplatformExtension> {
        sourceSets.commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
        }
    }

    pluginManager.withPlugin("com.android.kotlin.multiplatform.library") {
        extensions.configure<KotlinMultiplatformExtension> {
            extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
                androidResources.enable = true
            }
            sourceSets.findByName("androidMain")?.dependencies {
                implementation(libs.compose.uiToolingPreview)
                implementation(libs.compose.uiTooling)
            }
        }
        dependencies {
            add("androidRuntimeClasspath", libs.compose.uiTooling)
        }
    }
}
