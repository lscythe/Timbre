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

class StorageFolderTest :
    FunSpec({
        context("tree uris") {
            test("maps the primary volume and decodes the path") {
                storageFolderFromTreeUri(
                    "content://com.android.externalstorage.documents/tree/primary%3AMusic%2FJazz",
                ) shouldBe StorageFolder("external_primary", "Music/Jazz")
            }

            test("maps other volumes to the lowercase media store name") {
                storageFolderFromTreeUri(
                    "content://com.android.externalstorage.documents/tree/1234-ABCD%3AMusic",
                ) shouldBe StorageFolder("1234-abcd", "Music")
            }

            test("an empty path means the whole volume") {
                storageFolderFromTreeUri(
                    "content://com.android.externalstorage.documents/tree/primary%3A",
                ) shouldBe StorageFolder("external_primary", "")
            }

            test("ignores a document suffix and other providers") {
                storageFolderFromTreeUri(
                    "content://com.android.externalstorage.documents/tree/primary%3AMusic" +
                        "/document/primary%3AMusic%2FA",
                ) shouldBe StorageFolder("external_primary", "Music")
                storageFolderFromTreeUri("content://com.example.cloud/tree/abc") shouldBe null
                storageFolderFromTreeUri("/home/me/Music") shouldBe null
            }
        }

        context("directories") {
            test("primary storage is just the path") {
                StorageFolder("external_primary", "Music/Podcasts").fullDirectory() shouldBe
                    "Music/Podcasts"
            }

            test("an SD card is prefixed with its label") {
                StorageFolder("1234-5678", "Music").fullDirectory() shouldBe
                    "SD card 1234-5678/Music"
                StorageFolder("1234-5678", "").fullDirectory() shouldBe "SD card 1234-5678"
            }

            test("media store rows map to a folder") {
                mediaStoreFolder("external_primary", "Music/Pod/") shouldBe
                    StorageFolder("external_primary", "Music/Pod")
                mediaStoreFolder("1234-5678", "Music/") shouldBe StorageFolder("1234-5678", "Music")
                mediaStoreFolder("external_primary", null) shouldBe null
            }

            test("legacy data paths map to a folder") {
                storageFolderFromDataPath("/storage/emulated/0/Music/Pod/a.mp3") shouldBe
                    StorageFolder("external_primary", "Music/Pod")
                storageFolderFromDataPath("/sdcard/Music/a.mp3") shouldBe
                    StorageFolder("external_primary", "Music")
                storageFolderFromDataPath("/storage/1234-5678/Music/a.mp3") shouldBe
                    StorageFolder("1234-5678", "Music")
                storageFolderFromDataPath("/storage/1234-5678/a.mp3") shouldBe
                    StorageFolder("1234-5678", "")
                storageFolderFromDataPath("/data/other/a.mp3") shouldBe null
            }
        }

        context("keeping media store tracks") {
            val matcher = SkippedFolderMatcher(listOf("Recordings"))
            val music = StorageFolder("external_primary", "Music")

            test("without picked folders everything outside skipped folders is kept") {
                keepMediaStoreTrack(
                    StorageFolder("external_primary", "Music/Jazz"),
                    emptyList(),
                    false,
                    matcher,
                ) shouldBe true
                keepMediaStoreTrack(
                    StorageFolder("external_primary", "Music/Recordings"),
                    emptyList(),
                    false,
                    matcher,
                ) shouldBe false
                keepMediaStoreTrack(null, emptyList(), false, matcher) shouldBe true
            }

            fun primary(path: String) = StorageFolder("external_primary", path)

            fun keptWhenPicked(folder: StorageFolder?, picked: List<StorageFolder>): Boolean =
                keepMediaStoreTrack(folder, picked, true, matcher)

            test("picked folders limit tracks to whole segments, case-insensitively") {
                val picked = listOf(music)
                keptWhenPicked(primary("music/Jazz"), picked) shouldBe true
                keptWhenPicked(primary("Music"), picked) shouldBe true
                keptWhenPicked(primary("MusicBackup"), picked) shouldBe false
                keptWhenPicked(StorageFolder("1234-5678", "Music"), picked) shouldBe false
                keptWhenPicked(null, picked) shouldBe false
            }

            test("a picked volume root keeps the whole volume") {
                val picked = listOf(StorageFolder("1234-5678", ""))
                keptWhenPicked(StorageFolder("1234-5678", "Any/Where"), picked) shouldBe true
            }

            test("restricting with no usable pick keeps nothing") {
                keptWhenPicked(music, emptyList()) shouldBe false
            }

            test("the picked folder is the scan root so picking Recordings still works") {
                val picked = listOf(primary("Recordings"))
                keptWhenPicked(primary("Recordings"), picked) shouldBe true
                keptWhenPicked(primary("Recordings/Old"), picked) shouldBe true
                keptWhenPicked(primary("Recordings/Recordings"), picked) shouldBe false
            }

            test("the deepest picked folder is the scan root") {
                val picked = listOf(music, primary("Music/Recordings"))
                keptWhenPicked(primary("Music/Recordings"), picked) shouldBe true
            }
        }

        context("playlist ids") {
            test("is stable from volume, relative path and file name") {
                val id = stablePlaylistId("external_primary", "Playlists/", "mix.m3u", "x")
                id shouldBe "external_primary:Playlists/mix.m3u"
            }

            test("falls back to the uri when the path is missing") {
                stablePlaylistId("external_primary", null, "mix.m3u", "content://x/1") shouldBe
                    "content://x/1"
                stablePlaylistId(null, "Playlists/", null, "content://x/1") shouldBe "content://x/1"
            }
        }
    })
