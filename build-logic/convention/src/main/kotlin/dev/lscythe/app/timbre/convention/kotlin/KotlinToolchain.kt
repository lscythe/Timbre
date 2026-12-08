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

package dev.lscythe.app.timbre.convention.kotlin

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import dev.lscythe.app.timbre.convention.javaVersion
import dev.lscythe.app.timbre.convention.jvmTarget
import dev.lscythe.app.timbre.convention.jvmToolchainVersion
import dev.lscythe.app.timbre.convention.warningsAsErrors
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinJvmProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

internal val KotlinLanguageFeatureFlags: List<String> =
    listOf(
        "-Xfull-value-classes",
    )

internal fun Project.configureKotlinToolchain() {
    val toolchain = jvmToolchainVersion
    val target = jvmTarget
    val java = javaVersion
    val allWarnings = warningsAsErrors()

    pluginManager.withPlugin("org.jetbrains.kotlin.multiplatform") {
        extensions.configure<KotlinMultiplatformExtension> {
            jvmToolchain(toolchain)
            compilerOptions { allWarningsAsErrors = allWarnings }
        }
        extensions.findByType(JavaPluginExtension::class.java)?.apply {
            sourceCompatibility = java
            targetCompatibility = java
        }
    }

    pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
        extensions.configure<JavaPluginExtension> {
            sourceCompatibility = java
            targetCompatibility = java
        }
        extensions.configure<KotlinJvmProjectExtension> {
            jvmToolchain(toolchain)
            compilerOptions {
                jvmTarget = target
                allWarningsAsErrors = allWarnings
                freeCompilerArgs.addAll(KotlinLanguageFeatureFlags)
            }
        }
    }

    pluginManager.withPlugin("com.android.application") {
        extensions.configure<ApplicationExtension> {
            compileOptions {
                sourceCompatibility = java
                targetCompatibility = java
            }
        }
        extensions.findByType(KotlinBaseExtension::class.java)?.jvmToolchain(toolchain)
        tasks.withType<KotlinJvmCompile>().configureEach {
            compilerOptions { freeCompilerArgs.addAll(KotlinLanguageFeatureFlags) }
        }
    }

    pluginManager.withPlugin("com.android.library") {
        extensions.configure<LibraryExtension> {
            compileOptions {
                sourceCompatibility = java
                targetCompatibility = java
            }
        }
        extensions.findByType(KotlinBaseExtension::class.java)?.jvmToolchain(toolchain)
        tasks.withType<KotlinJvmCompile>().configureEach {
            compilerOptions { freeCompilerArgs.addAll(KotlinLanguageFeatureFlags) }
        }
    }

    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget = target
            allWarningsAsErrors = allWarnings
        }
    }
}
