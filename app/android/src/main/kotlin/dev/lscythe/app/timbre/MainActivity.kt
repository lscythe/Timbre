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

package dev.lscythe.app.timbre

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.ReportDrawn
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import dev.lscythe.app.timbre.diagnostics.PlatformDiagnostics
import dev.lscythe.app.timbre.ui.TimbreApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        WindowCompat.enableEdgeToEdge(window)
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashView ->
                splashView
                    .animate()
                    .alpha(0f)
                    .scaleX(SPLASH_EXIT_SCALE)
                    .scaleY(SPLASH_EXIT_SCALE)
                    .setDuration(SPLASH_EXIT_DURATION_MS)
                    .withEndAction(splashView::remove)
                    .start()
            }
        }

        val appGraph = (application as TimbreApplication).appGraph
        PlatformDiagnostics.attachActivity(
            activity = this,
            crashReporter = appGraph.crashReporter,
        )
        setContent {
            ReportDrawn()
            TimbreApp(appGraph = appGraph)
        }
    }

    private companion object {
        const val SPLASH_EXIT_SCALE = 1.15f
        const val SPLASH_EXIT_DURATION_MS = 220L
    }
}
