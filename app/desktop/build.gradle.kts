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

import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.timbre.desktop.application)
    alias(libs.plugins.dependencyGuard)
}

dependencies { implementation(project(":app:shared")) }

compose.desktop {
    application {
        mainClass = "dev.lscythe.app.timbre.MainKt"
        val appVersion = "1.0.0"
        jvmArgs("-Dtimbre.version=$appVersion", "-Dtimbre.build=1")

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "dev.lscythe.app.timbre"
            packageVersion = appVersion

            macOS { iconFile.set(project.file("src/main/resources/icon.icns")) }
            windows { iconFile.set(project.file("src/main/resources/icon.ico")) }
            linux { iconFile.set(project.file("src/main/resources/icon.png")) }
        }
    }
}

dependencyGuard {
    configuration("runtimeClasspath") {
        modules = true
        allowedFilter = { dep ->
            !dep.startsWith("com.google.android.gms:") &&
                !dep.startsWith("com.google.firebase:") &&
                !dep.startsWith("com.google.android.play:") &&
                !dep.startsWith("io.sentry:")
        }
    }
}
