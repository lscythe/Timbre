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

package dev.lscythe.app.timbre.core.designsystem.component.loading

import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.floats.plusOrMinus
import io.kotest.matchers.shouldBe

class TimbrePullToRefreshTest :
    FunSpec({
        test("pull lit dot count lights one dot per eighth of the threshold") {
            pullLitDotCount(distanceFraction = 0f, dotCount = 8) shouldBe 0
            pullLitDotCount(distanceFraction = 0.125f, dotCount = 8) shouldBe 1
            pullLitDotCount(distanceFraction = 0.5f, dotCount = 8) shouldBe 4
            pullLitDotCount(distanceFraction = 0.99f, dotCount = 8) shouldBe 7
            pullLitDotCount(distanceFraction = 1.0f, dotCount = 8) shouldBe 8
            pullLitDotCount(distanceFraction = 1.5f, dotCount = 8) shouldBe 8
        }

        test("resolve pull phase follows refreshing, done, release, and pull precedence") {
            resolvePullPhase(
                isRefreshing = true,
                isFoldingOut = true,
                distanceFraction = 0.2f,
            ) shouldBe PullRefreshPhase.REFRESHING
            resolvePullPhase(
                isRefreshing = false,
                isFoldingOut = true,
                distanceFraction = 1.2f,
            ) shouldBe PullRefreshPhase.DONE
            resolvePullPhase(
                isRefreshing = false,
                isFoldingOut = false,
                distanceFraction = 1.0f,
            ) shouldBe PullRefreshPhase.RELEASE
            resolvePullPhase(
                isRefreshing = false,
                isFoldingOut = false,
                distanceFraction = 0.4f,
            ) shouldBe PullRefreshPhase.PULL
        }

        test("pull ring dot offset factor collapses ring to center during fold out") {
            pullRingDotOffsetFactor(foldProgress = 0f) shouldBe 1f
            pullRingDotOffsetFactor(foldProgress = 0.5f) shouldBe 0.5f
            pullRingDotOffsetFactor(foldProgress = 1f) shouldBe 0f
            pullRingDotOffsetFactor(foldProgress = 1.4f) shouldBe 0f
        }

        test("pill stays centred in the gap the pull opens above the content") {
            computePillTranslationY(distanceFraction = 0f, thresholdPx = 72f, pillSizePx = 44f)
                .shouldBe(-22f plusOrMinus 0.01f)
            computePillTranslationY(distanceFraction = 1f, thresholdPx = 72f, pillSizePx = 44f)
                .shouldBe(14f plusOrMinus 0.01f)
        }

        test("pill grows with the pull, pops when armed and shrinks as it folds away") {
            pullPillScale(distanceFraction = 0f, armed = 0f, fold = 0f) shouldBe
                (0.6f plusOrMinus 0.01f)
            pullPillScale(distanceFraction = 1f, armed = 0f, fold = 0f) shouldBe
                (1f plusOrMinus 0.01f)
            pullPillScale(distanceFraction = 1.2f, armed = 1f, fold = 0f) shouldBe
                (1.13f plusOrMinus 0.01f)
            pullPillScale(distanceFraction = 1f, armed = 0f, fold = 1f) shouldBe
                (0.6f plusOrMinus 0.01f)
        }

        test("pill fades in at the start of the pull and out as it folds") {
            pullPillAlpha(distanceFraction = 0f, fold = 0f) shouldBe 0f
            pullPillAlpha(distanceFraction = 0.5f, fold = 0f) shouldBe 1f
            pullPillAlpha(distanceFraction = 1f, fold = 0.5f) shouldBe 0.5f
            pullPillAlpha(distanceFraction = 1f, fold = 1f) shouldBe 0f
        }

        test("computePullContentTranslationY scales with distance and clamps at max pull") {
            computePullContentTranslationY(distanceFraction = 0f, thresholdPx = 100f) shouldBe 0f
            computePullContentTranslationY(distanceFraction = 0.5f, thresholdPx = 100f) shouldBe 50f
            computePullContentTranslationY(distanceFraction = 1f, thresholdPx = 100f) shouldBe 100f
            computePullContentTranslationY(distanceFraction = 1.8f, thresholdPx = 100f) shouldBe
                (120f plusOrMinus 0.01f)
            computePullContentTranslationY(distanceFraction = -0.5f, thresholdPx = 100f) shouldBe 0f
        }
    })
