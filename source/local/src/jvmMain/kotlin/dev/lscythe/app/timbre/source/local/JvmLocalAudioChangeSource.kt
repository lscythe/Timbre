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

import java.io.File
import java.io.IOException
import java.nio.file.FileSystems
import java.nio.file.FileVisitResult
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.SimpleFileVisitor
import java.nio.file.StandardWatchEventKinds
import java.nio.file.WatchKey
import java.nio.file.WatchService
import java.nio.file.attribute.BasicFileAttributes
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runInterruptible

internal object JvmLocalScanRoots {
    private const val USER_HOME_PROPERTY = "user.home"
    private const val DEFAULT_MUSIC_DIR_NAME = "Music"

    fun resolve(configuredFolders: List<String>, defaultMusicDir: File?): List<File> {
        val configured = configuredFolders.filter(String::isNotBlank).map(::File)
        return configured.ifEmpty { listOfNotNull(defaultMusicDir) }
    }

    fun defaultMusicDir(): File? =
        System.getProperty(USER_HOME_PROPERTY)?.takeIf(String::isNotBlank)?.let { home ->
            File(home, DEFAULT_MUSIC_DIR_NAME)
        }
}

class JvmLocalAudioChangeSource(
    folders: Flow<List<String>>,
    private val ioDispatcher: CoroutineDispatcher,
    defaultMusicDir: File? = JvmLocalScanRoots.defaultMusicDir(),
) : LocalAudioChangeSource {
    @OptIn(ExperimentalCoroutinesApi::class)
    override val changes: Flow<Unit> =
        folders
            .map { configured -> JvmLocalScanRoots.resolve(configured, defaultMusicDir) }
            .distinctUntilChanged()
            .flatMapLatest { roots -> watch(roots) }

    private fun watch(roots: List<File>): Flow<Unit> = flow {
        FileSystems.getDefault().newWatchService().use { watcher ->
            roots.filter(File::isDirectory).forEach { root -> registerTree(watcher, root.toPath()) }
            while (true) {
                val key = runInterruptible(ioDispatcher) { watcher.take() }
                val hasRelevantChange = processEvents(watcher, key)
                key.reset()
                if (hasRelevantChange) {
                    emit(Unit)
                }
            }
        }
    }
        .flowOn(ioDispatcher)
        .buffer(Channel.CONFLATED)

    private fun processEvents(watcher: WatchService, key: WatchKey): Boolean {
        val directory = key.watchable() as Path
        var hasRelevantChange = false
        for (event in key.pollEvents()) {
            val changed = (event.context() as? Path)?.let(directory::resolve)
            if (event.kind() == StandardWatchEventKinds.ENTRY_CREATE && changed != null) {
                registerNewDirectory(watcher, changed)
            }
            hasRelevantChange = hasRelevantChange || isRelevant(changed)
        }
        return hasRelevantChange
    }

    private fun registerNewDirectory(watcher: WatchService, path: Path) {
        if (Files.isDirectory(path)) {
            registerTree(watcher, path)
        }
    }

    private fun isRelevant(changed: Path?): Boolean {
        val name = changed?.fileName?.toString() ?: return true
        val extension = name.substringAfterLast('.', missingDelimiterValue = "")
        return Files.isDirectory(changed) ||
            extension.isEmpty() ||
            extension.lowercase() in LocalAudioMetadataReader.SupportedExtensions
    }

    private fun registerTree(watcher: WatchService, root: Path) {
        Files.walkFileTree(
            root,
            object : SimpleFileVisitor<Path>() {
                override fun preVisitDirectory(
                    dir: Path,
                    attrs: BasicFileAttributes,
                ): FileVisitResult {
                    register(watcher, dir)
                    return FileVisitResult.CONTINUE
                }

                override fun visitFileFailed(file: Path, exc: IOException): FileVisitResult =
                    FileVisitResult.CONTINUE
            },
        )
    }

    private fun register(watcher: WatchService, directory: Path) {
        try {
            directory.register(
                watcher,
                StandardWatchEventKinds.ENTRY_CREATE,
                StandardWatchEventKinds.ENTRY_DELETE,
                StandardWatchEventKinds.ENTRY_MODIFY,
            )
        } catch (_: IOException) {
            return
        }
    }
}
