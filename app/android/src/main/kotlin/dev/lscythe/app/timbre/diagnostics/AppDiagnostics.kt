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

package dev.lscythe.app.timbre.diagnostics

import android.content.Context
import androidx.activity.ComponentActivity
import dev.lscythe.app.timbre.core.common.CrashReporter

/**
 * Flavor-scoped Android diagnostics contract. The `playstore` flavor collects
 * `ApplicationStartInfo`, `ApplicationExitInfo`, `ProfilingManager`, and `JankStats` telemetry; the
 * `foss` flavor provides a zero-overhead no-op implementation.
 */
internal interface AppDiagnostics {
    fun onApplicationCreate(context: Context, crashReporter: CrashReporter)

    fun attachActivity(activity: ComponentActivity, crashReporter: CrashReporter)
}
