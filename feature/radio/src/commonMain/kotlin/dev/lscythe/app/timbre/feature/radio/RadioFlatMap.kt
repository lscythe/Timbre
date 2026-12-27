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

package dev.lscythe.app.timbre.feature.radio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import dev.lscythe.app.timbre.domain.radio.RadioCity
import kotlinx.collections.immutable.ImmutableList

private const val VISIBLE_LONGITUDES = 90f
private const val MAX_LATITUDE = 85f
private const val HALF_TURN = 180f

@Composable
internal fun RadioFlatMap(
    cities: ImmutableList<RadioCity>,
    selectedCity: RadioCity?,
    homeCity: RadioCity?,
    onSelectCity: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var center by remember(selectedCity) { mutableStateOf(selectedCity?.mapPoint() ?: Offset.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    val currentOnSelectCity by rememberUpdatedState(onSelectCity)
    val selectNearest = { point: Offset ->
        cities.nearestTo(latitude = point.y.toDouble(), longitude = point.x.toDouble())?.let {
            currentOnSelectCity(it.id)
        }
    }
    Box(modifier = modifier) {
        Canvas(
            modifier =
                Modifier.fillMaxSize()
                    .padding(contentPadding)
                    .pointerInput(cities, selectedCity) {
                        detectTapGestures { tap ->
                            selectNearest(center.movedBy(tap - size.toSize().center, size.toSize()))
                        }
                    }
                    .pointerInput(cities, selectedCity) {
                        detectDragGestures(
                            onDragStart = { isDragging = true },
                            onDragEnd = {
                                isDragging = false
                                selectNearest(center)
                            },
                            onDragCancel = { isDragging = false },
                        ) { change, drag ->
                            change.consume()
                            center = center.movedBy(-drag, size.toSize())
                        }
                    },
        ) {
            cities.forEach { city ->
                drawCircle(
                    color =
                        when (city.id) {
                            selectedCity?.id -> RadioColors.RadioRed
                            homeCity?.id -> Color.White
                            else -> RadioColors.MapDot
                        },
                    radius = if (city.id == selectedCity?.id) 6.dp.toPx() else 1.5.dp.toPx(),
                    center = size.center + city.mapPoint().offsetFrom(center, size),
                )
            }
        }
        RadioCrosshair(isDragging = isDragging, contentPadding = contentPadding)
    }
}

private fun RadioCity.mapPoint() = Offset(longitude.toFloat(), latitude.toFloat())

private fun Offset.movedBy(pixels: Offset, size: Size): Offset {
    val degreesPerPixel = VISIBLE_LONGITUDES / size.width
    return Offset(
        x = wrapLongitude(x + pixels.x * degreesPerPixel),
        y = (y - pixels.y * degreesPerPixel).coerceIn(-MAX_LATITUDE, MAX_LATITUDE),
    )
}

private fun Offset.offsetFrom(center: Offset, size: Size): Offset {
    val pixelsPerDegree = size.width / VISIBLE_LONGITUDES
    return Offset(
        x = wrapLongitude(x - center.x) * pixelsPerDegree,
        y = (center.y - y) * pixelsPerDegree,
    )
}

private fun wrapLongitude(longitude: Float): Float =
    (longitude + HALF_TURN).mod(2 * HALF_TURN) - HALF_TURN
