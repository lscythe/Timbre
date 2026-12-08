package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.AudioWaveform: ImageVector
    get() {
        if (_AudioWaveform != null) {
            return _AudioWaveform!!
        }
        _AudioWaveform =
            ImageVector.Builder(
                    name = "AudioWaveform",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(3f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(5f)
                        lineTo(3f, 12f)
                        close()
                        moveTo(7f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(13f)
                        lineTo(7f, 20f)
                        close()
                        moveTo(11f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(16f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(15f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(13f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(5f, 5f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 7f)
                        close()
                        moveTo(9f, 20f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 22f)
                        close()
                        moveTo(13f, 2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(17f, 17f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(19f, 12f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(21f, 10f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(1f, 12f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(1f, 14f)
                        close()
                    }
                }
                .build()

        return _AudioWaveform!!
    }

@Suppress("ObjectPropertyName") private var _AudioWaveform: ImageVector? = null
