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
import io.kotest.engine.spec.tempdir
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import java.io.File

private const val SONG = "content://media/external/audio/media/7"
private val Revision = FileRevision(sizeBytes = 1_000L, modifiedAt = 50L)
private val StoredIds = RecordingIds(recordingMbid = "mbid-1", isrc = "GBABC2600001")
private val NewIds = RecordingIds(recordingMbid = "mbid-2")

class RecordingIdCacheTest :
    FunSpec({
        fun cacheFile() = File(tempdir(), "nested/recording-ids.json")

        fun File.remember(uri: String, revision: FileRevision?, ids: RecordingIds?) {
            val cache = RecordingIdCache(this)
            cache.idsOf(uri, revision) { ids }
            cache.save()
        }

        test("an unchanged file is not read again") {
            val file = cacheFile()
            file.remember(SONG, Revision, StoredIds)

            RecordingIdCache(file).idsOf(SONG, Revision) { error("read again") } shouldBe StoredIds
        }

        test("a file without ids is remembered too") {
            val file = cacheFile()
            file.remember(SONG, Revision, RecordingIds())

            RecordingIdCache(file).idsOf(SONG, Revision) { error("read again") } shouldBe
                RecordingIds()
        }

        test("a file with a new size or date is read again") {
            val file = cacheFile()
            file.remember(SONG, Revision, StoredIds)

            listOf(Revision.copy(sizeBytes = 1_001L), Revision.copy(modifiedAt = 51L)).forEach {
                revision ->
                RecordingIdCache(file).idsOf(SONG, revision) { NewIds } shouldBe NewIds
            }
        }

        test("files that could not be read or have no known revision are read again") {
            val file = cacheFile()
            file.remember(SONG, Revision, ids = null)
            RecordingIdCache(file).idsOf(SONG, Revision) { NewIds } shouldBe NewIds

            file.remember(SONG, revision = null, ids = StoredIds)
            RecordingIdCache(file).idsOf(SONG, revision = null) { null }.shouldBeNull()
        }

        test("files missing from the latest scan are forgotten") {
            val file = cacheFile()
            file.remember(SONG, Revision, StoredIds)
            file.remember("$SONG-other", Revision, StoredIds)

            RecordingIdCache(file).idsOf(SONG, Revision) { NewIds } shouldBe NewIds
        }

        test("files an older version found no ids in are read again, files with ids are not") {
            val file = cacheFile()
            val revision = """"revision":{"sizeBytes":1000,"modifiedAt":50}"""
            file.parentFile.mkdirs()
            file.writeText(
                """{"$SONG":{$revision,"ids":{}},"$SONG-1":{$revision,"ids":{"isrc":"I"}}}""",
            )
            val cache = RecordingIdCache(file)

            cache.idsOf(SONG, Revision) { NewIds } shouldBe NewIds
            cache.idsOf("$SONG-1", Revision) { error("read again") } shouldBe
                RecordingIds(isrc = "I")
        }

        test("a damaged cache file is ignored") {
            val file = cacheFile()
            file.remember(SONG, Revision, StoredIds)
            file.writeText("{ not json")

            RecordingIdCache(file).idsOf(SONG, Revision) { NewIds } shouldBe NewIds
        }
    })
