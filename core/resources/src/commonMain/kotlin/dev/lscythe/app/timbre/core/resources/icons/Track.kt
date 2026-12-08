package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Track: ImageVector
    get() {
        if (_Track != null) {
            return _Track!!
        }
        _Track =
            ImageVector.Builder(
                    name = "Track",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(4f, 12f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 14f)
                        close()
                        moveTo(2f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(2f, 18f)
                        close()
                        moveTo(4f, 18f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 20f)
                        close()
                        moveTo(8f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        lineTo(8f, 18f)
                        close()
                        moveTo(18f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(12f, 14f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(14f, 12f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        close()
                        moveTo(14f, 18f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-4f)
                        close()
                        moveTo(10f, 4f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-8f)
                        close()
                    }
                }
                .build()

        return _Track!!
    }

@Suppress("ObjectPropertyName") private var _Track: ImageVector? = null
