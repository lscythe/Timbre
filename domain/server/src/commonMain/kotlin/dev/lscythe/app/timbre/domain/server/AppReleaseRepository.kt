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

package dev.lscythe.app.timbre.domain.server

import arrow.core.Either
import dev.lscythe.app.timbre.core.common.AppError

data class AppRelease(
    val tagName: String,
    val name: String,
    val body: String,
    val htmlUrl: String,
    val publishedAtIso: String,
    val isPrerelease: Boolean,
)

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult

    data class UpdateAvailable(val release: AppRelease) : UpdateCheckResult
}

interface AppReleaseRepository {
    suspend fun fetchReleases(limit: Int = 10): Either<AppError, List<AppRelease>>

    suspend fun checkForUpdate(currentVersion: String): Either<AppError, UpdateCheckResult>
}

fun isNewerReleaseVersion(candidateTag: String, currentVersion: String): Boolean {
    val candidate = parseVersionSegments(candidateTag)
    val current = parseVersionSegments(currentVersion)
    if (candidate.isEmpty() || current.isEmpty()) return false
    val maxLength = maxOf(candidate.size, current.size)
    for (index in 0 until maxLength) {
        val candidatePart = candidate.getOrElse(index) { 0 }
        val currentPart = current.getOrElse(index) { 0 }
        if (candidatePart != currentPart) {
            return candidatePart > currentPart
        }
    }
    return false
}

private fun parseVersionSegments(raw: String): List<Int> {
    val trimmed = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-')
    if (trimmed.isEmpty()) return emptyList()
    return trimmed.split('.').map { segment -> segment.toIntOrNull() ?: return emptyList() }
}
