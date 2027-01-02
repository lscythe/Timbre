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

package dev.lscythe.app.timbre.core.database

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

class LyricsTablesTest :
    FunSpec({
        test("saved lyrics are counted once per song and can be deleted") {
            val queries =
                createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()).timbreDatabaseQueries
            queries.upsertSavedLyrics("t-1", "LRCLIB", "LRC", "old", null, null, null, null, 1L)
            queries.upsertSavedLyrics("t-1", "LRCLIB", "LRC", "new", null, null, null, null, 2L)
            queries.upsertSavedLyrics("t-1", "UNISON", "TTML", "<tt/>", "p", "n", "u", "e", 3L)
            queries.upsertSavedLyrics("t-2", "LRCLIB", "PLAIN", "a", null, null, null, null, 4L)

            queries.selectSavedLyrics("t-1").executeAsList().map { it.body } shouldBe
                listOf("new", "<tt/>")
            queries.selectSavedLyrics("t-1").executeAsList().map { it.etag } shouldBe
                listOf(null, "e")
            queries.countSavedLyricsSongs().executeAsOne() shouldBe 2L

            queries.deleteSavedLyrics("t-1", "UNISON")

            queries.selectSavedLyrics("t-1").executeAsList().map { it.source } shouldBe
                listOf("LRCLIB")

            queries.deleteAllSavedLyrics()

            queries.countSavedLyricsSongs().executeAsOne() shouldBe 0L
        }

        test("the lyrics source and offset of a song are changed independently") {
            val queries =
                createTimbreDatabase(JvmDatabaseDriverFactory.inMemory()).timbreDatabaseQueries

            queries.upsertLyricsOffset(offset_ms = 250L, track_id = "t-1")
            queries.upsertLyricsSource(source = "LRCLIB", track_id = "t-1")
            queries.upsertLyricsSource(source = "OWN", track_id = "t-2")
            queries.upsertLyricsOffset(offset_ms = -100L, track_id = "t-2")

            val first = queries.selectLyricsChoice("t-1").executeAsOne()
            first.source shouldBe "LRCLIB"
            first.offset_ms shouldBe 250L
            val second = queries.selectLyricsChoice("t-2").executeAsOne()
            second.source shouldBe "OWN"
            second.offset_ms shouldBe -100L
        }

        test("migration 8 creates the lyrics tables") {
            val driver = JvmDatabaseDriverFactory.inMemory().createDriver()
            driver.execute(null, "DROP TABLE saved_lyrics", 0)
            driver.execute(null, "DROP TABLE lyrics_choice", 0)

            TimbreDatabase.Schema.migrate(driver, 8L, 9L).value

            val queries = TimbreDatabase(driver).timbreDatabaseQueries
            queries.upsertSavedLyrics("t-1", "LRCLIB", "LRC", "body", null, null, null, null, 1L)
            queries.upsertLyricsSource(source = "LRCLIB", track_id = "t-1")
            queries.countSavedLyricsSongs().executeAsOne() shouldBe 1L
            queries.selectLyricsChoice("t-1").executeAsOne().offset_ms shouldBe 0L
        }
    })
