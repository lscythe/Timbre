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
    alias(libs.plugins.timbre.android.application)
    alias(libs.plugins.androidxBaselineProfile)
    alias(libs.plugins.dependencyGuard)
}

dependencies {
    implementation(project(":app:shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.work.runtime.ktx)
    baselineProfile(project(":benchmarks"))
}

android {
    defaultConfig {
        versionCode = 1
        versionName = "1.0"
    }
    bundle {
        language {
            enableSplit = false
        }
    }
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }
}

baselineProfile {
    automaticGenerationDuringBuild = false
    dexLayoutOptimization = true
    mergeIntoMain = false
}

dependencyGuard {
    configuration("playstoreReleaseRuntimeClasspath") {
        modules = true
        allowedFilter = { dep ->
            !dep.contains(":ui-tooling:") &&
                !dep.contains(":ui-tooling-android:") &&
                !dep.contains(":ui-tooling-data") &&
                !dep.contains("extension-loader")
        }
    }
    configuration("fossReleaseRuntimeClasspath") {
        modules = true
        allowedFilter = { dep ->
            !dep.contains(":ui-tooling:") &&
                !dep.contains(":ui-tooling-android:") &&
                !dep.contains(":ui-tooling-data") &&
                !dep.startsWith("com.google.android.gms:") &&
                !dep.startsWith("com.google.firebase:") &&
                !dep.startsWith("com.google.android.play:") &&
                !dep.startsWith("io.sentry:")
        }
    }
}
