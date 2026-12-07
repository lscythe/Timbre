package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Album: ImageVector
    get() {
        if (_Album != null) {
            return _Album!!
        }
        _Album =
            ImageVector.Builder(
                    name = "Album",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(6f, 2f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 4f)
                        close()
                        moveTo(6f, 20f)
                        horizontalLineToRelative(12f)
                        verticalLineToRelative(2f)
                        lineTo(6f, 22f)
                        close()
                        moveTo(4f, 4f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 6f)
                        close()
                        moveTo(20f, 4f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(2f, 6f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(12f)
                        lineTo(2f, 18f)
                        close()
                        moveTo(22f, 6f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(12f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(4f, 18f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(4f, 20f)
                        close()
                        moveTo(20f, 18f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 7f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(11f, 15f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(7f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 13f)
                        close()
                        moveTo(15f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(9f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 11f)
                        close()
                        moveTo(13f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(13f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(9f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 15f)
                        close()
                    }
                }
                .build()

        return _Album!!
    }

@Suppress("ObjectPropertyName") private var _Album: ImageVector? = null
