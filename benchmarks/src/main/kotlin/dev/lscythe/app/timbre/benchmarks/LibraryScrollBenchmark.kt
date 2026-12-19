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

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Frame-timing Macrobenchmark measuring scroll jank (`frameDurationCpuMs` and `frameOverrunMs`)
 * while flinging through the populated Library tracks list.
 */
@LargeTest
@RunWith(AndroidJUnit4::class)
class LibraryScrollBenchmark {
    @get:Rule val benchmarkRule: MacrobenchmarkRule = MacrobenchmarkRule()

    @Test
    fun scrollLibraryTracks() {
        val targetPackage =
            InstrumentationRegistry.getArguments().getString(ARG_TARGET_APP_ID)
                ?: BuildConfig.TARGET_APP_ID

        benchmarkRule.measureRepeated(
            packageName = targetPackage,
            metrics = listOf(FrameTimingMetric()),
            compilationMode = CompilationMode.Partial(),
            iterations = ITERATIONS,
            startupMode = null,
            setupBlock = {
                if (iteration == null || iteration == 0) {
                    BenchmarkLibraryHelper.grantAudioPermissions(device, targetPackage)
                    pressHome()
                    startActivityAndWait()
                    BenchmarkLibraryHelper.ensureLocalScan(device)
                    BenchmarkLibraryHelper.openDeviceFiles(device)
                }
            },
        ) {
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
        }
    }

    private companion object {
        const val ARG_TARGET_APP_ID = "targetAppId"
        const val ITERATIONS = 5
        const val SWIPE_REPEATS = 3
        const val FLING_SETTLE_MS = 450L
        const val SWIPE_TOP_FRACTION = 0.25f
        const val SWIPE_BOTTOM_FRACTION = 0.75f
        const val SWIPE_STEPS = 12
    }
}
