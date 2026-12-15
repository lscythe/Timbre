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

package dev.lscythe.app.timbre.core.i18n

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.test.runTest

class UiTextTest :
    FunSpec({
        test("UiText.Dynamic holds raw string value and resolves directly") {
            runTest {
                val text = UiText.Dynamic("Timbre")
                text.value shouldBe "Timbre"
                text.resolve() shouldBe "Timbre"
            }
        }

        test("UiText.Resource supports vararg construction and structural equality") {
            val fromList = UiText.Resource(I18nRes.string.app_name, persistentListOf("a", 1))
            val fromVararg = UiText.Resource(I18nRes.string.app_name, "a", 1)
            val empty = UiText.Resource(I18nRes.string.app_name)

            fromVararg shouldBe fromList
            fromVararg.args.shouldContainExactly("a", 1)
            empty.args.shouldBeEmpty()
        }

        test("UiText.Plural supports vararg construction and structural equality") {
            val fromList =
                UiText.Plural(
                    res = I18nRes.plurals.common_song_count,
                    quantity = 3,
                    args = persistentListOf(3),
                )
            val fromVararg = UiText.Plural(I18nRes.plurals.common_song_count, 3, 3)
            val empty = UiText.Plural(I18nRes.plurals.common_song_count, 1)

            fromVararg shouldBe fromList
            fromVararg.quantity shouldBe 3
            fromVararg.args.shouldContainExactly(3)
            empty.args.shouldBeEmpty()
        }

        test("UiText.Joined supports vararg construction, default separator, and resolves parts") {
            runTest {
                val joined =
                    UiText.Joined(
                        UiText.Dynamic("FLAC"),
                        UiText.Dynamic(""),
                        UiText.Dynamic("24-bit"),
                    )
                joined.separator shouldBe " · "
                joined.parts shouldBe
                    persistentListOf(
                        UiText.Dynamic("FLAC"),
                        UiText.Dynamic(""),
                        UiText.Dynamic("24-bit"),
                    )
                joined.resolve() shouldBe "FLAC · 24-bit"

                val customSeparator =
                    UiText.Joined(
                        UiText.Dynamic("Artist"),
                        UiText.Dynamic("Album"),
                        separator = " — ",
                    )
                customSeparator.resolve() shouldBe "Artist — Album"
            }
        }

        test("normalizeLanguageTag trims tags and maps null or blank to null") {
            normalizeLanguageTag(null) shouldBe null
            normalizeLanguageTag("") shouldBe null
            normalizeLanguageTag("   \t\n  ") shouldBe null
            normalizeLanguageTag(" en ") shouldBe "en"
            normalizeLanguageTag("en") shouldBe "en"
            normalizeLanguageTag(" zh-Hant-TW ") shouldBe "zh-Hant-TW"
        }
    })
