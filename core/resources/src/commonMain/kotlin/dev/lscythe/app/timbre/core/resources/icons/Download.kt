package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Download: ImageVector
    get() {
        if (_Download != null) {
            return _Download!!
        }
        _Download =
            ImageVector.Builder(
                    name = "Download",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(21f, 15f)
                        verticalLineToRelative(4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-4f)
                        close()
                        moveTo(19f, 19f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 21f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(5f, 15f)
                        verticalLineToRelative(4f)
                        lineTo(3f, 19f)
                        verticalLineToRelative(-4f)
                        close()
                        moveTo(13f, 3f)
                        verticalLineToRelative(14f)
                        horizontalLineToRelative(-2f)
                        lineTo(11f, 3f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(7f, 11f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(10f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(9f, 13f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(13f, 13f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        close()
                    }
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(15f, 11f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _Download!!
    }

@Suppress("ObjectPropertyName") private var _Download: ImageVector? = null
