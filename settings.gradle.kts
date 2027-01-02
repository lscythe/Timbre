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

rootProject.name = "Timbre"

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

// Applications
include(
    ":app:android",
    ":app:desktop",
    ":app:shared",
)

// Core
include(
    ":core:audio",
    ":core:common",
    ":core:database",
    ":core:designsystem",
    ":core:i18n",
    ":core:model",
    ":core:navigation",
    ":core:network",
    ":core:preferences",
    ":core:resources",
    ":core:source",
    ":core:ui",
)

// Domain
include(
    ":domain:library",
    ":domain:lyrics",
    ":domain:playback",
    ":domain:radio",
    ":domain:server",
)

// Data
include(
    ":data:library",
    ":data:lyrics",
    ":data:playback",
    ":data:radio",
    ":data:server",
)

// Extension API
include(":extension-api")

// Sources
include(
    ":source:jellyfin",
    ":source:local",
    ":source:opensubsonic",
    ":source:plex",
    ":source:radio",
)

// Features
include(
    ":feature:detail",
    ":feature:home",
    ":feature:library",
    ":feature:player",
    ":feature:radio",
    ":feature:search",
    ":feature:settings",
)

// Architecture & Verification
include(
    ":architecture-tests",
    ":benchmarks",
)
