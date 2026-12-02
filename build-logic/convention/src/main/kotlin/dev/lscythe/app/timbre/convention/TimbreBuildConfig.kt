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

import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

internal object TimbreBuildConfig {
    const val BASE_PACKAGE = "dev.lscythe.app.timbre"
    const val APPLICATION_ID = BASE_PACKAGE
}

internal val Project.compileSdk: Int
    get() = libs.versions.android.compileSdk.get().toInt()

internal val Project.compileSdkMinor: Int
    get() = libs.versions.android.compileSdkMinor.get().toInt()

internal val Project.minSdk: Int
    get() = libs.versions.android.minSdk.get().toInt()

internal val Project.targetSdk: Int
    get() = libs.versions.android.targetSdk.get().toInt()

internal val Project.jvmToolchainVersion: Int
    get() = libs.versions.jvm.toolchain.get().toInt()

internal val Project.jvmTargetVersion: Int
    get() = libs.versions.jvm.target.get().toInt()

internal val Project.jvmTarget: JvmTarget
    get() = JvmTarget.fromTarget(jvmTargetVersion.toString())

internal val Project.javaVersion: JavaVersion
    get() = JavaVersion.toVersion(jvmTargetVersion)
