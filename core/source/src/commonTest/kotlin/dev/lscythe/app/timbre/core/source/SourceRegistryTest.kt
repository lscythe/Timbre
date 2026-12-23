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

package dev.lscythe.app.timbre.core.source

import arrow.core.Either
import arrow.core.right
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.LocalSourceId
import dev.lscythe.app.timbre.core.model.SongPreference
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.extension.api.ExtensionCapability
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ExtensionManifest
import dev.lscythe.app.timbre.extension.api.MusicSource
import dev.lscythe.app.timbre.extension.api.SourceAudioQuality
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import io.kotest.assertions.arrow.core.shouldBeLeft
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SourceRegistryTest :
    FunSpec({
        fun fakeSource(
            id: String,
            isBuiltIn: Boolean,
            name: String = id,
        ): MusicSource =
            object : MusicSource {
                override val manifest =
                    ExtensionManifest(
                        id = id,
                        name = name,
                        version = "1.0.0",
                        author = "Test",
                        capabilities = setOf(ExtensionCapability.STREAM_AUDIO),
                        isBuiltIn = isBuiltIn,
                    )

                override suspend fun search(
                    query: String,
                    limit: Int,
                ): Either<ExtensionError, List<SourceTrack>> = emptyList<SourceTrack>().right()

                override suspend fun resolveStreams(
                    providerTrackId: String,
                    requestedQuality: SourceAudioQuality,
                ): Either<ExtensionError, List<StreamCandidate>> =
                    emptyList<StreamCandidate>().right()
            }

        test("combines built-in and external sources while preventing external ID override") {
            runTest {
                val externalFlow =
                    MutableStateFlow(
                        listOf(
                            fakeSource("builtin.local", isBuiltIn = false),
                            fakeSource("ext.demo", isBuiltIn = false),
                        ),
                    )
                val loader =
                    object : ExternalExtensionLoader {
                        override val isSupported: Boolean = true
                        override val externalSources: StateFlow<List<MusicSource>> = externalFlow
                    }
                val registry =
                    SourceRegistry(
                        builtInSources = setOf(fakeSource("builtin.local", isBuiltIn = true)),
                        externalExtensionLoader = loader,
                        scope = backgroundScope,
                    )

                registry.sources.value
                    .map { it.manifest.id }
                    .shouldContainExactly(
                        "builtin.local",
                        "ext.demo",
                    )
                val local = registry.findById(SourceId("builtin.local")).shouldBeRight()
                local.manifest.isBuiltIn shouldBe true
                registry.findById(SourceId("missing")).shouldBeLeft()
            }
        }

        test("reactively updates dynamic sources with static > dynamic > external precedence") {
            runTest {
                val dynamicFlow = MutableStateFlow<List<MusicSource>>(emptyList())
                val externalFlow =
                    MutableStateFlow(
                        listOf(
                            fakeSource("builtin.local", isBuiltIn = false, name = "External Local"),
                            fakeSource(
                                "opensubsonic:srv-1",
                                isBuiltIn = false,
                                name = "External Subsonic",
                            ),
                            fakeSource("ext.only", isBuiltIn = false, name = "External Only"),
                        ),
                    )
                val loader =
                    object : ExternalExtensionLoader {
                        override val isSupported: Boolean = true
                        override val externalSources: StateFlow<List<MusicSource>> = externalFlow
                    }
                val registry =
                    SourceRegistry(
                        builtInSources =
                            setOf(
                                fakeSource(
                                    "builtin.local",
                                    isBuiltIn = true,
                                    name = "Static Local",
                                ),
                            ),
                        externalExtensionLoader = loader,
                        scope = backgroundScope,
                        dynamicSources = dynamicFlow,
                    )

                registry.sources.value
                    .map { it.manifest.id }
                    .shouldContainExactly("builtin.local", "opensubsonic:srv-1", "ext.only")
                registry
                    .findById(SourceId("opensubsonic:srv-1"))
                    .shouldBeRight()
                    .manifest
                    .name shouldBe "External Subsonic"

                dynamicFlow.value =
                    listOf(
                        fakeSource("builtin.local", isBuiltIn = true, name = "Dynamic Local"),
                        fakeSource(
                            "opensubsonic:srv-1",
                            isBuiltIn = true,
                            name = "Dynamic Subsonic",
                        ),
                        fakeSource(
                            "opensubsonic:srv-2",
                            isBuiltIn = true,
                            name = "Dynamic Subsonic 2",
                        ),
                    )
                runCurrent()

                registry.sources.value
                    .map { it.manifest.id }
                    .shouldContainExactly(
                        "builtin.local",
                        "opensubsonic:srv-1",
                        "opensubsonic:srv-2",
                        "ext.only",
                    )
                registry.findById(SourceId("builtin.local")).shouldBeRight().manifest.name shouldBe
                    "Static Local"
                registry
                    .findById(SourceId("opensubsonic:srv-1"))
                    .shouldBeRight()
                    .manifest
                    .name shouldBe "Dynamic Subsonic"
                registry
                    .findById(SourceId("opensubsonic:srv-2"))
                    .shouldBeRight()
                    .manifest
                    .name shouldBe "Dynamic Subsonic 2"

                dynamicFlow.value = emptyList()
                runCurrent()

                registry.findById(SourceId("opensubsonic:srv-2")).shouldBeLeft()
                registry
                    .findById(SourceId("opensubsonic:srv-1"))
                    .shouldBeRight()
                    .manifest
                    .name shouldBe "External Subsonic"
            }
        }

        test("findById reflects dynamic source updates synchronously without coroutine dispatch") {
            runTest {
                val dynamicFlow = MutableStateFlow<List<MusicSource>>(emptyList())
                val registry =
                    SourceRegistry(
                        builtInSources = setOf(fakeSource("builtin.local", isBuiltIn = true)),
                        externalExtensionLoader = NoOpExternalExtensionLoader,
                        scope = backgroundScope,
                        dynamicSources = dynamicFlow,
                    )

                registry.findById(SourceId("opensubsonic:srv-immediate")).shouldBeLeft()

                dynamicFlow.value =
                    listOf(
                        fakeSource(
                            "opensubsonic:srv-immediate",
                            isBuiltIn = true,
                            name = "Immediate Server",
                        ),
                    )
                // Intentionally do NOT call runCurrent() or yield(): findById must see the new
                // dynamic source synchronously so immediate post-save syncs never race stateIn.
                registry
                    .findById(SourceId("opensubsonic:srv-immediate"))
                    .shouldBeRight()
                    .manifest
                    .name shouldBe "Immediate Server"

                dynamicFlow.value = emptyList()
                registry.findById(SourceId("opensubsonic:srv-immediate")).shouldBeLeft()
            }
        }

        test("orders candidate track sources by provider order then fallback priority") {
            runTest {
                val registry =
                    SourceRegistry(
                        builtInSources = emptySet(),
                        externalExtensionLoader = NoOpExternalExtensionLoader,
                        scope = backgroundScope,
                    )
                val candidates =
                    listOf(
                        TrackSource(SourceId("radio"), "1", "http://a", priority = 1),
                        TrackSource(SourceId("local"), "2", "file://b", priority = 5),
                        TrackSource(SourceId("subsonic"), "3", "http://c", priority = 2),
                        TrackSource(SourceId("other"), "4", "http://d", priority = 0),
                    )
                val ordered =
                    registry.orderTrackSources(
                        candidates = candidates,
                        providerOrder = listOf(SourceId("local"), SourceId("subsonic")),
                        songPreference = SongPreference.LIST_ORDER,
                    )

                ordered
                    .map(TrackSource::sourceId)
                    .shouldContainExactly(
                        SourceId("local"),
                        SourceId("subsonic"),
                        SourceId("other"),
                        SourceId("radio"),
                    )
            }
        }

        fun orderedIds(
            registry: SourceRegistry,
            providerOrder: List<SourceId>,
            songPreference: SongPreference,
        ): List<String> =
            registry
                .orderTrackSources(
                    candidates =
                        listOf(
                            TrackSource(LocalSourceId, "1", "file://a", priority = 0),
                            TrackSource(SourceId("unlisted"), "2", "http://b", priority = 1),
                            TrackSource(SourceId("listed"), "3", "http://c", priority = 2),
                        ),
                    providerOrder = providerOrder,
                    songPreference = songPreference,
                )
                .map { it.sourceId.value }

        test("list order and best quality keep local files last unless they are listed") {
            runTest {
                val registry =
                    SourceRegistry(emptySet(), NoOpExternalExtensionLoader, backgroundScope)

                listOf(SongPreference.LIST_ORDER, SongPreference.BEST_QUALITY).forEach { preference
                    ->
                    orderedIds(registry, emptyList(), preference)
                        .shouldContainExactly("unlisted", "listed", "builtin.local")
                    orderedIds(registry, listOf(SourceId("listed")), preference)
                        .shouldContainExactly("listed", "unlisted", "builtin.local")
                    orderedIds(registry, listOf(LocalSourceId, SourceId("listed")), preference)
                        .shouldContainExactly("builtin.local", "listed", "unlisted")
                }
            }
        }

        test("on phone puts local files first and keeps list order for the rest") {
            runTest {
                val registry =
                    SourceRegistry(emptySet(), NoOpExternalExtensionLoader, backgroundScope)

                orderedIds(
                        registry,
                        listOf(SourceId("listed"), LocalSourceId),
                        SongPreference.ON_PHONE,
                    )
                    .shouldContainExactly("builtin.local", "listed", "unlisted")
            }
        }

        test("maps AudioQuality and SourceAudioQuality exhaustively") {
            AudioQuality.entries.forEach { quality ->
                quality.toSourceQuality().toDomainQuality() shouldBe quality
            }
        }
    })
