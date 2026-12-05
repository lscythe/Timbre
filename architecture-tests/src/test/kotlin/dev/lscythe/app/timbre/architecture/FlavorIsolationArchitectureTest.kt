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

package dev.lscythe.app.timbre.architecture

import com.lemonappdev.konsist.api.verify.assertFalse
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldNotBeEmpty

private val PlaystoreOnlySdkPrefixes =
    listOf(
        "com.google.android.gms",
        "com.google.firebase",
        "com.google.android.play",
        "io.sentry",
    )

private val DynamicClassLoadingPrefixes =
    listOf(
        "dalvik.system.DexClassLoader",
        "dalvik.system.PathClassLoader",
        "dalvik.system.InMemoryDexClassLoader",
        "java.net.URLClassLoader",
    )

class FlavorIsolationArchitectureTest :
    FunSpec({
        test("Android foss sources never import Play Services, Firebase, Play Core, or Sentry") {
            val files = ArchitectureScopes.productionFilesIn("app/android/src/foss")
            files.shouldNotBeEmpty()
            files.assertFalse { file -> file.hasForbiddenImport(PlaystoreOnlySdkPrefixes) }
        }

        test("Desktop sources never import Play Services, Firebase, Play Core, or Sentry") {
            val files = ArchitectureScopes.productionFilesIn("app/desktop")
            files.shouldNotBeEmpty()
            files.assertFalse { file -> file.hasForbiddenImport(PlaystoreOnlySdkPrefixes) }
        }

        test("shared, core, and extension-api sources never directly import proprietary SDKs") {
            val sharedAndCoreFiles =
                ArchitectureScopes.productionFilesIn("app/shared") +
                    ArchitectureScopes.productionFilesIn("core") +
                    ArchitectureScopes.productionFilesIn("extension-api")
            sharedAndCoreFiles.shouldNotBeEmpty()
            sharedAndCoreFiles.assertFalse { file ->
                file.hasForbiddenImport(PlaystoreOnlySdkPrefixes)
            }
        }

        test("Android playstore sources never import dynamic extension class loaders") {
            val files = ArchitectureScopes.productionFilesIn("app/android/src/playstore")
            files.shouldNotBeEmpty()
            files.assertFalse { file -> file.hasForbiddenImport(DynamicClassLoadingPrefixes) }
        }
    })
