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
    })
