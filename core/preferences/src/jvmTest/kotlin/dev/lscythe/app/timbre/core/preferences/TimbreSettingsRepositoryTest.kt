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

package dev.lscythe.app.timbre.core.preferences

import androidx.datastore.core.DataStore
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.common.CrashReporter
import dev.lscythe.app.timbre.core.common.NoOpCrashReporter
import dev.lscythe.app.timbre.core.model.ArtworkDisplayStyle
import dev.lscythe.app.timbre.core.model.AudioQuality
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.PlainHttpPolicy
import dev.lscythe.app.timbre.core.model.ServerAccountId
import dev.lscythe.app.timbre.core.model.SongPreference
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath

private class FakeSettingsDataStore(override val data: Flow<TimbreSettings>) :
    DataStore<TimbreSettings> {
    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings = error("Not used")
}

class TimbreSettingsRepositoryTest :
    FunSpec({
        test("plain HTTP policy follows the saved setting") {
            val settings = TimbreSettings(plainHttpPolicy = PlainHttpPolicy.ANY_SERVER)

            TimbreSettingsRepository(FakeSettingsDataStore(flowOf(settings)))
                .currentPlainHttpPolicy() shouldBe PlainHttpPolicy.ANY_SERVER
        }

        test("plain HTTP is never allowed when settings can't be read") {
            val unreadable = flow<TimbreSettings> { throw IOException("unreadable") }

            TimbreSettingsRepository(FakeSettingsDataStore(unreadable))
                .currentPlainHttpPolicy() shouldBe PlainHttpPolicy.NEVER
        }

        test("emits default settings with LOSSLESS quality and persists updates") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-test")
                val path = tempDir.resolve("settings.json").toOkioPath()
                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { path },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                val initial = repo.settings.first()
                initial.audioQuality.streamingQuality shouldBe AudioQuality.LOSSLESS
                initial.audioQuality.isDataSaverEnabled shouldBe false
                initial.localMusicFolders.shouldBeEmpty()

                val updated =
                    repo
                        .update { current ->
                            current.copy(
                                audioQuality =
                                    current.audioQuality.copy(
                                        streamingQuality = AudioQuality.HI_RES_LOSSLESS,
                                        isDataSaverEnabled = true,
                                    ),
                                themeMode = ThemeMode.DARK,
                            )
                        }
                        .shouldBeRight()

                updated.audioQuality.streamingQuality shouldBe AudioQuality.HI_RES_LOSSLESS
                updated.audioQuality.isDataSaverEnabled shouldBe true
                updated.themeMode shouldBe ThemeMode.DARK
                repo.settings.first() shouldBe updated
            }
        }

        test("persists and reloads localMusicFolders") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-folders")
                val path = tempDir.resolve("settings.json")
                val reloadedPath = tempDir.resolve("settings-reloaded.json")
                val folders = listOf("/Users/test/Music", "/Volumes/FLAC")
                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { path.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                val updated =
                    repo
                        .update { current -> current.copy(localMusicFolders = folders) }
                        .shouldBeRight()

                updated.localMusicFolders.shouldContainExactly(folders)
                repo.settings.first().localMusicFolders.shouldContainExactly(folders)

                Files.copy(path, reloadedPath)
                val reloadedRepo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { reloadedPath.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                reloadedRepo.settings.first().localMusicFolders.shouldContainExactly(folders)
            }
        }

        test("deserializes legacy settings JSON without localMusicFolders") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-legacy")
                val file = tempDir.resolve("settings.json")
                Files.writeString(
                    file,
                    """{"themeMode":"DARK","isDynamicColorEnabled":false}""",
                )

                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { file.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                val loaded = repo.settings.first()
                loaded.themeMode shouldBe ThemeMode.DARK
                loaded.isDynamicColorEnabled shouldBe false
                loaded.localMusicFolders.shouldBeEmpty()
                loaded.artworkDisplayStyle shouldBe ArtworkDisplayStyle.COVER
                loaded.appLanguage shouldBe AppLanguage.SYSTEM
            }
        }

        test("keeps other settings when a removed cover art value was saved") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-removed-enum")
                val file = tempDir.resolve("settings.json")
                Files.writeString(
                    file,
                    """
                    {"themeMode":"DARK","isLocalSourceEnabled":false,
                    "localLibrary":{"skippedFolders":["Podcasts"],"rescanSchedule":"MANUAL_ONLY",
                    "tagPreference":"EMBEDDED_FIRST","coverArtPreference":"EMBEDDED_ONLY"}}
                    """
                        .trimIndent(),
                )
                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { file.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                val loaded = repo.settings.first()

                loaded.themeMode shouldBe ThemeMode.DARK
                loaded.isLocalSourceEnabled shouldBe false
                loaded.localLibrary.skippedFolders.shouldContainExactly("Podcasts")
                loaded.localLibrary.rescanSchedule shouldBe LocalRescanSchedule.MANUAL_ONLY
                loaded.localLibrary.coverArtPreference shouldBe
                    LocalCoverArtPreference.EMBEDDED_AND_FOLDER
            }
        }

        test("persists artworkDisplayStyle DOTS updates") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-artwork-style")
                val file = tempDir.resolve("settings.json")
                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { file.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                repo.settings.first().artworkDisplayStyle shouldBe ArtworkDisplayStyle.COVER

                val updated =
                    repo
                        .update { current ->
                            current.copy(artworkDisplayStyle = ArtworkDisplayStyle.DOTS)
                        }
                        .shouldBeRight()

                updated.artworkDisplayStyle shouldBe ArtworkDisplayStyle.DOTS
                repo.settings.first().artworkDisplayStyle shouldBe ArtworkDisplayStyle.DOTS
            }
        }

        test("enables autoplay by default and persists turning it off") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-autoplay")
                val file = tempDir.resolve("settings.json")
                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { file.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                repo.settings.first().isAutoplayEnabled shouldBe true

                repo.update { current -> current.copy(isAutoplayEnabled = false) }.shouldBeRight()

                repo.settings.first().isAutoplayEnabled shouldBe false
            }
        }

        test("has no last local scan by default and persists one across reloads") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-last-scan")
                val file = tempDir.resolve("settings.json")
                val reloadedFile = tempDir.resolve("settings-reloaded.json")
                val record =
                    LocalScanRecord(completedAtEpochMs = 1_700_000_000_000L, trackCount = 42)
                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { file.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                repo.settings.first().lastLocalScan shouldBe null

                repo.update { current -> current.copy(lastLocalScan = record) }.shouldBeRight()

                Files.copy(file, reloadedFile)
                val reloadedRepo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { reloadedFile.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )
                reloadedRepo.settings.first().lastLocalScan shouldBe record
            }
        }

        test("enables remote auto-sync by default and persists round-trip updates") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-remote-sync")
                val file = tempDir.resolve("settings.json")
                val reloadedFile = tempDir.resolve("settings-reloaded.json")
                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { file.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                repo.settings.first().isRemoteAutoSyncEnabled shouldBe true

                val updated =
                    repo
                        .update { current -> current.copy(isRemoteAutoSyncEnabled = false) }
                        .shouldBeRight()
                updated.isRemoteAutoSyncEnabled shouldBe false
                repo.settings.first().isRemoteAutoSyncEnabled shouldBe false

                Files.copy(file, reloadedFile)
                val reloadedRepo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { reloadedFile.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )
                reloadedRepo.settings.first().isRemoteAutoSyncEnabled shouldBe false
            }
        }

        test("defaults appLanguage to SYSTEM and persists round-trip updates") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-language")
                val file = tempDir.resolve("settings.json")
                val reloadedFile = tempDir.resolve("settings-reloaded.json")
                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { file.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                repo.settings.first().appLanguage shouldBe AppLanguage.SYSTEM
                AppLanguage.SYSTEM.languageTag shouldBe null
                AppLanguage.ENGLISH.languageTag shouldBe "en"

                val updated =
                    repo
                        .update { current -> current.copy(appLanguage = AppLanguage.ENGLISH) }
                        .shouldBeRight()
                updated.appLanguage shouldBe AppLanguage.ENGLISH
                repo.settings.first().appLanguage shouldBe AppLanguage.ENGLISH

                Files.copy(file, reloadedFile)
                val reloadedRepo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { reloadedFile.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )
                reloadedRepo.settings.first().appLanguage shouldBe AppLanguage.ENGLISH
            }
        }

        test("falls back to AppLanguage.SYSTEM when persisted appLanguage is unknown") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-language-unknown")
                val file = tempDir.resolve("settings.json")
                Files.writeString(file, """{"appLanguage":"UNKNOWN_LANGUAGE"}""")

                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { file.toOkioPath() },
                            crashReporter = NoOpCrashReporter,
                        ),
                    )

                repo.settings.first().appLanguage shouldBe AppLanguage.SYSTEM
            }
        }

        test("recovers to defaults and reports non-fatal error when settings JSON is corrupted") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-corrupt")
                val file = tempDir.resolve("settings.json")
                Files.writeString(file, "{not valid json")
                val recordedErrors = mutableListOf<AppError>()
                val reporter =
                    object : CrashReporter {
                        override fun recordNonFatal(error: AppError) {
                            recordedErrors += error
                        }

                        override fun recordException(throwable: Throwable) = Unit

                        override fun setTag(key: String, value: String) = Unit
                    }

                val repo =
                    TimbreSettingsRepository(
                        createTimbreSettingsDataStore(
                            fileSystem = FileSystem.SYSTEM,
                            producePath = { file.toOkioPath() },
                            crashReporter = reporter,
                        ),
                    )

                repo.settings.first() shouldBe TimbreSettings()
                recordedErrors.shouldHaveSize(1)
            }
        }

        test("persists the plain HTTP and song preference settings") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-http")
                val path = tempDir.resolve("settings.json")
                val reloadedPath = tempDir.resolve("settings-reloaded.json")
                val updated =
                    repositoryAt(path)
                        .update { current ->
                            current.copy(
                                plainHttpPolicy = PlainHttpPolicy.NEVER,
                                plainHttpBlockedServerIds = setOf(ServerAccountId("srv-1")),
                                audioQuality =
                                    current.audioQuality.copy(
                                        songPreference = SongPreference.BEST_QUALITY,
                                    ),
                            )
                        }
                        .shouldBeRight()

                Files.copy(path, reloadedPath)

                repositoryAt(reloadedPath).settings.first() shouldBe updated
            }
        }

        test("defaults the plain HTTP and song preference settings when not saved") {
            runTest {
                val file = Files.createTempDirectory("timbre-prefs-http-old").resolve("s.json")
                Files.writeString(file, """{"themeMode":"DARK","audioQuality":{}}""")

                val loaded = repositoryAt(file).settings.first()

                loaded.plainHttpPolicy shouldBe PlainHttpPolicy.HOME_NETWORK
                loaded.plainHttpBlockedServerIds.shouldBeEmpty()
                loaded.audioQuality.songPreference shouldBe SongPreference.ON_PHONE
            }
        }

        test("persists the lyrics settings") {
            runTest {
                val tempDir = Files.createTempDirectory("timbre-prefs-lyrics")
                val path = tempDir.resolve("settings.json")
                val reloadedPath = tempDir.resolve("settings-reloaded.json")
                val lyrics =
                    LyricsSettings(
                        isOnlineLookupEnabled = false,
                        sourceOrder = listOf(LyricsSource.LRCLIB, LyricsSource.OWN),
                        disabledSources = setOf(LyricsSource.UNISON),
                    )
                repositoryAt(path)
                    .update { current -> current.copy(lyrics = lyrics) }
                    .shouldBeRight()

                Files.copy(path, reloadedPath)

                repositoryAt(reloadedPath).settings.first().lyrics shouldBe lyrics
            }
        }

        test("keeps other settings when lyrics settings hold unknown source names") {
            runTest {
                val file = Files.createTempDirectory("timbre-prefs-lyrics-new").resolve("s.json")
                Files.writeString(
                    file,
                    """
                    {"themeMode":"DARK","lyrics":{"isOnlineLookupEnabled":true,
                    "sourceOrder":["FUTURE","LRCLIB"],"disabledSources":["FUTURE","OWN"]}}
                    """
                        .trimIndent(),
                )

                val loaded = repositoryAt(file).settings.first()

                loaded.themeMode shouldBe ThemeMode.DARK
                loaded.lyrics shouldBe
                    LyricsSettings(
                        isOnlineLookupEnabled = true,
                        sourceOrder = listOf(LyricsSource.LRCLIB),
                        disabledSources = setOf(LyricsSource.OWN),
                    )
            }
        }

        test("falls back to the default for unknown plain HTTP and song preference values") {
            runTest {
                val file = Files.createTempDirectory("timbre-prefs-http-new").resolve("s.json")
                Files.writeString(
                    file,
                    """
                    {"themeMode":"DARK","plainHttpPolicy":"SOMETIMES",
                    "audioQuality":{"songPreference":"LOUDEST"}}
                    """
                        .trimIndent(),
                )

                val loaded = repositoryAt(file).settings.first()

                loaded.themeMode shouldBe ThemeMode.DARK
                loaded.plainHttpPolicy shouldBe PlainHttpPolicy.HOME_NETWORK
                loaded.audioQuality.songPreference shouldBe SongPreference.ON_PHONE
            }
        }
    })

private fun repositoryAt(path: Path): TimbreSettingsRepository =
    TimbreSettingsRepository(
        createTimbreSettingsDataStore(
            fileSystem = FileSystem.SYSTEM,
            producePath = { path.toOkioPath() },
            crashReporter = NoOpCrashReporter,
        ),
    )
