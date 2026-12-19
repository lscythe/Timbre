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

package dev.lscythe.app.timbre.benchmarks

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Until
import java.util.regex.Pattern
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates both the DEX Startup Profile (cold launch only, for `dexLayoutOptimization`) and the
 * ART Baseline Profile (local library scan + Tracks/Albums/Artists browsing & scrolling).
 *
 * Run one flavor at a time via:
 * - `./gradlew :app:android:generateFossReleaseBaselineProfile` (`mise run android:profile:foss`)
 * - `./gradlew :app:android:generatePlaystoreReleaseBaselineProfile` (`mise run
 *   android:profile:playstore`)
 */
@LargeTest
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {
    @get:Rule val rule: BaselineProfileRule = BaselineProfileRule()

    @Test
    fun generateStartupProfile() {
        val targetPackage = resolveTargetPackage()
        rule.collect(
            packageName = targetPackage,
            maxIterations = STARTUP_MAX_ITERATIONS,
            stableIterations = STABLE_ITERATIONS,
            includeInStartupProfile = true,
        ) {
            BenchmarkLibraryHelper.grantAudioPermissions(device, targetPackage)
            pressHome()
            startActivityAndWait()
        }
    }

    @Test
    fun generateBaselineProfile() {
        val targetPackage = resolveTargetPackage()
        rule.collect(
            packageName = targetPackage,
            maxIterations = BASELINE_MAX_ITERATIONS,
            stableIterations = STABLE_ITERATIONS,
            includeInStartupProfile = false,
        ) {
            BenchmarkLibraryHelper.grantAudioPermissions(device, targetPackage)
            pressHome()
            startActivityAndWait()

            BenchmarkLibraryHelper.ensureLocalScan(device)
            BenchmarkLibraryHelper.openDeviceFiles(device)

            val centerX = device.displayWidth / 2
            val topY = (device.displayHeight * SWIPE_TOP_FRACTION).toInt()
            val bottomY = (device.displayHeight * SWIPE_BOTTOM_FRACTION).toInt()
            repeat(SWIPE_REPEATS) {
                device.swipe(centerX, bottomY, centerX, topY, SWIPE_STEPS)
                Thread.sleep(FLING_SETTLE_MS)
            }
            repeat(SWIPE_REPEATS) {
                device.swipe(centerX, topY, centerX, bottomY, SWIPE_STEPS)
                Thread.sleep(FLING_SETTLE_MS)
            }

            device
                .wait(Until.findObject(chipSelector(ALBUMS_CHIP_LABEL)), UI_WAIT_TIMEOUT_MS)
                ?.click()
            Thread.sleep(SETTLE_DELAY_MS)
            device.swipe(centerX, bottomY, centerX, topY, SWIPE_STEPS)
            Thread.sleep(FLING_SETTLE_MS)

            device
                .wait(Until.findObject(chipSelector(ARTISTS_CHIP_LABEL)), UI_WAIT_TIMEOUT_MS)
                ?.click()
            Thread.sleep(SETTLE_DELAY_MS)
            device.swipe(centerX, bottomY, centerX, topY, SWIPE_STEPS)
            Thread.sleep(FLING_SETTLE_MS)

            device
                .wait(Until.findObject(chipSelector(SONGS_CHIP_LABEL)), UI_WAIT_TIMEOUT_MS)
                ?.click()
            Thread.sleep(SETTLE_DELAY_MS)
        }
    }

    private fun chipSelector(label: String): BySelector =
        By.text(Pattern.compile(label, Pattern.CASE_INSENSITIVE))

    private fun resolveTargetPackage(): String =
        InstrumentationRegistry.getArguments().getString(ARG_TARGET_APP_ID)
            ?: BuildConfig.TARGET_APP_ID

    private companion object {
        const val ARG_TARGET_APP_ID = "targetAppId"
        const val STARTUP_MAX_ITERATIONS = 3
        const val BASELINE_MAX_ITERATIONS = 4
        const val STABLE_ITERATIONS = 2
        const val SONGS_CHIP_LABEL = "Songs"
        const val ALBUMS_CHIP_LABEL = "Albums"
        const val ARTISTS_CHIP_LABEL = "Artists"
        const val UI_WAIT_TIMEOUT_MS = 5_000L
        const val SETTLE_DELAY_MS = 500L
        const val FLING_SETTLE_MS = 400L
        const val SWIPE_REPEATS = 2
        const val SWIPE_TOP_FRACTION = 0.25f
        const val SWIPE_BOTTOM_FRACTION = 0.75f
        const val SWIPE_STEPS = 12
    }
}
