package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Expand: ImageVector
    get() {
        if (_Expand != null) {
            return _Expand!!
        }
        _Expand =
            ImageVector.Builder(
                    name = "Expand",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(5f, 4f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 6f)
                        close()
                        moveTo(19f, 4f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(5f, 20f)
                        horizontalLineToRelative(4f)
                        verticalLineToRelative(-2f)
                        lineTo(5f, 18f)
                        close()
                        moveTo(19f, 20f)
                        horizontalLineToRelative(-4f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(4f)
                        close()
                        moveTo(3f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        lineTo(3f, 18f)
                        close()
                        moveTo(21f, 6f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(12f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _Expand!!
    }

@Suppress("ObjectPropertyName") private var _Expand: ImageVector? = null
