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

package dev.lscythe.app.timbre.feature.settings.localfiles

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe

private const val STORAGE = "content://com.android.externalstorage.documents/tree"

class FolderLabelTest :
    FunSpec({
        test("labels a nested folder on internal storage by its relative path") {
            folderLabel("$STORAGE/primary%3AMusic%2FExtra") shouldBe "Music/Extra"
        }

        test("labels the root of internal storage") {
            folderLabel("$STORAGE/primary%3A") shouldBe "Internal storage"
        }

        test("labels a folder on removable storage with the volume id") {
            folderLabel("$STORAGE/1234-5678%3AAlbums") shouldBe "SD card 1234-5678/Albums"
        }

        test("labels the root of removable storage") {
            folderLabel("$STORAGE/1234-5678%3A") shouldBe "SD card 1234-5678"
        }

        test("ignores a document suffix after the tree id") {
            folderLabel("$STORAGE/primary%3AMusic/document/primary%3AMusic%2FSong") shouldBe "Music"
        }

        test("decodes multibyte characters") {
            folderLabel("$STORAGE/primary%3A%E9%9F%B3%E6%A5%BD") shouldBe "音楽"
        }

        test("falls back to the last decoded path segment for other providers") {
            folderLabel("content://com.example.documents/tree/Cloud%20Music") shouldBe "Cloud Music"
        }

        test("keeps plain paths unchanged") {
            folderLabel("/home/user/Music") shouldBe "/home/user/Music"
            folderLabel("C:\\Music") shouldBe "C:\\Music"
        }

        test("keeps malformed escapes as typed") {
            folderLabel("content://com.example.documents/tree/100%") shouldBe "100%"
        }
    })
