package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.MoreHorizontal: ImageVector
    get() {
        if (_MoreHorizontal != null) {
            return _MoreHorizontal!!
        }
        _MoreHorizontal =
            ImageVector.Builder(
                    name = "MoreHorizontal",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(3f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 11f)
                        close()
                        moveTo(11f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(19f, 9f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(1f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(1f, 13f)
                        close()
                        moveTo(9f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(9f, 13f)
                        close()
                        moveTo(17f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(3f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(3f, 15f)
                        close()
                        moveTo(11f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(19f, 13f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(5f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        lineTo(5f, 13f)
                        close()
                        moveTo(13f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                        moveTo(21f, 11f)
                        horizontalLineToRelative(2f)
                        verticalLineToRelative(2f)
                        horizontalLineToRelative(-2f)
                        close()
                    }
                }
                .build()

        return _MoreHorizontal!!
    }

@Suppress("ObjectPropertyName") private var _MoreHorizontal: ImageVector? = null
