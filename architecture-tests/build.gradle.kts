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

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.timbre.quality)
}

java {
    val toolchainVersion = JavaVersion.toVersion(libs.versions.jvm.toolchain.get())
    sourceCompatibility = toolchainVersion
    targetCompatibility = toolchainVersion
}

kotlin {
    jvmToolchain(libs.versions.jvm.toolchain.get().toInt())
    compilerOptions {
        jvmTarget = JvmTarget.fromTarget(libs.versions.jvm.toolchain.get())
        allWarningsAsErrors = true
    }
}

dependencies {
    testImplementation(libs.konsist)
    testImplementation(libs.bundles.kotest.junit5)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    systemProperty("timbre.rootDir", rootProject.projectDir.absolutePath)
    inputs
        .files(
            fileTree(rootProject.projectDir) {
                include("**/src/**/*.kt", "**/*.gradle.kts", "app/android/src/**/*.xml")
                exclude("**/build/**", "**/.*/**", "website/**")
            },
        )
        .withPropertyName("checkedSources")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}
