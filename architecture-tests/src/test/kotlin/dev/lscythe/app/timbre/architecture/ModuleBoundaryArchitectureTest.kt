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
import java.io.File

private val NonUiCoreModules =
    listOf("core/database", "core/preferences", "core/source", "core/audio", "core/network")

private val DomainAllowedProjectDeps = setOf(":core:common", ":core:model")

private val DomainForbiddenImports =
    listOf(
        "android",
        "androidx",
        "org.jetbrains.compose",
        "com.materialkolor",
        "app.cash.sqldelight",
        "dev.zacsweers.metro",
        "dev.lscythe.app.timbre.core.audio",
        "dev.lscythe.app.timbre.core.database",
        "dev.lscythe.app.timbre.core.network",
        "dev.lscythe.app.timbre.core.preferences",
        "dev.lscythe.app.timbre.core.source",
        "dev.lscythe.app.timbre.core.designsystem",
        "dev.lscythe.app.timbre.core.i18n",
        "dev.lscythe.app.timbre.core.ui",
        "dev.lscythe.app.timbre.core.resources",
        "dev.lscythe.app.timbre.extension",
        "dev.lscythe.app.timbre.data",
        "dev.lscythe.app.timbre.feature",
        "dev.lscythe.app.timbre.di",
        "dev.lscythe.app.timbre.ui",
    )

private val FeatureForbiddenImports =
    listOf(
        "dev.lscythe.app.timbre.data",
        "dev.lscythe.app.timbre.core.audio",
        "dev.lscythe.app.timbre.core.database",
        "dev.lscythe.app.timbre.core.network",
        "dev.lscythe.app.timbre.core.source",
    )

private val NonUiForbiddenProjectDeps =
    setOf(":core:designsystem", ":core:i18n", ":core:ui", ":core:resources")

private val NonUiForbiddenImports =
    listOf(
        "androidx.compose",
        "org.jetbrains.compose",
        "com.materialkolor",
        "dev.lscythe.app.timbre.core.designsystem",
        "dev.lscythe.app.timbre.core.i18n",
        "dev.lscythe.app.timbre.core.ui",
        "dev.lscythe.app.timbre.core.resources",
    )

private val DesignSystemForbiddenImports =
    listOf(
        "io.coil3",
        "androidx.metrics",
        "androidx.appstate",
        "dev.lscythe.app.timbre.core.ui",
    )

private val SourceForbiddenProjectDeps =
    setOf(":core:database", ":core:designsystem", ":core:i18n", ":core:ui", ":core:resources")

private val SourceForbiddenImports =
    NonUiForbiddenImports +
        listOf(
            "dev.lscythe.app.timbre.core.database",
            "dev.lscythe.app.timbre.di",
            "dev.lscythe.app.timbre.ui",
            "dev.lscythe.app.timbre.feature",
        )

private val DataForbiddenImports =
    NonUiForbiddenImports +
        listOf(
            "dev.lscythe.app.timbre.feature",
            "dev.lscythe.app.timbre.di",
            "dev.lscythe.app.timbre.ui",
        )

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
                            "dev.lscythe.app.timbre.core.i18n",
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
                            "dev.lscythe.app.timbre.core.i18n",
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

            test(
                "core:i18n is a leaf module with no internal or non-i18n framework dependencies",
            ) {
                ArchitectureScopes.gradleProjectDependencies("core/i18n").shouldBeEmpty()

                val files = ArchitectureScopes.productionFilesIn("core/i18n")
                files.shouldNotBeEmpty()
                files.assertFalse { file ->
                    file.imports.any { koImport ->
                        koImport.name.startsWith("dev.lscythe.app.timbre.") &&
                            koImport.name != "dev.lscythe.app.timbre.core.i18n" &&
                            !koImport.name.startsWith("dev.lscythe.app.timbre.core.i18n.")
                    } ||
                        file.hasForbiddenImport(
                            listOf(
                                "dev.zacsweers.metro",
                                "app.cash.sqldelight",
                                "io.coil3",
                                "com.materialkolor",
                            ),
                        )
                }
            }
        }

        context("core layer boundaries") {
            test("non-UI core modules never depend on Compose or UI modules") {
                val existingModules = NonUiCoreModules.filter { modulePath ->
                    File(ArchitectureScopes.rootDir, modulePath).exists()
                }
                existingModules.shouldNotBeEmpty()
                existingModules.forEach { modulePath ->
                    val projectDeps = ArchitectureScopes.gradleProjectDependencies(modulePath)
                    projectDeps.filter { it in NonUiForbiddenProjectDeps }.shouldBeEmpty()

                    val files = ArchitectureScopes.productionFilesIn(modulePath)
                    files.shouldNotBeEmpty()
                    files.assertFalse { file -> file.hasForbiddenImport(NonUiForbiddenImports) }
                }
            }

            test("core:designsystem never depends on core:ui or UI-layer libraries") {
                val projectDeps = ArchitectureScopes.gradleProjectDependencies("core/designsystem")
                projectDeps.filter { it == ":core:ui" }.shouldBeEmpty()

                val files = ArchitectureScopes.productionFilesIn("core/designsystem")
                files.shouldNotBeEmpty()
                files.assertFalse { file ->
                    file.hasForbiddenImport(DesignSystemForbiddenImports)
                }
            }

            test("core:navigation remains DI-agnostic without Metro imports") {
                val files = ArchitectureScopes.productionFilesIn("core/navigation")
                files.shouldNotBeEmpty()
                files.assertFalse { file ->
                    file.hasForbiddenImport(listOf("dev.zacsweers.metro"))
                }
            }

            test("no core module depends on app, feature, domain, or data modules") {
                val coreModules = ArchitectureScopes.discoverModulesUnder("core")
                coreModules.shouldNotBeEmpty()
                coreModules.forEach { modulePath ->
                    val projectDeps = ArchitectureScopes.gradleProjectDependencies(modulePath)
                    projectDeps
                        .filter { dep ->
                            listOf(":app:", ":feature:", ":domain:", ":data:").any(dep::startsWith)
                        }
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
                            "dev.lscythe.app.timbre.domain",
                            "dev.lscythe.app.timbre.data",
                        ),
                    )
                }
            }

            test("source modules never depend on database, UI, app, or feature layers") {
                val sourceModules = ArchitectureScopes.discoverModulesUnder("source")
                sourceModules.forEach { modulePath ->
                    val projectDeps = ArchitectureScopes.gradleProjectDependencies(modulePath)
                    projectDeps
                        .filter { dep ->
                            dep in SourceForbiddenProjectDeps ||
                                dep.startsWith(":app:") ||
                                dep.startsWith(":feature:")
                        }
                        .shouldBeEmpty()

                    val files = ArchitectureScopes.productionFilesIn(modulePath)
                    files.shouldNotBeEmpty()
                    files.assertFalse { file -> file.hasForbiddenImport(SourceForbiddenImports) }
                }
            }

            test("feature modules never depend on other feature modules") {
                val featureModules = ArchitectureScopes.discoverModulesUnder("feature")
                featureModules.forEach { modulePath ->
                    val projectDeps = ArchitectureScopes.gradleProjectDependencies(modulePath)
                    projectDeps.filter { it.startsWith(":feature:") }.shouldBeEmpty()
                }
            }

            test("feature production code reaches data only through domain") {
                val files = ArchitectureScopes.productionFilesIn("feature")
                files.shouldNotBeEmpty()
                files.assertFalse { file -> file.hasForbiddenImport(FeatureForbiddenImports) }
            }
        }

        context("domain and data layers") {
            test("domain modules depend only on core:common, core:model, and other domains") {
                val domainModules = ArchitectureScopes.discoverModulesUnder("domain")
                domainModules.shouldNotBeEmpty()
                domainModules.forEach { modulePath ->
                    ArchitectureScopes.gradleProjectDependencies(modulePath)
                        .filterNot { dep ->
                            dep in DomainAllowedProjectDeps || dep.startsWith(":domain:")
                        }
                        .shouldBeEmpty()

                    val files = ArchitectureScopes.productionFilesIn(modulePath)
                    files.shouldNotBeEmpty()
                    files.assertFalse { file -> file.hasForbiddenImport(DomainForbiddenImports) }
                }
            }

            test("data modules never depend on UI, feature, or app layers") {
                val dataModules = ArchitectureScopes.discoverModulesUnder("data")
                dataModules.shouldNotBeEmpty()
                dataModules.forEach { modulePath ->
                    ArchitectureScopes.gradleProjectDependencies(modulePath)
                        .filter { dep ->
                            dep in NonUiForbiddenProjectDeps ||
                                dep.startsWith(":app:") ||
                                dep.startsWith(":feature:")
                        }
                        .shouldBeEmpty()

                    val files = ArchitectureScopes.productionFilesIn(modulePath)
                    files.shouldNotBeEmpty()
                    files.assertFalse { file -> file.hasForbiddenImport(DataForbiddenImports) }
                }
            }
        }
    })
