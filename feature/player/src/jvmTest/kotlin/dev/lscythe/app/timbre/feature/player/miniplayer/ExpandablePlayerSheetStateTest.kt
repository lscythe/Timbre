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

package dev.lscythe.app.timbre.feature.player.miniplayer

import androidx.compose.ui.unit.dp
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.shouldBeGreaterThan
import io.kotest.matchers.shouldBe

class ExpandablePlayerSheetStateTest :
    FunSpec({
        val layoutInput =
            PlayerSheetLayoutInput(
                viewportWidth = 412.dp,
                viewportHeight = 915.dp,
                collapsedBottomInset = 80.dp,
                collapsedStartInset = 0.dp,
                statusBarTopInset = 32.dp,
                isPlaybackActive = true,
            )

        test("fling velocity overrides drag threshold in both directions") {
            shouldExpandPlayerOnRelease(
                currentFraction = 0.08f,
                velocityYPxPerSec = -900f,
                flingVelocityThresholdPx = 420f,
                isExpandedAtStart = false,
            ) shouldBe true

            shouldExpandPlayerOnRelease(
                currentFraction = 0.92f,
                velocityYPxPerSec = 900f,
                flingVelocityThresholdPx = 420f,
                isExpandedAtStart = true,
            ) shouldBe false
        }

        test("slow release settles based on starting state thresholds") {
            shouldExpandPlayerOnRelease(
                currentFraction = 0.30f,
                velocityYPxPerSec = 0f,
                flingVelocityThresholdPx = 420f,
                isExpandedAtStart = false,
            ) shouldBe true

            shouldExpandPlayerOnRelease(
                currentFraction = 0.70f,
                velocityYPxPerSec = 0f,
                flingVelocityThresholdPx = 420f,
                isExpandedAtStart = true,
            ) shouldBe false
        }

        test("morph metrics interpolate smoothly from mini capsule to full Now Playing") {
            val collapsed = computePlayerSheetMorphMetrics(fraction = 0f, input = layoutInput)
            collapsed.isMorphing shouldBe false
            collapsed.topCornerRadius shouldBe 19.dp
            collapsed.bottomCornerRadius shouldBe 19.dp
            collapsed.sheetHeight shouldBe MiniPlayerCapsuleHeight
            collapsed.miniContentAlpha shouldBe 1f
            collapsed.expandedContentAlpha shouldBe 0f

            val mid = computePlayerSheetMorphMetrics(fraction = 0.5f, input = layoutInput)
            mid.isMorphing shouldBe true
            mid.backdropAlpha shouldBeGreaterThan 0f
            (mid.sharedArtworkSize > 48.dp) shouldBe true
            (mid.sharedPlayWidth > 48.dp) shouldBe true

            val expanded = computePlayerSheetMorphMetrics(fraction = 1f, input = layoutInput)
            expanded.isMorphing shouldBe false
            expanded.topCornerRadius shouldBe 0.dp
            expanded.bottomCornerRadius shouldBe 0.dp
            expanded.bottomOffset shouldBe 0.dp
            expanded.sheetHeight shouldBe layoutInput.viewportHeight
            expanded.miniContentAlpha shouldBe 0f
            expanded.expandedContentAlpha shouldBe 1f
        }

        test("docked mode spans full width flush with the bottom edge and clears system nav bar") {
            val dockedInput = layoutInput.copy(dockProgress = 1f, systemBottomInset = 24.dp)
            val docked = computePlayerSheetMorphMetrics(fraction = 0f, input = dockedInput)
            docked.startInset shouldBe 0.dp
            docked.endInset shouldBe 0.dp
            docked.bottomOffset shouldBe 0.dp
            docked.topCornerRadius shouldBe 0.dp
            docked.bottomCornerRadius shouldBe 0.dp
            docked.borderAlpha shouldBe 0f
            docked.sheetHeight shouldBe MiniPlayerCapsuleHeight + 24.dp
        }

        test("measured expanded rects drive exact pixel-accurate endpoints") {
            val measuredArtwork =
                MorphRectDp(left = 40.dp, top = 162.dp, width = 332.dp, height = 332.dp)
            val measuredPlay =
                MorphRectDp(left = 158.dp, top = 710.dp, width = 96.dp, height = 66.dp)
            val measuredInput =
                layoutInput.copy(
                    expandedArtworkRect = measuredArtwork,
                    expandedPlayRect = measuredPlay,
                )

            val expanded = computePlayerSheetMorphMetrics(fraction = 1f, input = measuredInput)
            expanded.sharedArtworkX shouldBe 40.dp
            expanded.sharedArtworkY shouldBe 162.dp
            expanded.sharedArtworkSize shouldBe 332.dp
            expanded.sharedPlayX shouldBe 158.dp
            expanded.sharedPlayY shouldBe 710.dp
            expanded.sharedPlayWidth shouldBe 96.dp
            expanded.sharedPlayHeight shouldBe 66.dp
        }
    })
