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

import android.os.Build
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until

internal object BenchmarkLibraryHelper {
    private const val LIBRARY_TAB_LABEL = "Library"
    private const val SCAN_LIBRARY_LABEL = "Scan library"
    private const val SCANNING_LABEL = "Scanning"
    private const val EMPTY_LIBRARY_TITLE = "Your library is empty"
    private const val UI_WAIT_TIMEOUT_MS = 5_000L
    private const val EMPTY_CHECK_TIMEOUT_MS = 800L
    private const val SCAN_START_TIMEOUT_MS = 3_000L
    private const val SCAN_COMPLETE_TIMEOUT_MS = 45_000L
    private const val SETTLE_DELAY_MS = 500L

    fun grantAudioPermissions(device: UiDevice, packageName: String) {
        val permission =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                "android.permission.READ_MEDIA_AUDIO"
            } else {
                "android.permission.READ_EXTERNAL_STORAGE"
            }
        device.executeShellCommand("pm grant $packageName $permission")
    }

    /**
     * Navigates to the Library destination and, if the local catalog is still empty, triggers a
     * local scan and waits for indexing to complete before scrolling begins.
     */
    fun openLibraryAndEnsureScanned(device: UiDevice) {
        device.wait(Until.findObject(By.text(LIBRARY_TAB_LABEL)), UI_WAIT_TIMEOUT_MS)?.click()
        Thread.sleep(SETTLE_DELAY_MS)

        val scanEmptyButton =
            device.wait(Until.findObject(By.text(SCAN_LIBRARY_LABEL)), EMPTY_CHECK_TIMEOUT_MS)
        if (scanEmptyButton != null) {
            scanEmptyButton.click()
            device.wait(Until.hasObject(By.text(SCANNING_LABEL)), SCAN_START_TIMEOUT_MS)
            device.wait(Until.gone(By.text(SCANNING_LABEL)), SCAN_COMPLETE_TIMEOUT_MS)
            device.wait(Until.gone(By.text(EMPTY_LIBRARY_TITLE)), UI_WAIT_TIMEOUT_MS)
            Thread.sleep(SETTLE_DELAY_MS)
        }
    }
}
