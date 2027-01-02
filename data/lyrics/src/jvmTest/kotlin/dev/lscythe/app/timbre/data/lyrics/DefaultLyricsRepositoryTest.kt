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

package dev.lscythe.app.timbre.data.lyrics

import androidx.datastore.core.DataStore
import arrow.core.Either
import arrow.core.left
import arrow.core.right
import dev.lscythe.app.timbre.core.common.AppDispatchers
import dev.lscythe.app.timbre.core.common.AppError
import dev.lscythe.app.timbre.core.database.JvmDatabaseDriverFactory
import dev.lscythe.app.timbre.core.database.TimbreDatabase
import dev.lscythe.app.timbre.core.database.createTimbreDatabase
import dev.lscythe.app.timbre.core.model.LocalSourceId
import dev.lscythe.app.timbre.core.model.LyricsCredit
import dev.lscythe.app.timbre.core.model.LyricsSettings
import dev.lscythe.app.timbre.core.model.LyricsSource
import dev.lscythe.app.timbre.core.model.LyricsSource.BETTER_LYRICS
import dev.lscythe.app.timbre.core.model.LyricsSource.LRCLIB
import dev.lscythe.app.timbre.core.model.LyricsSource.OWN
import dev.lscythe.app.timbre.core.model.LyricsSource.UNISON
import dev.lscythe.app.timbre.core.model.Track
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.model.TrackSource
import dev.lscythe.app.timbre.core.preferences.TimbreSettings
import dev.lscythe.app.timbre.core.preferences.TimbreSettingsRepository
import dev.lscythe.app.timbre.data.lyrics.online.LyricsProvider
import dev.lscythe.app.timbre.data.lyrics.online.LyricsQuery
import dev.lscythe.app.timbre.data.lyrics.online.ProviderLyrics
import dev.lscythe.app.timbre.domain.lyrics.LyricsResult
import dev.lscythe.app.timbre.domain.lyrics.TrackLyrics
import io.kotest.assertions.arrow.core.shouldBeRight
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest

private val Failure = AppError.Source.ProviderFailure("x", "offline")

private val Credit = LyricsCredit("https://page", "Ana", "https://ana")

private fun found(text: String, etag: String? = null): Either<AppError, ProviderLyrics> =
    ProviderLyrics.Found(LyricsFormat.PLAIN, text, Credit, etag).right()

private class FakeProvider(
    override val source: LyricsSource,
    var answer: Either<AppError, ProviderLyrics> = ProviderLyrics.NotFound.right(),
) : LyricsProvider {
    var requests = 0
    val etags = mutableListOf<String?>()
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun fetch(
        query: LyricsQuery,
        etag: String?,
    ): Either<AppError, ProviderLyrics> {
        requests++
        etags += etag
        gate?.await()
        return answer
    }
}

private class FakeSettingsStore : DataStore<TimbreSettings> {
    override val data = MutableStateFlow(TimbreSettings())

    override suspend fun updateData(
        transform: suspend (t: TimbreSettings) -> TimbreSettings,
    ): TimbreSettings = transform(data.value).also { data.value = it }
}

private class SameThreadDispatchers(dispatcher: CoroutineDispatcher = Dispatchers.Unconfined) :
    AppDispatchers {
    override val main = dispatcher
    override val io = dispatcher
    override val default = dispatcher
}

private class Fixture(
    lookup: Boolean? = true,
    val database: TimbreDatabase = createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()),
) {
    val store = FakeSettingsStore()
    val unison = FakeProvider(UNISON)
    val lrclib = FakeProvider(LRCLIB)
    val better = FakeProvider(BETTER_LYRICS)
    val providers = listOf(unison, lrclib, better)
    var ownLyrics: String? = null
    private val dispatchers = SameThreadDispatchers()
    val repository =
        DefaultLyricsRepository(
            sources =
                LyricsSources(
                    readOwnLyrics = { ownLyrics },
                    isLocal = { source -> source.sourceId == LocalSourceId },
                    providers = providers,
                    available = LyricsSource.entries.toSet(),
                ),
            storage = LyricsStorage(database, TimbreSettingsRepository(store), dispatchers),
            scope = CoroutineScope(SupervisorJob() + dispatchers.default),
        )

    init {
        store.data.value = TimbreSettings(lyrics = LyricsSettings(isOnlineLookupEnabled = lookup))
    }

    val requests
        get() = providers.sumOf { it.requests }

    suspend fun settled(track: Track = track()): TrackLyrics =
        repository.observeLyrics(track).first { !it.isLoading }

    fun saved(trackId: String = "t-1") =
        database.timbreDatabaseQueries.selectSavedLyrics(trackId).executeAsList()
}

private fun track(id: String = "t-1"): Track =
    Track(
        id = TrackId(id),
        title = "Paper Boats",
        artistDisplayName = "The Tides",
        durationMs = 200_000L,
        sources = listOf(TrackSource(LocalSourceId, "p", "file:///boats.mp3")),
    )

private fun TrackLyrics.text(): String? = shown?.lines?.firstOrNull()?.text

private suspend fun savedUnisonCopy(): TimbreDatabase {
    val online = Fixture()
    online.unison.answer = found("old words", etag = "v1")
    online.settled()
    return online.database
}

class DefaultLyricsRepositoryTest :
    FunSpec({
        test("sources are tried in order until one has lyrics") {
            runTest {
                val fixture = Fixture()
                fixture.lrclib.answer = found("from lrclib")

                val lyrics = fixture.settled()

                lyrics.shownSource shouldBe LRCLIB
                lyrics.text() shouldBe "from lrclib"
                lyrics.results[OWN] shouldBe LyricsResult.NotFound
                lyrics.results[UNISON] shouldBe LyricsResult.NotFound
                fixture.better.requests shouldBe 0
            }
        }

        test("own lyrics come first and stop the walk") {
            runTest {
                val fixture = Fixture()
                fixture.ownLyrics = "[00:01.00]mine"

                fixture.settled().shownSource shouldBe OWN
                fixture.requests shouldBe 0
            }
        }

        test("nothing is sent while online lookup is not turned on") {
            listOf(null, false).forEach { consent ->
                runTest {
                    val fixture = Fixture(lookup = consent)

                    fixture.settled().shownSource.shouldBeNull()
                    fixture.repository.lookUpEverySource(track())
                    fixture.repository.retry(track())
                    fixture.settled()

                    fixture.requests shouldBe 0
                }
            }
        }

        test("turning online lookup on updates an open song") {
            runTest {
                val fixture = Fixture(lookup = null)
                fixture.unison.answer = found("from unison")
                val shown = async {
                    fixture.repository.observeLyrics(track()).first { it.shown != null }
                }
                testScheduler.runCurrent()

                fixture.repository.setOnlineLookupEnabled(true).shouldBeRight()

                shown.await().shownSource shouldBe UNISON
            }
        }

        test("radio stations have no lyrics") {
            runTest {
                val fixture = Fixture()

                fixture.settled(track("radio:abc")) shouldBe TrackLyrics()
                fixture.repository.lookUpEverySource(track("radio:abc"))

                fixture.requests shouldBe 0
            }
        }

        test("the chosen source is preferred and is remembered") {
            runTest {
                val fixture = Fixture()
                fixture.unison.answer = found("from unison")
                fixture.lrclib.answer = found("from lrclib")

                fixture.repository.chooseSource(TrackId("t-1"), LRCLIB).shouldBeRight()

                fixture.repository.observeLyrics(track()).first { it.shownSource == LRCLIB }

                fixture.repository.setSourceEnabled(LRCLIB, false).shouldBeRight()

                fixture.settled().shownSource shouldBe UNISON
            }
        }

        test("a chosen source without lyrics falls back to the normal order") {
            runTest {
                val fixture = Fixture()
                fixture.unison.answer = found("from unison")
                fixture.repository.chooseSource(TrackId("t-1"), LRCLIB).shouldBeRight()

                fixture.settled().shownSource shouldBe UNISON
            }
        }

        test("the offset is kept with the song") {
            runTest {
                val fixture = Fixture()
                fixture.repository.setOffset(TrackId("t-1"), -300L).shouldBeRight()

                fixture.settled().offsetMs shouldBe -300L
                fixture.settled(track("t-2")).offsetMs shouldBe 0L
            }
        }

        test("an instrumental answer is kept only when no later source has lyrics") {
            runTest {
                val fixture = Fixture()
                fixture.unison.answer = ProviderLyrics.Instrumental.right()

                val lyrics = fixture.settled()

                lyrics.shownSource.shouldBeNull()
                lyrics.results[UNISON] shouldBe LyricsResult.Instrumental
                fixture.lrclib.requests shouldBe 1

                fixture.lrclib.answer = found("words")
                fixture.settled(track("t-2")).shownSource shouldBe LRCLIB
            }
        }

        test("every source can be looked up without changing the shown one") {
            runTest {
                val fixture = Fixture()
                fixture.unison.answer = found("from unison")
                fixture.lrclib.answer = found("from lrclib")
                fixture.settled()

                fixture.repository.lookUpEverySource(track())
                val lyrics = fixture.settled()

                lyrics.shownSource shouldBe UNISON
                lyrics.results[LRCLIB].shouldBeInstanceOf<LyricsResult.Found>()
                fixture.better.requests shouldBe 0
            }
        }

        test("concurrent lookups of a song share one request") {
            runTest {
                val fixture = Fixture()
                val gate = CompletableDeferred<Unit>()
                fixture.unison.gate = gate
                fixture.unison.answer = found("from unison")
                val first = async { fixture.settled() }
                val second = async { fixture.settled() }
                testScheduler.runCurrent()

                gate.complete(Unit)

                first.await().shownSource shouldBe UNISON
                second.await().shownSource shouldBe UNISON
                fixture.unison.requests shouldBe 1
            }
        }

        test("a failed lookup is kept until it is retried") {
            runTest {
                val fixture = Fixture()
                fixture.unison.answer = Failure.left()

                fixture.settled().results[UNISON] shouldBe LyricsResult.Failed(Failure)
                fixture.settled()
                fixture.unison.requests shouldBe 1

                fixture.unison.answer = found("back")
                fixture.repository.retry(track())

                fixture.settled().shownSource shouldBe UNISON
            }
        }

        test("every online result is saved on the device and own lyrics are not") {
            runTest {
                val fixture = Fixture()
                fixture.repository.setSourceEnabled(BETTER_LYRICS, true).shouldBeRight()
                fixture.ownLyrics = "mine"
                fixture.unison.answer = found("from unison", etag = "v1")
                fixture.lrclib.answer = found("from lrclib")
                fixture.better.answer = found("from better")

                fixture.repository.lookUpEverySource(track())

                fixture.saved().map { it.source } shouldBe
                    listOf("BETTER_LYRICS", "LRCLIB", "UNISON")
                val unison = fixture.saved().last()
                unison.etag shouldBe "v1"
                unison.page_url shouldBe Credit.pageUrl
                unison.submitter_name shouldBe Credit.submitterName
                unison.submitter_url shouldBe Credit.submitterUrl
                fixture.repository.observeSavedSongCount().first() shouldBe 1
            }
        }

        test("saved lyrics are shown offline with their credit unless switched off") {
            listOf(UNISON, LRCLIB).forEach { source ->
                runTest {
                    val online = Fixture()
                    online.providers.single { it.source == source }.answer = found("saved words")
                    online.settled()

                    val offline = Fixture(lookup = false, database = online.database)

                    offline.settled().shownSource shouldBe source
                    offline.settled().text() shouldBe "saved words"
                    offline.settled().shown?.credit shouldBe Credit
                    offline.requests shouldBe 0

                    offline.repository.setSourceEnabled(source, false).shouldBeRight()

                    offline.settled().shownSource.shouldBeNull()
                    offline.settled().results[source].shouldBeNull()
                }
            }
        }

        test("a saved copy is shown while a preferred online source is still answering") {
            runTest {
                val online = Fixture()
                online.lrclib.answer = found("saved words")
                online.settled()
                val fixture = Fixture(database = online.database)
                val gate = CompletableDeferred<Unit>()
                fixture.unison.gate = gate
                fixture.unison.answer = found("from unison")
                val seen = mutableListOf<TrackLyrics>()
                backgroundScope.launch(SameThreadDispatchers().main) {
                    fixture.repository.observeLyrics(track()).toList(seen)
                }

                seen.last().shownSource shouldBe LRCLIB
                seen.last().results[UNISON] shouldBe LyricsResult.Loading
                fixture.unison.requests shouldBe 1

                gate.complete(Unit)

                seen.last().shownSource shouldBe UNISON
                fixture.lrclib.requests shouldBe 0
            }
        }

        test("online sources are asked together and the first answer is shown meanwhile") {
            runTest {
                val fixture = Fixture()
                val gate = CompletableDeferred<Unit>()
                fixture.unison.gate = gate
                fixture.unison.answer = found("from unison")
                fixture.lrclib.answer = found("from lrclib")
                val seen = mutableListOf<TrackLyrics>()
                backgroundScope.launch(SameThreadDispatchers().main) {
                    fixture.repository.observeLyrics(track()).toList(seen)
                }

                seen.last().shownSource shouldBe LRCLIB
                seen.last().results[UNISON] shouldBe LyricsResult.Loading

                gate.complete(Unit)

                seen.last().shownSource shouldBe UNISON
                fixture.better.requests shouldBe 0
            }
        }

        test("a saved Unison copy is shown at once and checked only once") {
            runTest {
                val fixture = Fixture(database = savedUnisonCopy())
                val gate = CompletableDeferred<Unit>()
                fixture.unison.gate = gate
                fixture.unison.answer = ProviderLyrics.NotModified.right()

                fixture.settled().text() shouldBe "old words"
                gate.complete(Unit)

                fixture.settled().text() shouldBe "old words"
                fixture.unison.etags shouldBe listOf("v1")
                fixture.saved().single().etag shouldBe "v1"
            }
        }

        test("a changed Unison entry replaces the saved copy") {
            runTest {
                val fixture = Fixture(database = savedUnisonCopy())
                val gate = CompletableDeferred<Unit>()
                fixture.unison.gate = gate
                fixture.unison.answer = found("new words", etag = "v2")
                val updated = async {
                    fixture.repository.observeLyrics(track()).first { it.text() == "new words" }
                }
                testScheduler.runCurrent()

                gate.complete(Unit)

                updated.await()
                fixture.saved().single().body shouldBe "new words"
                fixture.saved().single().etag shouldBe "v2"
            }
        }

        test("a removed Unison entry is deleted and the next source is tried") {
            runTest {
                val fixture = Fixture(database = savedUnisonCopy())
                fixture.lrclib.answer = found("from lrclib")

                val lyrics =
                    fixture.repository.observeLyrics(track()).first { it.shownSource == LRCLIB }

                lyrics.results[UNISON] shouldBe LyricsResult.NotFound
                fixture.saved().map { it.source } shouldBe listOf("LRCLIB")
            }
        }

        test("a failed check keeps the saved Unison copy") {
            runTest {
                val fixture = Fixture(database = savedUnisonCopy())
                fixture.unison.answer = Failure.left()

                fixture.settled()
                val lyrics = fixture.settled()

                lyrics.text() shouldBe "old words"
                lyrics.results[UNISON].shouldBeInstanceOf<LyricsResult.Found>()
                fixture.saved().single().body shouldBe "old words"
                fixture.unison.requests shouldBe 1
            }
        }

        test("a saved Unison copy is not checked while lookup is off") {
            runTest {
                val fixture = Fixture(lookup = false, database = savedUnisonCopy())

                fixture.settled().text() shouldBe "old words"

                fixture.requests shouldBe 0
            }
        }

        test("clearing saved lyrics keeps the choice and the offset") {
            runTest {
                val fixture = Fixture()
                fixture.unison.answer = found("words")
                fixture.repository.chooseSource(TrackId("t-1"), UNISON).shouldBeRight()
                fixture.repository.setOffset(TrackId("t-1"), 100L).shouldBeRight()
                fixture.settled()

                fixture.repository.clearSavedLyrics().shouldBeRight()

                fixture.saved().shouldBeEmpty()
                val choice =
                    fixture.database.timbreDatabaseQueries.selectLyricsChoice("t-1").executeAsOne()
                choice.source shouldBe "UNISON"
                choice.offset_ms shouldBe 100L

                fixture.settled().shownSource shouldBe UNISON
                fixture.unison.requests shouldBe 2
            }
        }

        test("lyrics are still looked up when saved copies cannot be read") {
            runTest {
                val driver = JvmDatabaseDriverFactory.inMemory().createDriver()
                driver.execute(null, "DROP TABLE saved_lyrics", 0)
                val fixture = Fixture(database = TimbreDatabase(driver))
                fixture.unison.answer = found("from unison")

                fixture.settled().shownSource shouldBe UNISON
            }
        }

        test("the source order is saved and applied") {
            runTest {
                val fixture = Fixture()
                fixture.unison.answer = found("from unison")
                fixture.lrclib.answer = found("from lrclib")

                fixture.repository.setSourceOrder(listOf(LRCLIB, UNISON)).shouldBeRight()

                fixture.settled().shownSource shouldBe LRCLIB
                fixture.repository.observeSettings().first().sourceOrder shouldBe
                    listOf(LRCLIB, UNISON)
            }
        }
    })
