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

import arrow.core.Either
import arrow.core.left
import dev.lscythe.app.timbre.extension.api.CatalogScan
import dev.lscythe.app.timbre.extension.api.ExtensionError
import dev.lscythe.app.timbre.extension.api.ScanCoverage
import dev.lscythe.app.timbre.extension.api.SourcePlaylist
import dev.lscythe.app.timbre.extension.api.SourceTrack
import dev.lscythe.app.timbre.extension.api.StreamCandidate
import java.io.File
import java.io.FileInputStream
import java.net.URI
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

class JvmLocalAudioScanner(
    artworkCacheDir: File,
    private val ioDispatcher: CoroutineDispatcher,
    private val defaultMusicDir: File? = defaultUserMusicDir(),
) : LocalAudioScanner {
    private val metadataReader = LocalAudioMetadataReader(artworkCacheDir)

    override suspend fun scan(
        configuredFolders: List<String>,
        skippedFolders: List<String>,
    ): Either<ExtensionError, CatalogScan> =
        withContext(ioDispatcher) {
            val [reachableRoots, missingRoots] =
                resolveScanRoots(configuredFolders).partition(File::isDirectory)
            val skippedMatcher = SkippedFolderMatcher(skippedFolders)
            Either.catch {
                    val discoveredByPath = linkedMapOf<String, File>()
                    val playlistFiles = linkedMapOf<String, File>()
                    for (root in reachableRoots) {
                        root
                            .walkTopDown()
                            .onEnter { directory ->
                                !skippedMatcher.isSkipped(directory.absolutePath, root.absolutePath)
                            }
                            .filter(File::isFile)
                            .forEach { file ->
                                val ext = file.extension.lowercase()
                                when {
                                    ext in LocalAudioMetadataReader.SupportedExtensions ->
                                        discoveredByPath.putIfAbsent(file.canonicalPath, file)
                                    ext in PLAYLIST_EXTENSIONS ->
                                        playlistFiles.putIfAbsent(file.canonicalPath, file)
                                }
                            }
                    }
                    val tracks =
                        discoveredByPath.entries
                            .sortedBy { entry -> entry.key }
                            .map { [canonicalPath, file] ->
                                toSourceTrack(
                                    canonicalPath = canonicalPath,
                                    file = file,
                                    metadata = metadataReader.read(file),
                                )
                            }
                    val playlists = scanPlaylists(playlistFiles.values, discoveredByPath.keys)
                    CatalogScan(
                        tracks = tracks,
                        coverage = coverageExcluding(missingRoots),
                        playlists = playlists,
                    )
                }
                .mapLeft { throwable ->
                    ExtensionError.Unknown(
                        message = "Failed to scan local audio directories.",
                        cause = throwable,
                    )
                }
        }

    override suspend fun resolveStream(
        providerTrackId: String,
    ): Either<ExtensionError, StreamCandidate> =
        withContext(ioDispatcher) {
            val file = File(providerTrackId)
            if (!file.exists() || !file.isFile) {
                return@withContext ExtensionError.NotFound(
                        message = "Local audio file not found: $providerTrackId",
                    )
                    .left()
            }
            Either.catch {
                    val metadata = metadataReader.read(file)
                    StreamCandidate(
                        url = file.canonicalFile.toURI().toString(),
                        codec = metadata.codec,
                        mimeType = metadata.mimeType,
                        sampleRateHz = metadata.sampleRateHz,
                        bitrateKbps = metadata.bitrateKbps,
                        bitDepth = metadata.bitDepth,
                        containerFormat = file.extension.uppercase().ifBlank { null },
                        fileSizeBytes = metadata.fileSizeBytes,
                        quality =
                            AudioQualityInferrer.infer(
                                codec = metadata.codec,
                                sampleRateHz = metadata.sampleRateHz,
                                bitDepth = metadata.bitDepth,
                                bitrateKbps = metadata.bitrateKbps,
                            ),
                    )
                }
                .mapLeft { throwable ->
                    ExtensionError.Unknown(
                        message = "Failed to resolve local audio stream for: $providerTrackId",
                        cause = throwable,
                    )
                }
        }

    override suspend fun readLyrics(uri: String): String? =
        withContext(ioDispatcher) {
            Either.catch {
                    val file = File(URI(uri))
                    readSidecar(file) ?: file.readLyricsTag()
                }
                .getOrNull()
        }

    private fun readSidecar(song: File): String? =
        SidecarExtensions.firstNotNullOfOrNull { extension ->
            val sidecar = File(song.parentFile, "${song.nameWithoutExtension}.$extension")
            sidecar.takeIf(File::isFile)?.inputStream()?.use(::readSidecarText)
        }

    private fun File.readLyricsTag(): String? =
        FileInputStream(this).use { input -> readEmbeddedLyrics(input.channel) }

    private fun scanPlaylists(
        playlistFiles: Collection<File>,
        knownCanonicalPaths: Set<String>,
    ): List<SourcePlaylist> {
        if (playlistFiles.isEmpty() || knownCanonicalPaths.isEmpty()) {
            return emptyList()
        }
        val pathByLower = knownCanonicalPaths.associateBy { path -> path.lowercase() }
        val pathsByFileName = knownCanonicalPaths.groupBy { path ->
            path.replace('\\', '/').substringAfterLast('/').lowercase()
        }
        return playlistFiles
            .sortedBy { file -> file.canonicalPath }
            .mapNotNull { file ->
                val content =
                    runCatching { file.readText(Charsets.UTF_8) }.getOrNull()
                        ?: return@mapNotNull null
                val parsed =
                    M3uPlaylistParser.parse(
                        content = content,
                        fallbackName = file.nameWithoutExtension,
                        parentDir = file.parentFile?.canonicalPath,
                    )
                val trackIds =
                    parsed.entries.mapNotNull { entry ->
                        val normalized = entry.replace('\\', '/')
                        pathByLower[normalized.lowercase()]
                            ?: pathsByFileName[normalized.substringAfterLast('/').lowercase()]
                                ?.firstOrNull()
                    }
                if (trackIds.isEmpty()) {
                    null
                } else {
                    SourcePlaylist(
                        providerPlaylistId = file.canonicalPath,
                        name = parsed.name,
                        trackProviderIds = trackIds,
                    )
                }
            }
    }

    private fun resolveScanRoots(configuredFolders: List<String>): List<File> {
        val configured = configuredFolders.filter(String::isNotBlank).map(::File)
        return configured.ifEmpty { listOfNotNull(defaultMusicDir) }
    }

    private fun coverageExcluding(missingRoots: List<File>): ScanCoverage =
        if (missingRoots.isEmpty()) {
            ScanCoverage.Complete
        } else {
            ScanCoverage.AllExcept(
                missingRoots.mapTo(HashSet()) { root ->
                    root.canonicalFile.toURI().toString().let { uri ->
                        if (uri.endsWith('/')) uri else "$uri/"
                    }
                },
            )
        }

    private fun toSourceTrack(
        canonicalPath: String,
        file: File,
        metadata: LocalAudioMetadata,
    ): SourceTrack =
        SourceTrack(
            providerTrackId = canonicalPath,
            title = metadata.title,
            artistName = metadata.artistName,
            albumTitle = metadata.albumTitle,
            albumArtistName = metadata.albumArtistName,
            trackNumber = metadata.trackNumber,
            discNumber = metadata.discNumber,
            durationMs = metadata.durationMs,
            releaseYear = metadata.releaseYear,
            artworkUri = metadata.artworkUri,
            genres = metadata.genres,
            uri = file.canonicalFile.toURI().toString(),
            mimeType = metadata.mimeType,
            sampleRateHz = metadata.sampleRateHz,
            bitrateKbps = metadata.bitrateKbps,
            bitDepth = metadata.bitDepth,
            fileSizeBytes = metadata.fileSizeBytes,
            recordingMbid = metadata.recordingMbid,
            isrc = metadata.isrc,
        )

    companion object {
        private const val USER_HOME_PROPERTY = "user.home"
        private const val DEFAULT_MUSIC_DIR_NAME = "Music"
        private val PLAYLIST_EXTENSIONS = setOf("m3u", "m3u8")

        private fun defaultUserMusicDir(): File? =
            System.getProperty(USER_HOME_PROPERTY)?.takeIf(String::isNotBlank)?.let { home ->
                File(home, DEFAULT_MUSIC_DIR_NAME)
            }
    }
}
