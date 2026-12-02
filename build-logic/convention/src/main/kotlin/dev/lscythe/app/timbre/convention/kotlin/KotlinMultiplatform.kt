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

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import dev.lscythe.app.timbre.convention.compileSdk
import dev.lscythe.app.timbre.convention.compileSdkMinor
import dev.lscythe.app.timbre.convention.defaultNamespace
import dev.lscythe.app.timbre.convention.jvmTarget
import dev.lscythe.app.timbre.convention.libs
import dev.lscythe.app.timbre.convention.minSdk
import dev.lscythe.app.timbre.convention.warningsAsErrors
import org.gradle.api.Project
import org.gradle.kotlin.dsl.assign
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

internal fun Project.configureMultiplatformTargets() {
    val compileSdkMajor = compileSdk
    val compileSdkMinorLevel = compileSdkMinor
    val minSdkVersion = minSdk
    val targetJvm = jvmTarget
    val moduleNamespace = defaultNamespace()

    extensions.configure<KotlinMultiplatformExtension> {
        applyDefaultHierarchyTemplate()

        extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
            namespace = moduleNamespace
            compileSdk {
                version = release(compileSdkMajor) { minorApiLevel = compileSdkMinorLevel }
            }
            minSdk = minSdkVersion
            compilerOptions { jvmTarget = targetJvm }
        }

        jvm()
        iosArm64()
        iosSimulatorArm64()
    }
}

internal fun Project.configureMultiplatformLibrary() {
    configureMultiplatformTargets()

    val allWarnings = warningsAsErrors()

    extensions.configure<KotlinMultiplatformExtension> {
        extensions.configure<KotlinMultiplatformAndroidLibraryTarget> {
            withHostTestBuilder {}.configure { isIncludeAndroidResources = true }
        }

        compilerOptions { allWarningsAsErrors = allWarnings }

        sourceSets.commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

internal fun Project.configureIosApplication(frameworkBaseName: String = "Shared") {
    val allWarnings = warningsAsErrors()

    extensions.configure<KotlinMultiplatformExtension> {
        applyDefaultHierarchyTemplate()

        listOf(
            iosArm64(),
            iosSimulatorArm64(),
        ).forEach { iosTarget ->
            iosTarget.binaries.framework {
                baseName = frameworkBaseName
                isStatic = true
            }
        }

        compilerOptions { allWarningsAsErrors = allWarnings }
    }
}
