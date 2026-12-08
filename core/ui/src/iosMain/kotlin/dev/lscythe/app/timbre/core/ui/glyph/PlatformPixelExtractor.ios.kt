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

import coil3.Image
import coil3.request.ImageRequest
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.Canvas
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ColorInfo
import org.jetbrains.skia.ColorSpace
import org.jetbrains.skia.ColorType
import org.jetbrains.skia.ImageInfo

private const val BYTES_PER_PIXEL = 4
private const val BYTE_MASK = 0xFF
private const val ALPHA_SHIFT = 24
private const val RED_SHIFT = 16
private const val GREEN_SHIFT = 8
private const val GREEN_OFFSET = 1
private const val RED_OFFSET = 2
private const val ALPHA_OFFSET = 3

internal actual fun ImageRequest.Builder.configureSoftwareBitmap(): ImageRequest.Builder = this

internal actual fun Image.extractArgbPixels(): RgbaPixelGrid? {
    val imageWidth = width
    val imageHeight = height
    if (imageWidth <= 0 || imageHeight <= 0) return null
    val imageInfo =
        ImageInfo(
            colorInfo =
                ColorInfo(
                    colorType = ColorType.BGRA_8888,
                    alphaType = ColorAlphaType.UNPREMUL,
                    colorSpace = ColorSpace.sRGB,
                ),
            width = imageWidth,
            height = imageHeight,
        )
    val rawBytes = renderPixels(imageInfo) ?: return null
    val pixelCount = imageWidth * imageHeight
    if (rawBytes.size < pixelCount * BYTES_PER_PIXEL) return null
    val pixels = IntArray(pixelCount)
    for (i in 0 until pixelCount) {
        val base = i * BYTES_PER_PIXEL
        val b = rawBytes[base].toInt() and BYTE_MASK
        val g = rawBytes[base + GREEN_OFFSET].toInt() and BYTE_MASK
        val r = rawBytes[base + RED_OFFSET].toInt() and BYTE_MASK
        val a = rawBytes[base + ALPHA_OFFSET].toInt() and BYTE_MASK
        pixels[i] = a shl ALPHA_SHIFT or (r shl RED_SHIFT) or (g shl GREEN_SHIFT) or b
    }
    return RgbaPixelGrid(pixels = pixels, width = imageWidth, height = imageHeight)
}

private fun Image.renderPixels(imageInfo: ImageInfo): ByteArray? {
    val bitmap = Bitmap()
    try {
        if (!bitmap.allocPixels(imageInfo)) return null
        val canvas = Canvas(bitmap)
        try {
            draw(canvas)
        } finally {
            canvas.close()
        }
        return bitmap.readPixels(imageInfo)
    } finally {
        bitmap.close()
    }
}
