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

package dev.lscythe.app.timbre.core.ui.glyph

import android.graphics.Bitmap
import coil3.Image
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap

internal actual fun ImageRequest.Builder.configureSoftwareBitmap(): ImageRequest.Builder =
    allowHardware(false)

internal actual fun Image.extractArgbPixels(): RgbaPixelGrid? {
    val imageWidth = width
    val imageHeight = height
    if (imageWidth <= 0 || imageHeight <= 0) return null
    val bitmap =
        toBitmap(
            width = imageWidth,
            height = imageHeight,
            config = Bitmap.Config.ARGB_8888,
        )
    val pixels = IntArray(imageWidth * imageHeight)
    bitmap.getPixels(pixels, 0, imageWidth, 0, 0, imageWidth, imageHeight)
    return RgbaPixelGrid(pixels = pixels, width = imageWidth, height = imageHeight)
}
