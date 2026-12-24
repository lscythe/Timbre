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

package dev.lscythe.app.timbre.data.library

import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.source.NoOpExternalExtensionLoader
import dev.lscythe.app.timbre.core.source.SourceRegistry
import dev.lscythe.app.timbre.extension.api.MusicSource
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest

class SourceRemovalDuringSyncTest :
    FunSpec({
        test("stops a scan that is still running when its source is removed") {
            runTest {
                val dynamicSourceId = SourceId("builtin.opensubsonic.srv-1")
                val scanStarted = CompletableDeferred<Unit>()
                var isScanCancelled = false
                val remoteSource =
                    fakeCatalogSource(id = dynamicSourceId.value) {
                        scanStarted.complete(Unit)
                        try {
                            awaitCancellation()
                        } finally {
                            isScanCancelled = true
                        }
                    }
                val dynamicSources = MutableStateFlow<List<MusicSource>>(listOf(remoteSource))
                val repo =
                    DefaultLibraryRepository(
                        database = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()),
                        sourceRegistry =
                            SourceRegistry(
                                builtInSources = emptySet(),
                                externalExtensionLoader = NoOpExternalExtensionLoader,
                                scope = backgroundScope,
                                dynamicSources = dynamicSources,
                            ),
                        dispatchers = testDispatchers(),
                    )

                val syncJob = async { repo.syncSource(dynamicSourceId) }
                scanStarted.await()
                dynamicSources.value = emptyList()
                testScheduler.runCurrent()

                isScanCancelled shouldBe true
                syncJob.await().shouldBeLeft().shouldBeInstanceOf<AppError.Source.NotFound>()
            }
        }
    })
