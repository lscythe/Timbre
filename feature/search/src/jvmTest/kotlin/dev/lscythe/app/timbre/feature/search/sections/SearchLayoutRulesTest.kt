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

package dev.lscythe.app.timbre.feature.search.sections

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import dev.lscythe.app.timbre.core.i18n.UiText
import dev.lscythe.app.timbre.core.model.SourceId
import dev.lscythe.app.timbre.core.model.TrackId
import dev.lscythe.app.timbre.core.ui.model.TrackUi
import dev.lscythe.app.timbre.domain.library.search.SearchCategory
import dev.lscythe.app.timbre.domain.radio.RadioSourceId
import dev.lscythe.app.timbre.feature.search.SearchSourceStatusUi
import dev.lscythe.app.timbre.feature.search.SearchTrackItemUi
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import kotlinx.collections.immutable.toImmutableList

private fun tracks(count: Int) =
    List(count) { index ->
            SearchTrackItemUi(
                track =
                    TrackUi(
                        id = TrackId("$index"),
                        title = "Song $index",
                        artistDisplayName = "Artist",
                        subtitle = "Artist",
                        durationMs = 0,
                        formattedDuration = "0:00",
                        glyphSeed = "$index",
                    ),
                sourceBadge = null,
                isPlaying = false,
            )
        }
        .toImmutableList()

private fun source(
    id: SourceId,
    isCompleted: Boolean = true,
    isOffline: Boolean = false,
) = SearchSourceStatusUi(id, UiText.Dynamic(id.value), isCompleted, isOffline)

private val Server = SourceId("server")

class SearchLayoutRulesTest :
    FunSpec({
        test("a lone card keeps outer corners and grouped cards use small inner corners") {
            groupedCardShape(0, 1) shouldBe RoundedCornerShape(20.dp)
            groupedCardShape(0, 3) shouldBe RoundedCornerShape(20.dp, 20.dp, 6.dp, 6.dp)
            groupedCardShape(1, 3) shouldBe RoundedCornerShape(6.dp)
            groupedCardShape(2, 3) shouldBe RoundedCornerShape(6.dp, 6.dp, 20.dp, 20.dp)
        }

        test("the all chip shows four songs and offers the rest") {
            val preview = songsPreview(tracks(5), SearchCategory.ALL)

            preview.rows shouldHaveSize 4
            preview.hasMore.shouldBeTrue()
        }

        test("four songs on the all chip have nothing more to offer") {
            songsPreview(tracks(4), SearchCategory.ALL).hasMore.shouldBeFalse()
        }

        test("the songs chip shows every song") {
            val preview = songsPreview(tracks(9), SearchCategory.SONGS)

            preview.rows shouldHaveSize 9
            preview.hasMore.shouldBeFalse()
        }

        test("radio is the only offline source") {
            isOnlyRadioOffline(listOf(source(RadioSourceId, isOffline = true))).shouldBeTrue()
            isOnlyRadioOffline(listOf(source(Server), source(RadioSourceId))).shouldBeFalse()
            isOnlyRadioOffline(emptyList()).shouldBeFalse()
        }

        test("the offline tip leaves radio out, since it has no songs") {
            val server = source(Server, isOffline = true)

            offlineSongSources(listOf(server, source(RadioSourceId, isOffline = true)))
                .shouldContainExactly(server)
        }

        test("an offline source is not reported as still searching") {
            sourceProgress(source(Server, isCompleted = false, isOffline = true)) shouldBe
                SourceProgress.OFFLINE
            sourceProgress(source(Server, isCompleted = false)) shouldBe SourceProgress.SEARCHING
            sourceProgress(source(Server)) shouldBe SourceProgress.DONE
        }

        test("album covers cycle through three shapes") {
            albumCoverShape(0) shouldBe RoundedCornerShape(24.dp)
            albumCoverShape(1) shouldBe CircleShape
            albumCoverShape(2) shouldBe RoundedCornerShape(24.dp, 24.dp, 8.dp, 8.dp)
            albumCoverShape(3) shouldBe albumCoverShape(0)
        }

        test("the stagger stops growing for rows far down the list") {
            riseDelayMillis(0) shouldBe 0
            riseDelayMillis(2) shouldBe 120
            riseDelayMillis(40) shouldBe riseDelayMillis(6)
        }

        test("browse patterns stay inside their square") {
            BrowsePattern.entries.forEach { pattern ->
                val dots = buildBrowsePattern(pattern).dots

                dots
                    .all { dot ->
                        dot.x - dot.radius >= 0f &&
                            dot.x + dot.radius <= 1f &&
                            dot.y - dot.radius >= 0f &&
                            dot.y + dot.radius <= 1f
                    }
                    .shouldBeTrue()
            }
        }
    })
