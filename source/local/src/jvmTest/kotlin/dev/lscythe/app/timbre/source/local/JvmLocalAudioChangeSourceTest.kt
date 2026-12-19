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

package dev.lscythe.app.timbre.source.local

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import java.io.File
import java.nio.file.Files
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

private const val AWAIT_TIMEOUT_MS = 30_000L
private const val RETRY_INTERVAL_MS = 300L
private const val QUIET_WINDOW_MS = 11_000L
private const val WATCHER_THREADS = 4

class JvmLocalAudioChangeSourceTest :
    FunSpec({
        lateinit var tempDir: File
        val watcherDispatcher =
            Executors.newFixedThreadPool(WATCHER_THREADS).asCoroutineDispatcher()

        afterSpec { watcherDispatcher.close() }

        beforeTest { tempDir = Files.createTempDirectory("timbre-change-source-test").toFile() }

        afterTest { tempDir.deleteRecursively() }

        fun folder(name: String): File = File(tempDir, name).apply { mkdirs() }

        fun newSource(
            folders: Flow<List<String>>,
            defaultMusicDir: File? = null,
        ) =
            JvmLocalAudioChangeSource(
                folders = folders,
                defaultMusicDir = defaultMusicDir,
                ioDispatcher = watcherDispatcher,
            )

        test("creating an audio file in a watched folder emits a change") {
            runBlocking {
                val music = folder("music")
                val received = Channel<Unit>(Channel.UNLIMITED)
                val scope = CoroutineScope(watcherDispatcher)
                scope.launch {
                    newSource(flowOf(listOf(music.absolutePath))).changes.collect {
                        received.send(Unit)
                    }
                }

                awaitChangeAfterCreating(received) { index -> File(music, "a$index.mp3") }

                scope.cancel()
            }
        }

        test("a file inside a newly created subfolder emits a change") {
            runBlocking {
                val music = folder("music")
                val received = Channel<Unit>(Channel.UNLIMITED)
                val scope = CoroutineScope(watcherDispatcher)
                scope.launch {
                    newSource(flowOf(listOf(music.absolutePath))).changes.collect {
                        received.send(Unit)
                    }
                }
                val album = File(music, "album").apply { mkdirs() }
                awaitQuiet(received)

                awaitChangeAfterCreating(received) { index -> File(album, "b$index.flac") }

                scope.cancel()
            }
        }

        test("the default music folder is watched when no folders are configured") {
            runBlocking {
                val music = folder("default-music")
                val received = Channel<Unit>(Channel.UNLIMITED)
                val scope = CoroutineScope(watcherDispatcher)
                scope.launch {
                    newSource(flowOf(emptyList()), defaultMusicDir = music).changes.collect {
                        received.send(Unit)
                    }
                }

                awaitChangeAfterCreating(received) { index -> File(music, "c$index.wav") }

                scope.cancel()
            }
        }

        test("changing the folder list switches what is watched") {
            runBlocking {
                val first = folder("first")
                val second = folder("second")
                val folders = MutableStateFlow(listOf(first.absolutePath))
                val received = Channel<Unit>(Channel.UNLIMITED)
                val scope = CoroutineScope(watcherDispatcher)
                scope.launch { newSource(folders).changes.collect { received.send(Unit) } }
                awaitChangeAfterCreating(received) { index -> File(first, "d$index.mp3") }

                generateSequence { received.tryReceive().getOrNull() }.count()
                folders.value = listOf(second.absolutePath)
                awaitChangeAfterCreating(received) { index -> File(second, "e$index.mp3") }
                awaitQuiet(received)
                File(first, "ignored.mp3").writeText("x")

                withTimeoutOrNull(QUIET_WINDOW_MS) { received.receive() } shouldBe null

                scope.cancel()
            }
        }
    })

private suspend fun awaitChangeAfterCreating(
    received: Channel<Unit>,
    nextFile: (Int) -> File,
) {
    val outcome =
        withTimeoutOrNull(AWAIT_TIMEOUT_MS) {
            var index = 0
            var change: Unit? = null
            while (change == null) {
                nextFile(index++).writeText("x")
                change = withTimeoutOrNull(RETRY_INTERVAL_MS) { received.receive() }
                if (change == null) delay(RETRY_INTERVAL_MS)
            }
            change
        }
    outcome shouldBe Unit
}

private suspend fun awaitQuiet(received: Channel<Unit>) {
    do {
        val change = withTimeoutOrNull(QUIET_WINDOW_MS) { received.receive() }
    } while (change != null)
}
