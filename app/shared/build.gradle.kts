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

import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget

plugins {
    alias(libs.plugins.aboutlibraries)
    alias(libs.plugins.timbre.kmp.library.android)
    alias(libs.plugins.timbre.kmp.compose)
    alias(libs.plugins.timbre.di)
}

aboutLibraries {
    export {
        outputFile.set(
            rootProject.file(
                "core/resources/src/commonMain/composeResources/files/aboutlibraries.json",
            ),
        )
    }
}

kotlin {
    targets.withType<KotlinNativeTarget>().configureEach {
        binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    android {
        withDeviceTestBuilder { sourceSetTreeName = "test" }
            .configure { instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner" }
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:audio"))
            api(project(":core:common"))
            api(project(":core:database"))
            api(project(":core:designsystem"))
            api(project(":core:i18n"))
            api(project(":core:model"))
            api(project(":core:navigation"))
            api(project(":core:network"))
            api(project(":core:preferences"))
            api(project(":core:resources"))
            api(project(":core:source"))
            api(project(":core:ui"))
            api(project(":data:library"))
            api(project(":data:lyrics"))
            api(project(":data:playback"))
            api(project(":data:radio"))
            api(project(":data:server"))
            api(project(":domain:library"))
            api(project(":domain:lyrics"))
            api(project(":domain:playback"))
            api(project(":domain:radio"))
            api(project(":domain:server"))
            api(project(":extension-api"))
            api(project(":feature:detail"))
            api(project(":feature:home"))
            api(project(":feature:library"))
            api(project(":feature:player"))
            api(project(":feature:radio"))
            api(project(":feature:search"))
            api(project(":feature:settings"))
            api(project(":source:jellyfin"))
            api(project(":source:local"))
            api(project(":source:opensubsonic"))
            api(project(":source:plex"))
            api(project(":source:radio"))
            api(libs.coil.compose)
            api(libs.metrox.viewmodel)
            implementation(libs.bundles.lifecycle.compose)
            implementation(libs.coil.network.ktor3)
            implementation(libs.metrox.viewmodel.compose)
        }
        jvmTest.dependencies {
            implementation(libs.ktor.client.mock)
            implementation(libs.sqldelight.sqlite.driver)
        }
        getByName("androidDeviceTest").dependencies { implementation(libs.androidx.testRunner) }
    }
}
