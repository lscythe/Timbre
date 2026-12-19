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
    private const val SETTINGS_TAB_LABEL = "Settings"
    private const val SOURCES_ENTRY_LABEL = "SOURCES"
    private const val LOCAL_FILES_LABEL = "Local files"
    private const val SCAN_NOW_LABEL = "SCAN NOW"
    private const val SCANNING_LABEL = "SCANNING"
    private const val DEVICE_FILES_CHIP_LABEL = "Device files"
    private const val UI_WAIT_TIMEOUT_MS = 5_000L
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

    fun ensureLocalScan(device: UiDevice) {
        clickWhenVisible(device, SETTINGS_TAB_LABEL)
        clickWhenVisible(device, SOURCES_ENTRY_LABEL)
        clickWhenVisible(device, LOCAL_FILES_LABEL)
        clickWhenVisible(device, SCAN_NOW_LABEL)
        device.wait(Until.hasObject(By.text(SCANNING_LABEL)), SCAN_START_TIMEOUT_MS)
        device.wait(Until.gone(By.text(SCANNING_LABEL)), SCAN_COMPLETE_TIMEOUT_MS)
        Thread.sleep(SETTLE_DELAY_MS)
        clickWhenVisible(device, LIBRARY_TAB_LABEL)
    }

    fun openDeviceFiles(device: UiDevice) {
        clickWhenVisible(device, LIBRARY_TAB_LABEL)
        clickWhenVisible(device, DEVICE_FILES_CHIP_LABEL)
    }

    private fun clickWhenVisible(device: UiDevice, text: String) {
        device.wait(Until.findObject(By.text(text)), UI_WAIT_TIMEOUT_MS)?.click()
        Thread.sleep(SETTLE_DELAY_MS)
    }
}
