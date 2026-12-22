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

package dev.lscythe.app.timbre.core.ui.performance

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable

/**
 * Reports active scroll state for [scrollableState] under [stateName] to platform jank telemetry
 * where supported (Android JankStats) and acts as a no-op on other targets.
 */
@Composable expect fun TrackScrollJank(scrollableState: ScrollableState, stateName: String)
