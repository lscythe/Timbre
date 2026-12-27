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

plugins { alias(libs.plugins.timbre.kmp.library) }

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":domain:server"))
            implementation(project(":core:database"))
            implementation(project(":core:network"))
            implementation(project(":core:preferences"))
            implementation(project(":core:source"))
            implementation(project(":extension-api"))
            implementation(project(":source:opensubsonic"))
            implementation(project(":source:jellyfin"))
            implementation(project(":source:plex"))
            implementation(libs.bundles.sqldelight.common)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.serialization.json)
        }

        jvmTest.dependencies {
            implementation(project(":data:library"))
            implementation(libs.ktor.client.mock)
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}
