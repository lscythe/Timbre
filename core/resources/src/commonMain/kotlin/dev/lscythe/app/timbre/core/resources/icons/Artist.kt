package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Artist: ImageVector
    get() {
        if (_Artist != null) {
            return _Artist!!
        }
        _Artist =
            ImageVector.Builder(
                    name = "Artist",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(9f, 2f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 4f)
                        close()
                        moveTo(9f, 10f)
                        horizontalLineToRelative(6f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 12f)
                        close()
                        moveTo(15f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(7f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(6f)
                        lineTo(7f, 10f)
                        close()
                        moveTo(4f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        lineTo(4f, 22f)
                        close()
                        moveTo(18f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(8f, 14f)
                        horizontalLineToRelative(8f)
                        verticalLineToRelative(2f)
                        lineTo(8f, 16f)
                        close()
                        moveTo(6f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 18f)
                        close()
                        moveTo(16f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Artist!!
    }

@Suppress("ObjectPropertyName") private var _Artist: ImageVector? = null
