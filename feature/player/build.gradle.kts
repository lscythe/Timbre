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

plugins {
    alias(libs.plugins.timbre.kmp.library.android)
    alias(libs.plugins.timbre.kmp.compose)
    alias(libs.plugins.timbre.di)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:navigation"))
            implementation(project(":core:i18n"))
            implementation(project(":core:ui"))
            implementation(project(":core:designsystem"))
            implementation(project(":core:resources"))
            implementation(project(":domain:library"))
            implementation(project(":domain:lyrics"))
            implementation(project(":domain:playback"))
            implementation(project(":domain:radio"))
            implementation(project(":core:preferences"))
            implementation(project(":core:model"))
            implementation(project(":core:common"))
            implementation(libs.bundles.lifecycle.compose)
            implementation(libs.bundles.metrox.viewmodel)
        }

        jvmTest.dependencies {
            implementation(project(":data:library"))
            implementation(project(":data:playback"))
            implementation(project(":core:audio"))
            implementation(project(":core:database"))
            implementation(project(":core:source"))
            implementation(project(":extension-api"))
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}
