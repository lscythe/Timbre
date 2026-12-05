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

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.container.KoScope
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import java.io.File

internal object ArchitectureScopes {
    private val projectDependencyRegex = Regex("""project\(\s*"([^"]+)"\s*\)""")

    val rootDir: File by lazy {
        val configured = System.getProperty("timbre.rootDir")
        if (!configured.isNullOrBlank()) {
            File(configured).canonicalFile
        } else {
            generateSequence(File(System.getProperty("user.dir")).canonicalFile) { it.parentFile }
                .firstOrNull { File(it, "settings.gradle.kts").exists() }
                ?: error("Unable to locate repository root containing settings.gradle.kts")
        }
    }

    val projectScope: KoScope by lazy { Konsist.scopeFromProject() }

    val productionFiles: List<KoFileDeclaration> by lazy {
        projectScope.files.filter { file ->
            val path = file.path.replace('\\', '/')
            !path.contains("/build-logic/") &&
                !path.contains("/architecture-tests/") &&
                !path.contains("/build/") &&
                path.contains("/src/") &&
                !isTestPath(path)
        }
    }

    val testFiles: List<KoFileDeclaration> by lazy {
        projectScope.files.filter { file ->
            val path = file.path.replace('\\', '/')
            !path.contains("/build-logic/") &&
                !path.contains("/build/") &&
                path.contains("/src/") &&
                isTestPath(path)
        }
    }

    fun productionFilesIn(modulePrefix: String): List<KoFileDeclaration> {
        val normalizedPrefix = "/${modulePrefix.trim('/')}/"
        return productionFiles.filter { file ->
            file.path.replace('\\', '/').contains(normalizedPrefix)
        }
    }

    fun gradleProjectDependencies(modulePath: String): Set<String> {
        val buildFile = File(rootDir, "$modulePath/build.gradle.kts")
        require(buildFile.exists()) { "Expected Gradle build script at ${buildFile.path}" }
        return projectDependencyRegex
            .findAll(buildFile.readText())
            .map { it.groupValues[1] }
            .toSet()
    }

    fun discoverModulesUnder(parentDir: String): List<String> {
        val directory = File(rootDir, parentDir)
        if (!directory.isDirectory) return emptyList()
        return directory
            .listFiles()
            .orEmpty()
            .asSequence()
            .filter { it.isDirectory && File(it, "build.gradle.kts").exists() }
            .map { "$parentDir/${it.name}" }
            .sorted()
            .toList()
    }

    private fun isTestPath(normalizedPath: String): Boolean =
        normalizedPath.contains("/src/test/") ||
            normalizedPath.contains("/src/commonTest/") ||
            normalizedPath.contains("/src/jvmTest/") ||
            normalizedPath.contains("/src/iosTest/") ||
            normalizedPath.contains("/src/androidHostTest/") ||
            normalizedPath.contains("/src/androidDeviceTest/") ||
            normalizedPath.contains("/src/androidTest/")
}

internal fun KoFileDeclaration.hasForbiddenImport(forbiddenPrefixes: Collection<String>): Boolean =
    imports.any { koImport ->
        forbiddenPrefixes.any { prefix ->
            koImport.name == prefix || koImport.name.startsWith("$prefix.")
        }
    }
