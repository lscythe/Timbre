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

package dev.lscythe.app.timbre.feature.library

import dev.lscythe.app.timbre.domain.library.collection.CollectionEntry
import dev.lscythe.app.timbre.domain.library.collection.LibraryCollectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeLibraryCollectionRepository(
    saved: List<CollectionEntry> = emptyList(),
    downloads: List<CollectionEntry> = emptyList(),
    deviceFiles: List<CollectionEntry> = emptyList(),
) : LibraryCollectionRepository {
    val savedEntries = MutableStateFlow(saved)
    val downloadEntries = MutableStateFlow(downloads)
    val deviceFileEntries = MutableStateFlow(deviceFiles)

    override fun observeSavedCollection(): Flow<List<CollectionEntry>> = savedEntries

    override fun observeDownloads(): Flow<List<CollectionEntry>> = downloadEntries

    override fun observeDeviceFiles(): Flow<List<CollectionEntry>> = deviceFileEntries
}
