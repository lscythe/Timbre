package dev.lscythe.app.timbre.core.resources.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val TimbreIcons.Close: ImageVector
    get() {
        if (_Close != null) {
            return _Close!!
        }
        _Close =
            ImageVector.Builder(
                    name = "Close",
                    defaultWidth = 24.dp,
                    defaultHeight = 24.dp,
                    viewportWidth = 24f,
                    viewportHeight = 24f,
                )
                .apply {
                    path(fill = SolidColor(Color.Black)) {
                        moveTo(7f, 19f)
                        lineTo(5f, 19f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 19f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 15f)
                        verticalLineToRelative(2f)
                        lineTo(7f, 17f)
                        verticalLineToRelative(-2f)
                        close()
                        moveTo(17f, 17f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 15f)
                        lineTo(9f, 15f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 15f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(13f, 13f)
                        horizontalLineToRelative(-2f)
                        verticalLineToRelative(-2f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(11f, 11f)
                        lineTo(9f, 11f)
                        lineTo(9f, 9f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(15f, 11f)
                        horizontalLineToRelative(-2f)
                        lineTo(13f, 9f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(9f, 9f)
                        lineTo(7f, 9f)
                        lineTo(7f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(17f, 9f)
                        horizontalLineToRelative(-2f)
                        lineTo(15f, 7f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(7f, 7f)
                        lineTo(5f, 7f)
                        lineTo(5f, 5f)
                        horizontalLineToRelative(2f)
                        close()
                        moveTo(19f, 7f)
                        horizontalLineToRelative(-2f)
                        lineTo(17f, 5f)
                        horizontalLineToRelative(2f)
                        close()
                    }
                }
                .build()

        return _Close!!
    }

@Suppress("ObjectPropertyName") private var _Close: ImageVector? = null
