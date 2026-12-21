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

class SkippedFolderMatcherTest :
    FunSpec({
        test("a single segment rule matches a directory below the scan root case-insensitively") {
            val matcher = SkippedFolderMatcher(listOf(" WhatsApp Audio "))

            matcher.isSkipped("/home/me/Music/whatsapp audio/2024", "/home/me/Music") shouldBe true
        }

        test("a single segment rule never matches the scan root, its parents or nothing below") {
            val matcher = SkippedFolderMatcher(listOf("Recordings"))

            matcher.isSkipped("/home/me/Recordings", "/home/me/Recordings") shouldBe false
            matcher.isSkipped("/home/me/Recordings/Deep", "/home/me/Recordings") shouldBe false
            val parentNamedRecordings = "/home/Recordings/me/Music"
            matcher.isSkipped(parentNamedRecordings, parentNamedRecordings) shouldBe false
            matcher.isSkipped("/home/me/Recordings/Deep", "/home/me") shouldBe true
        }

        test("a rule with slashes matches whole leading segments only") {
            val matcher = SkippedFolderMatcher(listOf("Music/Pod"))

            matcher.isSkipped("Music/Podcasts") shouldBe false
            matcher.isSkipped("Music/Pod") shouldBe true
            matcher.isSkipped("Music/Pod/Show 1") shouldBe true
            matcher.isSkipped("Backup/Music/Pod") shouldBe false
        }

        test("backslashes and Windows drive paths are normalised") {
            val matcher = SkippedFolderMatcher(listOf("""C:\Users\Me\Music\Pod"""))

            matcher.isSkipped("C:/Users/Me/Music/Pod/Show", "C:/Users/Me/Music") shouldBe true
            matcher.isSkipped("c:/users/me/music/other", "C:/Users/Me/Music") shouldBe false
        }

        test("blank rules and an empty list skip nothing") {
            SkippedFolderMatcher(listOf("", "  ", "/")).isSkipped("Music/Any") shouldBe false
            SkippedFolderMatcher(emptyList()).isSkipped("Music/Any") shouldBe false
        }

        test("an SD card rule matches the volume prefixed directory") {
            val matcher = SkippedFolderMatcher(listOf("SD card 1234-5678/Music"))

            matcher.isSkipped("SD card 1234-5678/Music/Jazz") shouldBe true
            matcher.isSkipped("Music/Jazz") shouldBe false
        }
    })
