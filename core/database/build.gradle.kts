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
    alias(libs.plugins.timbre.di)
    alias(libs.plugins.sqldelight)
}

sqldelight {
    databases {
        create("TimbreDatabase") {
            packageName.set("dev.lscythe.app.timbre.core.database")
            dialect("app.cash.sqldelight:sqlite-3-38-dialect:${libs.versions.sqldelight.get()}")
        }
    }
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            api(project(":core:model"))
            api(libs.bundles.sqldelight.common)
        }
        androidMain.dependencies { implementation(libs.sqldelight.android.driver) }
        jvmMain.dependencies { implementation(libs.sqldelight.sqlite.driver) }
        iosMain.dependencies { implementation(libs.sqldelight.native.driver) }
    }
}
