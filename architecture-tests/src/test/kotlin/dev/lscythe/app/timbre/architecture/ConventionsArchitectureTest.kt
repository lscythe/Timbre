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

import com.lemonappdev.konsist.api.ext.list.withAnnotationNamed
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldNotBeEmpty

class ConventionsArchitectureTest :
    FunSpec({
        test("Metro @BindingContainer declarations with @Provides must not be interfaces") {
            val interfaces =
                ArchitectureScopes.productionFiles
                    .flatMap { it.interfaces() }
                    .withAnnotationNamed("BindingContainer")

            interfaces.assertFalse { koInterface ->
                koInterface.functions(includeNested = false).any {
                    it.hasAnnotationWithName("Provides")
                } ||
                    koInterface.properties(includeNested = false).any {
                        it.hasAnnotationWithName("Provides")
                    }
            }
        }

        test("Compose adaptive code uses currentWindowAdaptiveInfoV2 instead of deprecated v1") {
            val files = ArchitectureScopes.productionFiles
            files.shouldNotBeEmpty()
            files.assertFalse { file ->
                file.hasForbiddenImport(
                    listOf("androidx.compose.material3.adaptive.currentWindowAdaptiveInfo"),
                )
            }
        }

        test("unit tests use BehaviorSpec for ViewModels and FunSpec for everything else") {
            val unitTestFiles =
                ArchitectureScopes.testFiles.filterNot { file ->
                    val path = file.path.replace('\\', '/')
                    path.contains("/src/androidDeviceTest/") || path.contains("/src/androidTest/")
                }
            unitTestFiles.shouldNotBeEmpty()
            unitTestFiles.assertFalse { file ->
                file.hasForbiddenImport(listOf("org.junit.Test", "kotlin.test.Test"))
            }

            val unitTestClasses =
                unitTestFiles.flatMap { it.classes() }.filter { it.name.endsWith("Test") }
            unitTestClasses.shouldNotBeEmpty()

            unitTestClasses
                .filter { it.name.endsWith("ViewModelTest") }
                .assertTrue { koClass -> koClass.hasParentWithName("BehaviorSpec") }

            unitTestClasses
                .filterNot { it.name.endsWith("ViewModelTest") }
                .assertTrue { koClass -> koClass.hasParentWithName("FunSpec") }
        }

        test("UI models (*Ui and *UiState) in core:ui and feature modules are Compose-stable") {
            val uiModelClasses =
                (ArchitectureScopes.productionFilesIn("core/ui") +
                        ArchitectureScopes.productionFilesIn("feature"))
                    .flatMap { it.classes() }
                    .filter { koClass ->
                        koClass.name.endsWith("Ui") || koClass.name.endsWith("UiState")
                    }

            uiModelClasses.shouldNotBeEmpty()
            uiModelClasses.assertTrue { koClass ->
                koClass.hasAnnotationWithName("Immutable") ||
                    koClass.hasAnnotationWithName("Stable")
            }
        }

        test(
            "screens, sheets, and core:ui composables take UI models, not domain entities",
        ) {
            val forbiddenDomainModelImports =
                listOf(
                    "dev.lscythe.app.timbre.core.model.Track",
                    "dev.lscythe.app.timbre.core.model.Album",
                    "dev.lscythe.app.timbre.core.model.Artist",
                    "dev.lscythe.app.timbre.core.model.AudioStreamInfo",
                    "dev.lscythe.app.timbre.core.model.PlaybackState",
                    "dev.lscythe.app.timbre.core.model.PlaybackQueue",
                )
            val uiFiles =
                ArchitectureScopes.productionFilesIn("core/ui").filterNot { file ->
                    file.path.replace('\\', '/').contains("/core/ui/model/")
                } +
                    ArchitectureScopes.productionFilesIn("feature").filter { file ->
                        val name = file.name
                        name.endsWith("Screen") ||
                            name.endsWith("Sheet") ||
                            name.endsWith("Bar") ||
                            name.endsWith("UiState")
                    }

            uiFiles.shouldNotBeEmpty()
            uiFiles.assertFalse { file ->
                file.imports.any { importDecl -> importDecl.name in forbiddenDomainModelImports }
            }
        }
    })
