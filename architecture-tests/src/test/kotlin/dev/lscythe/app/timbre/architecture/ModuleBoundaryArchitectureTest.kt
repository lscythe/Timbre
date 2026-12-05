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
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty

class ModuleBoundaryArchitectureTest :
    FunSpec({
        context("standalone and leaf modules") {
            test("extension-api has zero internal Gradle dependencies and no core or UI imports") {
                ArchitectureScopes.gradleProjectDependencies("extension-api").shouldBeEmpty()

                val files = ArchitectureScopes.productionFilesIn("extension-api")
                files.shouldNotBeEmpty()
                files.assertFalse { file ->
                    file.hasForbiddenImport(
                        listOf(
                            "dev.lscythe.app.timbre.core",
                            "dev.lscythe.app.timbre.feature",
                            "dev.lscythe.app.timbre.di",
                            "dev.lscythe.app.timbre.ui",
                            "android",
                            "androidx",
                            "org.jetbrains.compose",
                            "com.materialkolor",
                            "app.cash.sqldelight",
                            "dev.zacsweers.metro",
                        ),
                    )
                }
            }

            test("core:common has zero internal Gradle dependencies and no other module imports") {
                ArchitectureScopes.gradleProjectDependencies("core/common").shouldBeEmpty()

                val files = ArchitectureScopes.productionFilesIn("core/common")
                files.shouldNotBeEmpty()
                files.assertFalse { file ->
                    file.hasForbiddenImport(
                        listOf(
                            "dev.lscythe.app.timbre.core.model",
                            "dev.lscythe.app.timbre.core.database",
                            "dev.lscythe.app.timbre.core.preferences",
                            "dev.lscythe.app.timbre.core.navigation",
                            "dev.lscythe.app.timbre.core.designsystem",
                            "dev.lscythe.app.timbre.core.resources",
                            "dev.lscythe.app.timbre.core.source",
                            "dev.lscythe.app.timbre.extension",
                            "dev.lscythe.app.timbre.feature",
                            "dev.lscythe.app.timbre.di",
                            "dev.lscythe.app.timbre.ui",
                            "androidx.compose",
                            "org.jetbrains.compose",
                        ),
                    )
                }
            }

            test("core:model remains pure KMP with zero internal or framework dependencies") {
                ArchitectureScopes.gradleProjectDependencies("core/model").shouldBeEmpty()

                val files = ArchitectureScopes.productionFilesIn("core/model")
                files.shouldNotBeEmpty()
                files.assertFalse { file ->
                    file.hasForbiddenImport(
                        listOf(
                            "dev.lscythe.app.timbre.core.common",
                            "dev.lscythe.app.timbre.core.database",
                            "dev.lscythe.app.timbre.core.preferences",
                            "dev.lscythe.app.timbre.core.navigation",
                            "dev.lscythe.app.timbre.core.designsystem",
                            "dev.lscythe.app.timbre.core.resources",
                            "dev.lscythe.app.timbre.core.source",
                            "dev.lscythe.app.timbre.extension",
                            "dev.lscythe.app.timbre.feature",
                            "dev.lscythe.app.timbre.di",
                            "dev.lscythe.app.timbre.ui",
                            "android",
                            "androidx",
                            "org.jetbrains.compose",
                            "com.materialkolor",
                            "app.cash.sqldelight",
                            "dev.zacsweers.metro",
                        ),
                    )
                }
            }
        }

        context("core layer boundaries") {
            test("core:database, core:preferences, and core:source never depend on Compose or UI") {
                val nonUiCoreModules = listOf("core/database", "core/preferences", "core/source")
                nonUiCoreModules.forEach { modulePath ->
                    val projectDeps = ArchitectureScopes.gradleProjectDependencies(modulePath)
                    projectDeps
                        .filter { it == ":core:designsystem" || it == ":core:resources" }
                        .shouldBeEmpty()

                    val files = ArchitectureScopes.productionFilesIn(modulePath)
                    files.shouldNotBeEmpty()
                    files.assertFalse { file ->
                        file.hasForbiddenImport(
                            listOf(
                                "androidx.compose",
                                "org.jetbrains.compose",
                                "com.materialkolor",
                                "dev.lscythe.app.timbre.core.designsystem",
                                "dev.lscythe.app.timbre.core.resources",
                            ),
                        )
                    }
                }
            }

            test("core:navigation remains DI-agnostic without Metro imports") {
                val files = ArchitectureScopes.productionFilesIn("core/navigation")
                files.shouldNotBeEmpty()
                files.assertFalse { file ->
                    file.hasForbiddenImport(listOf("dev.zacsweers.metro"))
                }
            }

            test("no core module depends on app or feature modules") {
                val coreModules = ArchitectureScopes.discoverModulesUnder("core")
                coreModules.shouldNotBeEmpty()
                coreModules.forEach { modulePath ->
                    val projectDeps = ArchitectureScopes.gradleProjectDependencies(modulePath)
                    projectDeps
                        .filter { it.startsWith(":app:") || it.startsWith(":feature:") }
                        .shouldBeEmpty()
                }

                val coreFiles = ArchitectureScopes.productionFilesIn("core")
                coreFiles.shouldNotBeEmpty()
                coreFiles.assertFalse { file ->
                    file.hasForbiddenImport(
                        listOf(
                            "dev.lscythe.app.timbre.di",
                            "dev.lscythe.app.timbre.ui",
                            "dev.lscythe.app.timbre.feature",
                        ),
                    )
                }
            }

            test("feature modules never depend on other feature modules") {
                val featureModules = ArchitectureScopes.discoverModulesUnder("feature")
                featureModules.forEach { modulePath ->
                    val projectDeps = ArchitectureScopes.gradleProjectDependencies(modulePath)
                    projectDeps.filter { it.startsWith(":feature:") }.shouldBeEmpty()
                }
            }
        }
    })
