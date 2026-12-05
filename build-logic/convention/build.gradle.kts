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

plugins { `kotlin-dsl` }

group = "dev.lscythe.app.timbre.buildlogic"

java {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
}

kotlin { compilerOptions { jvmTarget = JvmTarget.JVM_21 } }

dependencies {
    compileOnly(files(libs.javaClass.superclass.protectionDomain.codeSource.location))
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.android.gradleApiPlugin)
    compileOnly(libs.compose.gradlePlugin)
    compileOnly(libs.composeCompiler.gradlePlugin)
    compileOnly(libs.kotest.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.kotlinSerialization.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
    compileOnly(libs.metro.gradlePlugin)
    implementation(libs.detekt.gradlePlugin)
    implementation(libs.kover.gradlePlugin)
    implementation(libs.ktfmt.gradlePlugin)
    implementation(libs.spotless.gradlePlugin)
}

tasks {
    validatePlugins {
        enableStricterValidation = true
        failOnWarning = true
    }
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = libs.plugins.timbre.android.application.get().pluginId
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("iosApplication") {
            id = libs.plugins.timbre.ios.application.get().pluginId
            implementationClass = "IosApplicationConventionPlugin"
        }
        register("desktopApplication") {
            id = libs.plugins.timbre.desktop.application.get().pluginId
            implementationClass = "DesktopApplicationConventionPlugin"
        }
        register("di") {
            id = libs.plugins.timbre.di.get().pluginId
            implementationClass = "MetroConventionPlugin"
        }
        register("kmpLibrary") {
            id = libs.plugins.timbre.kmp.library.asProvider().get().pluginId
            implementationClass = "KotlinMultiplatformLibraryPlugin"
        }
        register("kmpAndroidLibrary") {
            id = libs.plugins.timbre.kmp.library.android.get().pluginId
            implementationClass = "KotlinMultiplatformAndroidLibraryPlugin"
        }
        register("kmpCompose") {
            id = libs.plugins.timbre.kmp.compose.get().pluginId
            implementationClass = "KotlinMultiplatformComposeLibraryPlugin"
        }
        register("quality") {
            id = libs.plugins.timbre.quality.get().pluginId
            implementationClass = "QualityConventionPlugin"
        }
        register("root") {
            id = libs.plugins.timbre.root.get().pluginId
            implementationClass = "RootPlugin"
        }
    }
}
