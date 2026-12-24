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
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:designsystem"))
            api(project(":core:i18n"))
            api(project(":core:model"))
            api(libs.bundles.appstate)
            api(libs.coil.compose)
            api(libs.okio)
            implementation(project(":core:resources"))
            implementation(libs.androidx.datastore.core.okio)
            implementation(libs.kotlinx.serialization.json)
        }

        androidMain.dependencies {
            api(libs.androidx.metrics.performance)
        }
    }
}
