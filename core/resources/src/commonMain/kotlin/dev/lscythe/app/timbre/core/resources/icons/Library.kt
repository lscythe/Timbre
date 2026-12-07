package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Library: ImageVector
    get() {
        if (_Library != null) {
            return _Library!!
        }
        _Library =
            ImageVector.Builder(
                    name = "Library",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(3f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(17f)
                        lineTo(3f, 21f)
                        close()
                        moveTo(7f, 8f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(13f)
                        lineTo(7f, 21f)
                        close()
                        moveTo(11f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(15f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(15f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(17f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(19f, 16f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(5f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Library!!
    }

@Suppress("ObjectPropertyName") private var _Library: ImageVector? = null
