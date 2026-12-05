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

package dev.lscythe.app.timbre.convention.android

import com.android.build.api.dsl.ApplicationExtension
import dev.lscythe.app.timbre.convention.TimbreBuildConfig
import dev.lscythe.app.timbre.convention.compileSdk
import dev.lscythe.app.timbre.convention.compileSdkMinor
import dev.lscythe.app.timbre.convention.javaVersion
import dev.lscythe.app.timbre.convention.minSdk
import dev.lscythe.app.timbre.convention.targetSdk
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

internal fun Project.configureAndroidApplication() {
    val compileSdkMajor = compileSdk
    val compileSdkMinorLevel = compileSdkMinor
    val minSdkVersion = minSdk
    val targetSdkVersion = targetSdk
    val java = javaVersion

    extensions.configure<ApplicationExtension> {
        namespace = TimbreBuildConfig.BASE_PACKAGE

        compileSdk {
            version = release(compileSdkMajor) { minorApiLevel = compileSdkMinorLevel }
        }

        defaultConfig {
            applicationId = TimbreBuildConfig.APPLICATION_ID
            minSdk = minSdkVersion
            targetSdk = targetSdkVersion
        }

        compileOptions {
            sourceCompatibility = java
            targetCompatibility = java
        }

        dependenciesInfo {
            includeInApk = false
            includeInBundle = false
        }

        testOptions { unitTests.all { it.useJUnitPlatform() } }

        packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" } }
    }
}
