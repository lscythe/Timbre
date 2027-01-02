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

import dev.lscythe.app.timbre.core.model.LyricsLine
import dev.lscythe.app.timbre.core.model.LyricsWord
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe

private fun crlf(vararg rows: String): String = rows.joinToString("\r\n")

private fun lrc(text: String): List<LyricsLine> = parseLyrics(LyricsFormat.LRC, text)

private fun ttml(body: String): List<LyricsLine> =
    parseLyrics(
        LyricsFormat.TTML,
        """<?xml version="1.0"?><tt xmlns:ttm="x"><head><metadata><p>no</p></metadata></head>""" +
            """<body dur="9.000"><div>$body</div></body></tt>""",
    )

class LyricsParserTest :
    FunSpec({
        test("the format is told apart by how the text starts") {
            detectLyricsFormat("\uFEFF  <tt xmlns=\"x\"/>") shouldBe LyricsFormat.TTML
            detectLyricsFormat("<?xml version=\"1.0\"?><tt/>") shouldBe LyricsFormat.TTML
            detectLyricsFormat("[ar:Someone]\n[00:01.00]Paper boats") shouldBe LyricsFormat.LRC
            detectLyricsFormat("Paper boats [at 12:00]") shouldBe LyricsFormat.PLAIN
        }

        test("plain text keeps single blank lines and drops the outer ones") {
            val text = crlf("\uFEFF", "", "Paper boats", "", "", "Glass tide", "", "")

            parseLyrics(LyricsFormat.PLAIN, text)
                .map(LyricsLine::text)
                .shouldContainExactly("Paper boats", "", "Glass tide")
        }

        test("LRC lines are sorted, end at the next line and may repeat") {
            val text =
                crlf("\uFEFF[ti:Boats]", "[00:12.5][00:02]Glass", "[00:05.250]Paper", "[00:07.00]")

            lrc(text)
                .shouldContainExactly(
                    LyricsLine("Glass", 2_000L, 5_250L),
                    LyricsLine("Paper", 5_250L, 7_000L),
                    LyricsLine("", 7_000L, 12_500L),
                    LyricsLine("Glass", 12_500L, null),
                )
        }

        test("a positive LRC offset makes the lyrics earlier") {
            lrc("[offset:+500]\n[00:02.00]Paper\n[00:00.20]Boats")
                .map(LyricsLine::startMs)
                .shouldContainExactly(0L, 1_500L)
            lrc("[offset:-500]\n[00:02.00]Paper").single().startMs shouldBe 2_500L
        }

        test("LRC word tags become words that follow each repeat of the line") {
            val lines =
                lrc("[00:01.00][00:11.00]<00:01.00>Paper <00:01.40>boats<00:01.90>\n[00:03.00]Tide")

            lines[0].text shouldBe "Paper boats"
            lines[0]
                .words
                .shouldContainExactly(
                    LyricsWord("Paper ", 1_000L, 1_400L),
                    LyricsWord("boats", 1_400L, 1_900L),
                )
            lines[2]
                .words
                .shouldContainExactly(
                    LyricsWord("Paper ", 11_000L, 11_400L),
                    LyricsWord("boats", 11_400L, 11_900L),
                )
        }

        test("broken LRC tags are ignored") {
            lrc(crlf("[00:]x", "[99999999999999999999:00]y", "[1:02:03.00]Late", "[oops"))
                .map(LyricsLine::startMs)
                .shouldContainExactly(3_723_000L)
        }

        test("TTML spans are words when spaced and syllables when adjacent") {
            val line =
                ttml(
                        """<p begin="0:01.000" end="4.000s">""" +
                            """<span begin="1.000" end="1500ms">Pa</span>""" +
                            """<span begin="1.500" end="2.000">per</span> """ +
                            """<span begin="2.000" end="3.000">boats</span></p>""",
                    )
                    .single()

            line.text shouldBe "Paper boats"
            line.startMs shouldBe 1_000L
            line.endMs shouldBe 4_000L
            line.words.shouldContainExactly(
                LyricsWord("Pa", 1_000L, 1_500L),
                LyricsWord("per ", 1_500L, 2_000L),
                LyricsWord("boats", 2_000L, 3_000L),
            )
        }

        test("TTML background vocals follow their line and translations are skipped") {
            val lines =
                ttml(
                    """<p begin="1.0" end="3.0"><span begin="1.0" end="2.0">Tide</span>""" +
                        """<span ttm:role="x-bg"><span begin="2.0" end="2.5">(glass</span> """ +
                        """<span begin="2.5" end="3.0">tide)</span></span>""" +
                        """<span ttm:role="x-translation">Marea</span>""" +
                        """<span ttm:role="x-roman">tido</span></p>""" +
                        """<p begin="1:02:03.5" end="1:02:04">Salt &amp; &#x72;&#97;in<br/>""" +
                        """<![CDATA[<now>]]><!-- no --></p>""",
                )

            lines
                .map(LyricsLine::text)
                .shouldContainExactly("Tide", "(glass tide)", "Salt & rain <now>")
            lines.map(LyricsLine::isBackground).shouldContainExactly(false, true, false)
            lines[1].startMs shouldBe 2_000L
            lines[1].endMs shouldBe 3_000L
            lines[2].startMs shouldBe 3_723_500L
            lines[2].words.shouldBeEmpty()
        }

        test("broken TTML gives no lines") {
            val whole = """<tt><body><p begin="1"><span begin="1">a</span></p></body></tt>"""

            (0..<whole.length).forEach { length ->
                parseLyrics(LyricsFormat.TTML, whole.take(length)).shouldBeEmpty()
            }
            parseLyrics(LyricsFormat.TTML, "<tt><body></p></body></tt>").shouldBeEmpty()
            parseLyrics(LyricsFormat.TTML, "<tt><body><!-- <p>x</p>").shouldBeEmpty()
            parseLyrics(LyricsFormat.TTML, "<tt>" + "<a>".repeat(100_000)).shouldBeEmpty()
        }

        test("lyricsfile words end at the next word and then at the line end") {
            val lines =
                parseLyrics(
                    LyricsFormat.LYRICSFILE,
                    """
                    version: '1.0'
                    metadata:
                      title: Boats
                    lines:
                    - text: I've seen paper
                      start_ms: 1000
                      end_ms: 2000
                      words:
                      - text: 'I''ve '
                        start_ms: 1100
                      - text: "seen "
                        start_ms: 1300
                        end_ms: 1400
                      - text: paper
                        start_ms: 1500
                    - text: "Glass \"tide\""
                      start_ms: 3000
                    plain: |-
                      I've seen paper
                    """
                        .trimIndent(),
                )

            lines
                .first()
                .words
                .shouldContainExactly(
                    LyricsWord("I've ", 1_100L, 1_300L),
                    LyricsWord("seen ", 1_300L, 1_400L),
                    LyricsWord("paper", 1_500L, 2_000L),
                )
            lines[1] shouldBe LyricsLine("Glass \"tide\"", 3_000L, null)
        }

        test("a lyricsfile of another shape gives no lines") {
            val block = crlf("lines:", "- text: |-", "    Tide", "  start_ms: 1")
            val wordedTime = crlf("lines:", "- text: Tide", "  start_ms: soon")

            parseLyrics(LyricsFormat.LYRICSFILE, block).shouldBeEmpty()
            parseLyrics(LyricsFormat.LYRICSFILE, wordedTime).shouldBeEmpty()
        }
    })
